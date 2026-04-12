package com.kramp.aggregator.client

import com.kramp.aggregator.config.ClientProperties
import com.kramp.aggregator.model.AvailabilityData
import com.kramp.aggregator.model.CatalogData
import com.kramp.aggregator.model.CustomerData
import com.kramp.aggregator.model.PricingData
import org.springframework.stereotype.Component
import org.springframework.web.reactive.function.client.WebClient
import org.springframework.web.reactive.function.client.awaitBody

@Component
class WebClientCatalogClient(
    builder: WebClient.Builder,
    clientProperties: ClientProperties
) : CatalogClient {
    private val webClient = builder.baseUrl(clientProperties.catalog.baseUrl).build()

    override suspend fun getCatalog(productId: String): CatalogData {
        return webClient.get()
            .uri("/catalog/{productId}", productId)
            .retrieve()
            .awaitBody()
    }
}

@Component
class WebClientPricingClient(
    builder: WebClient.Builder,
    clientProperties: ClientProperties
) : PricingClient {
    private val webClient = builder.baseUrl(clientProperties.pricing.baseUrl).build()

    override suspend fun getPricing(productId: String, market: String): PricingData {
        return webClient.get()
            .uri { it.path("/pricing/{productId}").queryParam("market", market).build(productId) }
            .retrieve()
            .awaitBody()
    }
}

@Component
class WebClientAvailabilityClient(
    builder: WebClient.Builder,
    clientProperties: ClientProperties
) : AvailabilityClient {
    private val webClient = builder.baseUrl(clientProperties.availability.baseUrl).build()

    override suspend fun getAvailability(productId: String, market: String): AvailabilityData {
        return webClient.get()
            .uri { it.path("/availability/{productId}").queryParam("market", market).build(productId) }
            .retrieve()
            .awaitBody()
    }
}

@Component
class WebClientCustomerClient(
    builder: WebClient.Builder,
    clientProperties: ClientProperties
) : CustomerClient {
    private val webClient = builder.baseUrl(clientProperties.customer.baseUrl).build()

    override suspend fun getCustomer(customerId: String): CustomerData {
        return webClient.get()
            .uri("/customer/{customerId}", customerId)
            .retrieve()
            .awaitBody()
    }
}
