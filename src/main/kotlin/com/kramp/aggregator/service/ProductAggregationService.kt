package com.kramp.aggregator.service

import com.kramp.aggregator.client.*
import com.kramp.aggregator.exception.CatalogUnavailableException
import com.kramp.aggregator.model.*
import kotlinx.coroutines.*
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import kotlin.time.Duration.Companion.milliseconds

/**
 * Service responsible for aggregating product information from multiple upstream sources.
 * Uses Kotlin Coroutines for concurrent fetching and resilience.
 */
@Service
class ProductAggregationService(
    private val catalogClient: CatalogClient,
    private val pricingClient: PricingClient,
    private val availabilityClient: AvailabilityClient,
    private val customerClient: CustomerClient,
    @Value("\${aggregator.timeout-ms}") private val timeoutMs: Long
) {
    private val logger = LoggerFactory.getLogger(ProductAggregationService::class.java)

    /**
     * Aggregates product information concurrently.
     * 
     * @param productId The ID of the product.
     * @param market The market code.
     * @param customerId Optional customer ID.
     * @return Aggregated product response.
     * @throws CatalogUnavailableException if mandatory Catalog Service fails.
     */
    suspend fun aggregateProduct(productId: String, market: String, customerId: String?): ProductAggregatedResponse = coroutineScope {
        
        // Concurrent fetching of all 4 services
        val catalogDeferred = async { fetchCatalog(productId) }
        val pricingDeferred = async { fetchOptional("Pricing") { pricingClient.getPricing(productId, market) } }
        val availabilityDeferred = async { fetchOptional("Availability") { availabilityClient.getAvailability(productId, market) } }
        val customerDeferred = async { fetchCustomer(customerId) }

        // Mandatory Catalog must succeed
        val catalog = catalogDeferred.await()

        ProductAggregatedResponse(
            id = productId,
            catalog = catalog,
            pricing = pricingDeferred.await(),
            availability = availabilityDeferred.await(),
            customer = customerDeferred.await()
        )
    }

    private suspend fun fetchCatalog(productId: String): CatalogData {
        return try {
            withTimeout(timeoutMs.milliseconds) {
                catalogClient.getCatalog(productId)
            }
        } catch (e: TimeoutCancellationException) {
            logger.error("Mandatory Catalog service timed out after {}ms for product {}", timeoutMs, productId)
            throw CatalogUnavailableException("Catalog service timed out", e)
        } catch (e: Exception) {
            logger.error("Mandatory Catalog service failed for product {}: {}", productId, e.message, e)
            throw e as? CatalogUnavailableException ?: CatalogUnavailableException("Catalog service failed", e)
        }
    }

    private suspend fun <T : Any> fetchOptional(
        serviceName: String,
        block: suspend () -> T
    ): Resolvable<T> {
        return try {
            withTimeout(timeoutMs.milliseconds) {
                Resolved(block())
            }
        } catch (e: TimeoutCancellationException) {
            logger.warn("{} service timed out after {}ms", serviceName, timeoutMs)
            Unavailable("Timeout")
        } catch (e: Exception) {
            logger.error("{} service failed: {}", serviceName, e.message, e)
            Unavailable(e.message ?: "Unknown error")
        }
    }

    private suspend fun fetchCustomer(customerId: String?): CustomerData {
        if (customerId == null) return CustomerData.standard()
        
        return try {
            withTimeout(timeoutMs.milliseconds) {
                customerClient.getCustomer(customerId)
            }
        } catch (e: TimeoutCancellationException) {
            logger.warn("Customer service timed out for customer {} after {}ms", customerId, timeoutMs)
            CustomerData.standard()
        } catch (e: Exception) {
            logger.error("Customer service failed for customer {}: {}", customerId, e.message, e)
            CustomerData.standard()
        }
    }
}
