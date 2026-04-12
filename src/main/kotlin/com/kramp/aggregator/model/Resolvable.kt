package com.kramp.aggregator.model

import com.fasterxml.jackson.annotation.JsonSubTypes
import com.fasterxml.jackson.annotation.JsonTypeInfo

/**
 * A container for a resource that might be unavailable due to soft failure or timeout.
 * Serialized to JSON with a "status" field indicating "RESOLVED" or "UNAVAILABLE".
 */
@JsonTypeInfo(
    use = JsonTypeInfo.Id.NAME,
    include = JsonTypeInfo.As.PROPERTY,
    property = "status"
)
@JsonSubTypes(
    JsonSubTypes.Type(value = Resolved::class, name = "RESOLVED"),
    JsonSubTypes.Type(value = Unavailable::class, name = "UNAVAILABLE")
)
sealed interface Resolvable<out T>

/**
 * Represents a successfully fetched resource.
 */
data class Resolved<T>(val data: T) : Resolvable<T>

/**
 * Represents a resource that could not be fetched (timeout, soft failure).
 */
data class Unavailable(val reason: String) : Resolvable<Nothing>
