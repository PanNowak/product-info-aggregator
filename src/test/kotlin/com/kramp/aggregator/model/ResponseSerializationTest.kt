package com.kramp.aggregator.model

import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import org.junit.jupiter.api.Test
import org.skyscreamer.jsonassert.JSONAssert
import java.math.BigDecimal
import java.time.OffsetDateTime
import java.time.ZoneOffset

class ResponseSerializationTest {

    private val objectMapper = jacksonObjectMapper().apply {
        registerModule(JavaTimeModule())
        disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
    }

    @Test
    fun `should serialize ProductAggregatedResponse correctly when all services are resolved`() {
        val expectedDelivery = OffsetDateTime.of(2026, 4, 15, 12, 0, 0, 0, ZoneOffset.UTC)
        val response = ProductAggregatedResponse(
            id = "123",
            catalog = CatalogData(
                name = "Product Name",
                description = "Description",
                specs = mapOf("weight" to "1kg", "color" to "black"),
                imageUrls = listOf("image1.png", "image2.png")
            ),
            pricing = Resolved(PricingData(
                basePrice = BigDecimal("100.00"),
                customerDiscount = BigDecimal("10.00"),
                finalPrice = BigDecimal("90.00")
            )),
            availability = Resolved(AvailabilityData(
                stockLevel = 50,
                warehouseLocation = Address("Main St 1", "Berlin", "Germany", "10115"),
                expectedDelivery = expectedDelivery
            )),
            customer = CustomerData("Gold", listOf("fast-delivery"))
        )

        val json = objectMapper.writeValueAsString(response)
        
        val expectedJson = """
            {
              "id": "123",
              "catalog": {
                "name": "Product Name",
                "description": "Description",
                "specs": {
                  "weight": "1kg",
                  "color": "black"
                },
                "imageUrls": ["image1.png", "image2.png"]
              },
              "pricing": {
                "status": "RESOLVED",
                "data": {
                  "basePrice": 100.00,
                  "customerDiscount": 10.00,
                  "finalPrice": 90.00
                }
              },
              "availability": {
                "status": "RESOLVED",
                "data": {
                  "stockLevel": 50,
                  "warehouseLocation": {
                    "street": "Main St 1",
                    "city": "Berlin",
                    "country": "Germany",
                    "zipCode": "10115"
                  },
                   "expectedDelivery": "2026-04-15T12:00:00Z"
                }
              },
              "customer": {
                "segment": "Gold",
                "preferences": ["fast-delivery"]
              }
            }
        """.trimIndent()

        JSONAssert.assertEquals(expectedJson, json, true)
    }

    @Test
    fun `should serialize ProductAggregatedResponse correctly when some services are unavailable`() {
        val response = ProductAggregatedResponse(
            id = "123",
            catalog = CatalogData(
                name = "Product Name",
                description = "Description",
                specs = mapOf("weight" to "1kg"),
                imageUrls = emptyList()
            ),
            pricing = Resolved(PricingData(
                basePrice = BigDecimal("100.00"),
                customerDiscount = BigDecimal("0.00"),
                finalPrice = BigDecimal("100.00")
            )),
            availability = Unavailable("Timeout"),
            customer = CustomerData.standard()
        )

        val json = objectMapper.writeValueAsString(response)

        val expectedJson = """
            {
              "id": "123",
              "catalog": {
                "name": "Product Name",
                "description": "Description",
                "specs": {
                  "weight": "1kg"
                },
                "imageUrls": []
              },
              "pricing": {
                "status": "RESOLVED",
                "data": {
                  "basePrice": 100.00,
                  "customerDiscount": 0.00,
                  "finalPrice": 100.00
                }
              },
              "availability": {
                "status": "UNAVAILABLE",
                "reason": "Timeout"
              },
              "customer": {
                "segment": "STANDARD",
                "preferences": []
              }
            }
        """.trimIndent()

        JSONAssert.assertEquals(expectedJson, json, true)
    }
}
