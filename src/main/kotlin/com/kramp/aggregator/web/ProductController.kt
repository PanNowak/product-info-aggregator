package com.kramp.aggregator.web

import com.kramp.aggregator.model.*
import com.kramp.aggregator.service.ProductAggregationService
import org.springframework.web.bind.annotation.*

/**
 * REST Controller for product information aggregation.
 * Delegates the aggregation logic to [ProductAggregationService].
 */
@RestController
@RequestMapping("/api/v1/products")
class ProductController(
    private val aggregationService: ProductAggregationService
) {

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
        return aggregationService.aggregateProduct(productId, market, customerId)
    }
}
