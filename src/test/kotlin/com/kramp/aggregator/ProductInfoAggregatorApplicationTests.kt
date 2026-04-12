package com.kramp.aggregator

import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest

@SpringBootTest
@org.springframework.context.annotation.Import(com.kramp.aggregator.config.MockClientsConfiguration::class)
class ProductInfoAggregatorApplicationTests {

    @Test
    fun contextLoads() {
    }

}
