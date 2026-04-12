package com.kramp.aggregator.web

import com.kramp.aggregator.model.*
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient
import org.springframework.test.web.reactive.server.WebTestClient

/**
 * Integration test for [ProductController] using [WebTestClient].
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
@org.springframework.context.annotation.Import(com.kramp.aggregator.config.MockClientsConfiguration::class)
class ProductControllerTest @Autowired constructor(
    private val webTestClient: WebTestClient
) {

    @Test
    fun `should return static product data for a given product ID and market`() {
        val productId = "123"
        val market = "NL"

        webTestClient.get()
            .uri("/api/v1/products/$productId?market=$market")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.id").isEqualTo(productId)
            .jsonPath("$.catalog.name").isEqualTo("Premium Drill Bit set")
            .jsonPath("$.catalog.description").value<String> { it.contains("Market: $market") }
            .jsonPath("$.pricing.status").isEqualTo("RESOLVED")
            .jsonPath("$.pricing.data.basePrice").isEqualTo(49.99)
            .jsonPath("$.availability.status").isEqualTo("RESOLVED")
            .jsonPath("$.customer.segment").isEqualTo("STANDARD")
    }

    @Test
    fun `should return personalized product data when X-Customer-Id header is provided`() {
        val productId = "123"
        val market = "NL"
        val customerId = "cust-456"

        webTestClient.get()
            .uri("/api/v1/products/$productId?market=$market")
            .header("X-Customer-Id", customerId)
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.id").isEqualTo(productId)
            .jsonPath("$.customer.segment").isEqualTo("GOLD")
            .jsonPath("$.customer.preferences[0]").isEqualTo("priority-shipping")
    }
}
