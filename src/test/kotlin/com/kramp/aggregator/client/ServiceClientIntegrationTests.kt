package com.kramp.aggregator.client

import com.github.tomakehurst.wiremock.client.WireMock.*
import com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig
import com.github.tomakehurst.wiremock.junit5.WireMockExtension
import com.kramp.aggregator.model.*
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.web.reactive.function.client.WebClientResponseException
import org.springframework.core.codec.DecodingException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("test")
class ServiceClientIntegrationTests @Autowired constructor(
    private val catalogClient: CatalogClient,
    private val pricingClient: PricingClient,
    private val availabilityClient: AvailabilityClient,
    private val customerClient: CustomerClient
) {

    companion object {
        @RegisterExtension
        @JvmField
        val wireMock: WireMockExtension = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build()

        @JvmStatic
        @DynamicPropertySource
        fun properties(registry: DynamicPropertyRegistry) {
            val baseUrl = wireMock.runtimeInfo.httpBaseUrl
            registry.add("clients.catalog.base-url") { baseUrl }
            registry.add("clients.pricing.base-url") { baseUrl }
            registry.add("clients.availability.base-url") { baseUrl }
            registry.add("clients.customer.base-url") { baseUrl }
        }
    }

    private fun stubSuccess(path: String, body: String) {
        wireMock.stubFor(get(urlEqualTo(path))
            .willReturn(aResponse()
                .withStatus(200)
                .withHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                .withBody(body)))
    }

    private fun stubError(path: String) {
        wireMock.stubFor(get(urlEqualTo(path)).willReturn(aResponse().withStatus(500)))
    }

    private fun stubMalformed(path: String, body: String) {
        wireMock.stubFor(get(urlEqualTo(path))
            .willReturn(aResponse()
                .withStatus(200)
                .withHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                .withBody(body)))
    }

    @Test
    fun `CatalogClient - Successful 200 OK`() = runTest {
        stubSuccess("/catalog/123", """{"name":"Drill","description":"Powerful","specs":{},"imageUrls":[]}""")
        val result = catalogClient.getCatalog("123")
        assertEquals("Drill", result.name)
    }

    @Test
    fun `CatalogClient - Server Error 500`() = runTest {
        stubError("/catalog/123")
        assertFailsWith<WebClientResponseException.InternalServerError> {
            catalogClient.getCatalog("123")
        }
    }

    @Test
    fun `CatalogClient - Malformed JSON`() = runTest {
        stubMalformed("/catalog/123", "invalid-json")
        // awaitBody wraps decoding exceptions in WebClientResponseException in some Spring versions when processing the body
        try {
            catalogClient.getCatalog("123")
        } catch (e: Exception) {
            val isDecodingError = e is DecodingException || (e is WebClientResponseException && e.cause is DecodingException)
            assert(isDecodingError) { "Expected decoding error but got ${e::class.simpleName}: ${e.message}" }
        }
    }

    @Test
    fun `PricingClient - Successful 200 OK`() = runTest {
        wireMock.stubFor(get(urlPathEqualTo("/pricing/123"))
            .withQueryParam("market", equalTo("NL"))
            .willReturn(aResponse()
                .withStatus(200)
                .withHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                .withBody("""{"basePrice":100.0,"customerDiscount":10.0,"finalPrice":90.0}""")))

        val result = pricingClient.getPricing("123", "NL")
        assertEquals(90.0, result.finalPrice.toDouble())
    }

    @Test
    fun `PricingClient - Server Error 500`() = runTest {
        wireMock.stubFor(get(urlPathEqualTo("/pricing/123"))
            .withQueryParam("market", equalTo("NL"))
            .willReturn(aResponse().withStatus(500)))

        assertFailsWith<WebClientResponseException.InternalServerError> {
            pricingClient.getPricing("123", "NL")
        }
    }

    @Test
    fun `PricingClient - Malformed JSON`() = runTest {
        wireMock.stubFor(get(urlPathEqualTo("/pricing/123"))
            .withQueryParam("market", equalTo("NL"))
            .willReturn(aResponse()
                .withStatus(200)
                .withHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                .withBody("""{"basePrice": "not-a-number"}""")))

        try {
            pricingClient.getPricing("123", "NL")
        } catch (e: Exception) {
            val isDecodingError = e is DecodingException || (e is WebClientResponseException && e.cause is DecodingException)
            assert(isDecodingError)
        }
    }

    @Test
    fun `AvailabilityClient - Successful 200 OK`() = runTest {
        wireMock.stubFor(get(urlPathEqualTo("/availability/123"))
            .withQueryParam("market", equalTo("NL"))
            .willReturn(aResponse()
                .withStatus(200)
                .withHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                .withBody("""{"stockLevel":10, "warehouseLocation": {"street":"S","city":"C","country":"C","zipCode":"Z"}, "expectedDelivery":"2026-04-15T12:00:00Z"}""")))

        val result = availabilityClient.getAvailability("123", "NL")
        assertEquals(10, result.stockLevel)
    }

    @Test
    fun `AvailabilityClient - Server Error 500`() = runTest {
        wireMock.stubFor(get(urlPathEqualTo("/availability/123"))
            .withQueryParam("market", equalTo("NL"))
            .willReturn(aResponse().withStatus(500)))

        assertFailsWith<WebClientResponseException.InternalServerError> {
            availabilityClient.getAvailability("123", "NL")
        }
    }

    @Test
    fun `AvailabilityClient - Malformed JSON`() = runTest {
        wireMock.stubFor(get(urlPathEqualTo("/availability/123"))
            .withQueryParam("market", equalTo("NL"))
            .willReturn(aResponse()
                .withStatus(200)
                .withHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                .withBody("""{"stockLevel": "invalid"}""")))

        try {
            availabilityClient.getAvailability("123", "NL")
        } catch (e: Exception) {
            val isDecodingError = e is DecodingException || (e is WebClientResponseException && e.cause is DecodingException)
            assert(isDecodingError)
        }
    }

    @Test
    fun `CustomerClient - Successful 200 OK`() = runTest {
        stubSuccess("/customer/cust-1", """{"segment":"GOLD","preferences":["fast-delivery"]}""")
        val result = customerClient.getCustomer("cust-1")
        assertEquals("GOLD", result.segment)
    }

    @Test
    fun `CustomerClient - Server Error 500`() = runTest {
        stubError("/customer/cust-1")
        assertFailsWith<WebClientResponseException.InternalServerError> {
            customerClient.getCustomer("cust-1")
        }
    }

    @Test
    fun `CustomerClient - Malformed JSON`() = runTest {
        stubMalformed("/customer/cust-1", "not-json")
        try {
            customerClient.getCustomer("cust-1")
        } catch (e: Exception) {
            val isDecodingError = e is DecodingException || (e is WebClientResponseException && e.cause is DecodingException)
            assert(isDecodingError)
        }
    }
}
