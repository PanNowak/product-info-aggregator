package com.kramp.aggregator.web

import com.kramp.aggregator.model.*
import org.springframework.web.bind.annotation.*
import java.math.BigDecimal
import java.time.OffsetDateTime
import java.time.ZoneOffset

/**
 * REST Controller for product information aggregation.
 * Currently returns a static response as per initial requirements.
 */
@RestController
@RequestMapping("/api/v1/products")
class ProductController {

    /**
     * Aggregates product information from multiple upstream services.
     * 
     * @param productId The ID of the product to fetch.
     * @param market The market code for localized pricing and availability.
     * @param customerId Optional customer ID for personalized data.
     */
    @GetMapping("/{productId}")
    suspend fun getProduct(
        @PathVariable productId: String,
        @RequestParam market: String,
        @RequestHeader("X-Customer-Id", required = false) customerId: String?
    ): ProductAggregatedResponse {
        
        // TODO: Implement concurrent fetching using Coroutines in the next phase
        
        return ProductAggregatedResponse(
            id = productId,
            catalog = CatalogData(
                name = "Premium Drill Bit set",
                description = "High-quality industrial drill bits for professional use. Market: $market",
                specs = mapOf("material" to "HSS", "size" to "1-10mm", "count" to "19"),
                imageUrls = listOf("https://example.com/images/drill-set.jpg")
            ),
            pricing = Resolved(
                PricingData(
                    basePrice = BigDecimal("49.99"),
                    customerDiscount = BigDecimal("5.00"),
                    finalPrice = BigDecimal("44.99")
                )
            ),
            availability = Resolved(
                AvailabilityData(
                    stockLevel = 124,
                    warehouseLocation = Address(
                        street = "Logistics Way 42",
                        city = "Utrecht",
                        country = "Netherlands",
                        zipCode = "3542 AB"
                    ),
                    expectedDelivery = OffsetDateTime.now(ZoneOffset.UTC).plusDays(2)
                )
            ),
            customer = if (customerId != null) {
                CustomerData(segment = "GOLD", preferences = listOf("priority-shipping"))
            } else {
                CustomerData.standard()
            }
        )
    }
}
