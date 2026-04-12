package com.kramp.aggregator.config

import com.kramp.aggregator.client.*
import com.kramp.aggregator.model.*
import org.mockito.kotlin.*
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Primary
import java.math.BigDecimal
import java.time.OffsetDateTime

/**
 * Test configuration providing mock beans for upstream clients.
 * This allows the Spring context to load for integration tests.
 */
@TestConfiguration
class MockClientsConfiguration {

    @Bean
    @Primary
    fun mockCatalogClient(): CatalogClient = mock<CatalogClient>().stub {
        on { getCatalog(any()) } doReturn CatalogData(
            name = "Premium Drill Bit set",
            description = "High-quality industrial drill bits for professional use. Market: NL",
            specs = mapOf("material" to "HSS", "size" to "1-10mm", "count" to "19"),
            imageUrls = listOf("https://example.com/images/drill-set.jpg")
        )
    }

    @Bean
    @Primary
    fun mockPricingClient(): PricingClient = mock<PricingClient>().stub {
        on { getPricing(any(), any()) } doReturn PricingData(
            basePrice = BigDecimal("49.99"),
            customerDiscount = BigDecimal("5.00"),
            finalPrice = BigDecimal("44.99")
        )
    }

    @Bean
    @Primary
    fun mockAvailabilityClient(): AvailabilityClient = mock<AvailabilityClient>().stub {
        on { getAvailability(any(), any()) } doReturn AvailabilityData(
            stockLevel = 124,
            warehouseLocation = Address("Logistics Way 42", "Utrecht", "Netherlands", "3542 AB"),
            expectedDelivery = OffsetDateTime.now().plusDays(2)
        )
    }

    @Bean
    @Primary
    fun mockCustomerClient(): CustomerClient = mock<CustomerClient>().stub {
        on { getCustomer(eq("cust-456")) } doReturn CustomerData(segment = "GOLD", preferences = listOf("priority-shipping"))
        on { getCustomer(argThat<String> { s -> s != "cust-456" }) } doReturn CustomerData.standard()
    }
}
