package com.kramp.aggregator.service

import com.kramp.aggregator.client.*
import com.kramp.aggregator.exception.CatalogUnavailableException
import com.kramp.aggregator.model.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.kotlin.*
import java.math.BigDecimal
import java.time.OffsetDateTime
import kotlinx.coroutines.delay
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class ProductAggregationServiceTest {

    private val catalogClient = mock<CatalogClient>()
    private val pricingClient = mock<PricingClient>()
    private val availabilityClient = mock<AvailabilityClient>()
    private val customerClient = mock<CustomerClient>()

    private val service = ProductAggregationService(
        catalogClient = catalogClient,
        pricingClient = pricingClient,
        availabilityClient = availabilityClient,
        customerClient = customerClient,
        timeoutMs = 1000L
    )

    @Test
    fun `should aggregate all data successfully`() = runTest {
        // Given
        val productId = "123"
        val market = "NL"
        val customerId = "cust-1"
        
        val catalogData = CatalogData("Name", "Desc", emptyMap(), emptyList())
        val pricingData = PricingData(BigDecimal.TEN, BigDecimal.ONE, BigDecimal.valueOf(9))
        val availabilityData = AvailabilityData(10, Address("S", "C", "C", "Z"), OffsetDateTime.now())
        val customerData = CustomerData("GOLD", listOf("pref1"))

        whenever(catalogClient.getCatalog(productId)).doReturn(catalogData)
        whenever(pricingClient.getPricing(productId, market)).doReturn(pricingData)
        whenever(availabilityClient.getAvailability(productId, market)).doReturn(availabilityData)
        whenever(customerClient.getCustomer(customerId)).doReturn(customerData)

        // When
        val result = service.aggregateProduct(productId, market, customerId)

        // Then
        assertEquals(productId, result.id)
        assertEquals(catalogData, result.catalog)
        assertEquals(Resolved(pricingData), result.pricing)
        assertEquals(Resolved(availabilityData), result.availability)
        assertEquals(customerData, result.customer)
    }

    @Test
    fun `should throw CatalogUnavailableException when Catalog Service fails`() = runTest {
        // Given
        val productId = "123"
        val market = "NL"
        
        whenever(catalogClient.getCatalog(productId)).doThrow(RuntimeException("Connection error"))

        // When & Then
        assertFailsWith<CatalogUnavailableException> {
            service.aggregateProduct(productId, market, null)
        }
    }

    @Test
    fun `should return Unavailable for soft dependencies when they fail`() = runTest {
        // Given
        val productId = "123"
        val market = "NL"
        
        val catalogData = CatalogData("Name", "Desc", emptyMap(), emptyList())
        whenever(catalogClient.getCatalog(productId)).doReturn(catalogData)
        whenever(pricingClient.getPricing(productId, market)).doThrow(RuntimeException("Soft failure"))
        whenever(availabilityClient.getAvailability(productId, market)).doThrow(RuntimeException("Soft failure"))

        // When
        val result = service.aggregateProduct(productId, market, null)

        // Then
        assertTrue(result.pricing is Unavailable)
        assertTrue(result.availability is Unavailable)
    }

    @Test
    fun `should return standard CustomerData when customer service fails`() = runTest {
        // Given
        val productId = "123"
        val market = "NL"
        val customerId = "cust-1"
        
        val catalogData = CatalogData("Name", "Desc", emptyMap(), emptyList())
        whenever(catalogClient.getCatalog(productId)).doReturn(catalogData)
        whenever(pricingClient.getPricing(productId, market)).doReturn(PricingData(BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.TEN))
        whenever(availabilityClient.getAvailability(productId, market)).doReturn(AvailabilityData(0, Address("","","",""), OffsetDateTime.now()))
        whenever(customerClient.getCustomer(customerId)).doThrow(RuntimeException("Soft failure"))

        // When
        val result = service.aggregateProduct(productId, market, customerId)

        // Then
        assertEquals(CustomerData.standard(), result.customer)
    }

    @Test
    fun `should throw CatalogUnavailableException when Catalog Service times out`() = runTest {
        // Given
        val productId = "123"
        whenever(catalogClient.getCatalog(productId)).doSuspendableAnswer {
            delay(2000.milliseconds) // Longer than 1000ms timeout
            CatalogData("Name", "Desc", emptyMap(), emptyList())
        }

        // When & Then
        assertFailsWith<CatalogUnavailableException> {
            service.aggregateProduct(productId, "NL", null)
        }
    }

    @Test
    fun `should return Unavailable when Pricing Service times out`() = runTest {
        // Given
        val productId = "123"
        val market = "NL"
        val catalogData = CatalogData("Name", "Desc", emptyMap(), emptyList())
        whenever(catalogClient.getCatalog(productId)).doReturn(catalogData)
        whenever(pricingClient.getPricing(productId, market)).doSuspendableAnswer {
            delay(2000.milliseconds)
            PricingData(BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.TEN)
        }

        // When
        val result = service.aggregateProduct(productId, market, null)

        // Then
        assertTrue(result.pricing is Unavailable)
    }

    @Test
    fun `should return Unavailable when Availability Service times out`() = runTest {
        // Given
        val productId = "123"
        val market = "NL"
        val catalogData = CatalogData("Name", "Desc", emptyMap(), emptyList())
        whenever(catalogClient.getCatalog(productId)).doReturn(catalogData)
        whenever(availabilityClient.getAvailability(productId, market)).doSuspendableAnswer {
            delay(2000.milliseconds)
            AvailabilityData(0, Address("", "", "", ""), OffsetDateTime.now())
        }

        // When
        val result = service.aggregateProduct(productId, market, null)

        // Then
        assertTrue(result.availability is Unavailable)
    }

    @Test
    fun `should return standard CustomerData when customer service times out`() = runTest {
        // Given
        val productId = "123"
        val market = "NL"
        val customerId = "cust-1"
        
        val catalogData = CatalogData("Name", "Desc", emptyMap(), emptyList())
        whenever(catalogClient.getCatalog(productId)).doReturn(catalogData)
        whenever(customerClient.getCustomer(customerId)).doSuspendableAnswer { 
            delay(2000.milliseconds)
            CustomerData("GOLD", listOf("pref1"))
        }

        // When
        val result = service.aggregateProduct(productId, market, customerId)

        // Then
        assertEquals(CustomerData.standard(), result.customer)
    }
}
