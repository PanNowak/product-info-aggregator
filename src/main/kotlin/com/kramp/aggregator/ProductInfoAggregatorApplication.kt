package com.kramp.aggregator

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class ProductInfoAggregatorApplication

fun main(args: Array<String>) {
    runApplication<ProductInfoAggregatorApplication>(*args)
}
