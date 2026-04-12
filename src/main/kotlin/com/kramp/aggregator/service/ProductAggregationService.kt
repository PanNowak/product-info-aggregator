package com.kramp.aggregator.service

import com.kramp.aggregator.client.*
import com.kramp.aggregator.exception.CatalogUnavailableException
import com.kramp.aggregator.model.*
import kotlinx.coroutines.*
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import kotlin.time.Duration.Companion.milliseconds

//TODO refactor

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
    @Value("\${aggregator.timeout-ms:2000}") private val timeoutMs: Long
) {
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
        val pricingDeferred = async { fetchPricing(productId, market) }
        val availabilityDeferred = async { fetchAvailability(productId, market) }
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
        } catch (e: Exception) {
            throw e as? CatalogUnavailableException ?: CatalogUnavailableException("Catalog service failed", e)
        }
    }

    private suspend fun fetchPricing(productId: String, market: String): Resolvable<PricingData> {
        return try {
            withTimeout(timeoutMs.milliseconds) {
                Resolved(pricingClient.getPricing(productId, market))
            }
        } catch (e: Exception) {
            Unavailable(e.message ?: "Pricing service error")
        }
    }

    private suspend fun fetchAvailability(productId: String, market: String): Resolvable<AvailabilityData> {
        return try {
            withTimeout(timeoutMs.milliseconds) {
                Resolved(availabilityClient.getAvailability(productId, market))
            }
        } catch (e: Exception) {
            Unavailable(e.message ?: "Availability service error")
        }
    }

    private suspend fun fetchCustomer(customerId: String?): CustomerData {
        if (customerId == null) return CustomerData.standard()
        
        return try {
            withTimeout(timeoutMs.milliseconds) {
                customerClient.getCustomer(customerId)
            }
        } catch (e: Exception) {
            CustomerData.standard()
        }
    }
}
