package com.kramp.aggregator.exception

import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.ResponseStatus

/**
 * Exception thrown when the mandatory Catalog Service is unavailable or fails.
 */
@ResponseStatus(HttpStatus.BAD_GATEWAY)
class CatalogUnavailableException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)
