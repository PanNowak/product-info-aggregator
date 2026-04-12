# Product Information Aggregator - Architecture & Codebase Summary

This document provides a detailed architectural overview of the **Product Information Aggregator** repository. It serves to provide context to AI tools or developers joining the project about the constraints, technologies, and implementation details.

## 1. Role & Objective
The repository implements a B2B **Product Information Aggregator** service. It is designed to act as a backend-for-frontend (BFF) or API Gateway layer that concurrently fetches disparate pieces of product data from 4 upstream microservices and merges them into a single, cohesive view model.

**Tech Stack:**
*   **Framework:** Spring Boot 4, Spring WebFlux
*   **Language:** Kotlin
*   **Concurrency:** Kotlin Coroutines (`kotlinx-coroutines-core`, `kotlinx-coroutines-reactor`)
*   **Serialization:** Jackson (with `jackson-module-kotlin` and custom serialization for sealed classes)
*   **Testing:** JUnit 5, Mockito-Kotlin, WireMock, WebTestClient

---

## 2. Domain & Data Models
Following Pragmatic Domain-Driven Design constraints tailored for a data presentation component (Rule B: Transformations & Presentations), the application intentionally **avoids** creating separate internal domain models mapped to DTOs. The aggregator itself *is* the view model.

### 2.1 The `ProductAggregatedResponse` 
This is the root Single Source of Truth for the API response.
*   **Format:** Contains `id`, `catalog`, `pricing`, `availability`, and `customer`.

### 2.2 Reified Partial Failures via `Resolvable`
To gracefully handle the volatility of upstream network calls, partial failures are explicitly represented in the domain using a Kotlin **Sealed Interface**:
*   `Resolvable<out T>`: Implemented by `Resolved(val data: T)` and `Unavailable(val reason: String)`.
*   Jackson annotations (`@JsonTypeInfo`, `@JsonSubTypes`) are used directly on the interface so the output JSON cleanly includes a `status: "RESOLVED"` or `status: "UNAVAILABLE"` property.

---

## 3. Concurrency & Resilience Architecture
The most critical aspect of the aggregator is its non-blocking, concurrent architecture utilizing Kotlin Coroutines.

### 3.1 Strict Dependency Rules
The system fetches upstream data concurrently (using `async` blocks within a `coroutineScope`) but processes the results based on strict business resilience rules:

1.  **Catalog Service (Mandatory):** 
    *   The aggregator cannot function without catalog data.
    *   If the catalog fetch fails, yields a 500/502, or times out, the *entire* request halts immediately and throws a `CatalogUnavailableException`.
2.  **Pricing & Availability Services (Optional / Soft Dependencies):**
    *   These are wrapped in `withTimeout` blocks and `runCatching` (or `try/catch`).
    *   If they time out or return an error (like 500 Internal Server Error or malformed JSON), they **must not** fail the entire request.
    *   Their results map to the `Resolvable.Unavailable` state in the final JSON response.
3.  **Customer Service (Personalization Fallback):**
    *   If the customer service fails, times out, or no `X-Customer-Id` is provided, the system falls back to a standard, non-personalized instantiation (`CustomerData.standard()`).

### 3.2 Service Clients Implementation
*   Instead of complex abstractions, the system employs direct, simple Facades (`CatalogClient`, `PricingClient`, etc.).
*   Each uses Spring's reactive `WebClient` under the hood. Coroutine interop (`awaitBody()`) is used to bridge Spring WebFlux's Reactor types (Mono/Flux) into purely suspendable Kotlin functions.
*   Configuration is governed via type-safe `@ConfigurationProperties` class `ClientProperties`, separating the base URLs for each service.

---

## 4. API Contract & Controllers
The `ProductController` exposes a single Reactive `GET` endpoint resolving the Aggregator capabilities:
*   **Path:** `GET /api/v1/products/{productId}?market={marketCode}`
*   **Headers:** Optional `X-Customer-Id`.
*   It delegates all orchestrating responsibilities to the `ProductAggregationService`. Direct domain models (`ProductAggregatedResponse`) are returned and natively encoded to JSON by WebFlux.

---

## 5. Testing Strategy
Strict TDD (Red/Green) and robust testing constraints are enforced throughout the project:

1.  **Service Clients (Network & Deserialization Resilience):** Integration-tested comprehensively via **WireMock**. The tests simulate:
    *   Happy paths (200 OK).
    *   5xx Server Errors.
    *   Malformed JSON responses.
    *   **Timeouts** (ensuring the `WebClient` or coroutine logic properly breaks execution).
2.  **ProductAggregationService (Business Logic):** Unit tested using `kotlinx-coroutines-test` (`runTest`). Verifies that parallel `async` calls correctly resolve or map into `Unavailable` states depending on simulated upstream mock failures.
3.  **Controller & Serialization:** Top-level assertions via `@WebFluxTest` and `WebTestClient` verifying the actual JSON string structure (e.g., verifying `{"status": "UNAVAILABLE"}` is properly placed using JSON path assertions). No internal `test stubs` are abused instead of actual HTTP mocks.
