package com.kramp.aggregator.client

import com.kramp.aggregator.model.AvailabilityData
import com.kramp.aggregator.model.CatalogData
import com.kramp.aggregator.model.CustomerData
import com.kramp.aggregator.model.PricingData

/**
 * Client interface for the mandatory Catalog Service.
 */
interface CatalogClient {
    suspend fun getCatalog(productId: String): CatalogData
}

/**
 * Client interface for the optional Pricing Service.
 */
interface PricingClient {
    suspend fun getPricing(productId: String, market: String): PricingData
}

/**
 * Client interface for the optional Availability Service.
 */
interface AvailabilityClient {
    suspend fun getAvailability(productId: String, market: String): AvailabilityData
}

/**
 * Client interface for the optional Customer Service.
 */
interface CustomerClient {
    suspend fun getCustomer(customerId: String): CustomerData
}
