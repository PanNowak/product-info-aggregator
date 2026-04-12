# ADR 001: Unified View Model via Monadic Wrappers

## Context

The Aggregator service must combine data from four distinct domains (Catalog, Pricing, Availability, Customer). Upstream soft dependencies (Pricing, Availability) may fail or timeout, requiring the frontend to be explicitly notified of partial failures rather than receiving ambiguous null values.

## Decision

We opted against a traditional Domain-to-DTO mapping layer, recognizing this service's core responsibility is presentation layer. We implemented a unified view model using a Kotlin sealed interface `Resolvable<T>` (with `Resolved` and `Unavailable` states) to reify partial failures into explicit domain concepts.

## Rationale & Consequences

### Pros
*   Eliminates boilerplate mapping code.
*   Provides a strict, type-safe contract that explicitly communicates the status of soft dependencies to the client (e.g., `{"status": "UNAVAILABLE", "reason": "Timeout"}`).

### Cons
*   Requires specific Jackson configuration (`@JsonTypeInfo`) to serialize Kotlin sealed classes cleanly into the JSON contract.
