package com.kramp.aggregator.client

import com.kramp.aggregator.config.ClientProperties
import com.kramp.aggregator.model.AvailabilityData
import com.kramp.aggregator.model.CatalogData
import com.kramp.aggregator.model.CustomerData
import com.kramp.aggregator.model.PricingData
import org.springframework.stereotype.Component
import org.springframework.web.reactive.function.client.WebClient
import org.springframework.web.reactive.function.client.awaitBody

/**
 * Client for the mandatory Catalog Service.
 */
@Component
class CatalogClient(
    builder: WebClient.Builder,
    clientProperties: ClientProperties
) {
    private val webClient = builder.createClient(clientProperties.catalog.baseUrl)

    suspend fun getCatalog(productId: String): CatalogData {
        return webClient.get()
            .uri("/catalog/{productId}", productId)
            .retrieve()
            .awaitBody()
    }
}

/**
 * Client for the optional Pricing Service.
 */
@Component
class PricingClient(
    builder: WebClient.Builder,
    clientProperties: ClientProperties
) {
    private val webClient = builder.createClient(clientProperties.pricing.baseUrl)

    suspend fun getPricing(productId: String, market: String): PricingData {
        return webClient.get()
            .uri { it.path("/pricing/{productId}").queryParam("market", market).build(productId) }
            .retrieve()
            .awaitBody()
    }
}

/**
 * Client for the optional Availability Service.
 */
@Component
class AvailabilityClient(
    builder: WebClient.Builder,
    clientProperties: ClientProperties
) {
    private val webClient = builder.createClient(clientProperties.availability.baseUrl)

    suspend fun getAvailability(productId: String, market: String): AvailabilityData {
        return webClient.get()
            .uri { it.path("/availability/{productId}").queryParam("market", market).build(productId) }
            .retrieve()
            .awaitBody()
    }
}

/**
 * Client for the optional Customer Service.
 */
@Component
class CustomerClient(
    builder: WebClient.Builder,
    clientProperties: ClientProperties
) {
    private val webClient = builder.createClient(clientProperties.customer.baseUrl)

    suspend fun getCustomer(customerId: String): CustomerData {
        return webClient.get()
            .uri("/customer/{customerId}", customerId)
            .retrieve()
            .awaitBody()
    }
}

private fun WebClient.Builder.createClient(baseUrl: String) = this.baseUrl(baseUrl).build()
