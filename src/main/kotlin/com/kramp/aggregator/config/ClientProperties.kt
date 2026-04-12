package com.kramp.aggregator.config

import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.boot.context.properties.bind.ConstructorBinding

@ConfigurationProperties(prefix = "clients")
data class ClientProperties @ConstructorBinding constructor(
    val catalog: ServiceConfig,
    val pricing: ServiceConfig,
    val availability: ServiceConfig,
    val customer: ServiceConfig
)

data class ServiceConfig(
    val baseUrl: String
)
