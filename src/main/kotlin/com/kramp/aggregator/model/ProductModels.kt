package com.kramp.aggregator.model

import java.math.BigDecimal
import java.time.OffsetDateTime

/**
 * The final aggregated response for a product.
 * Aggregates data from multiple services with explicit handling for partial failures.
 */
data class ProductAggregatedResponse(
    val id: String,
    val catalog: CatalogData,
    val pricing: Resolvable<PricingData>,
    val availability: Resolvable<AvailabilityData>,
    val customer: CustomerData
)

/**
 * Mandatory catalog data.
 */
data class CatalogData(
    val name: String,
    val description: String,
    val specs: Map<String, String>,
    val imageUrls: List<String>
)

/**
 * Optional pricing data.
 */
data class PricingData(
    val basePrice: BigDecimal,
    val customerDiscount: BigDecimal,
    val finalPrice: BigDecimal
)

/**
 * Optional availability data.
 */
data class AvailabilityData(
    val stockLevel: Int,
    val warehouseLocation: Address,
    val expectedDelivery: OffsetDateTime
)

/**
 * Represents a physical address.
 */
data class Address(
    val street: String,
    val city: String,
    val country: String,
    val zipCode: String
)

/**
 * Optional customer-specific data.
 */
data class CustomerData(
    val segment: String,
    val preferences: List<String>? = null
) {
    companion object {
        /**
         * Returns a standard, non-personalized customer context.
         */
        fun standard() = CustomerData(segment = "STANDARD", preferences = emptyList())
    }
}
