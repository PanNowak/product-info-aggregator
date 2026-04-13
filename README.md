# Product Information Aggregator

A Backend-for-Frontend (BFF) service built with Spring Boot and Kotlin Coroutines to aggregate agricultural product data across multiple internal domains.

## How to Run Locally

This project requires minimal setup. The upstream services (Catalog, Pricing, Availability, Customer) and their network latencies are simulated using a standalone WireMock Docker container.

**Prerequisites:**

*   **Git** (for cloning the repository)
*   **JDK 25** (optional, required for local builds and IDE development)
*   **Docker** and **Docker Compose**
*   **curl** (for testing the API endpoints)


1. Clone the repository and navigate to the root directory.
2. **(Optional) Build and Test Locally:**
   If you have JDK 25 installed, you can run the test suite and build the JAR locally:
   ```bash
   ./mvnw clean verify
   ```
3. Build and start the environment:
   ```bash
   docker compose up --build
   ```
4. The Aggregator service will be available on port `8080`, and WireMock on `8081`.
5. Test the endpoint:
   ```bash
   curl -H "X-Customer-Id: cust-456" "http://localhost:8080/api/v1/products/123?market=nl-NL"
   ```

*(Note: The WireMock stubs use a `lognormal` delay distribution to simulate realistic network jitter and long-tail latencies based on the assignment constraints).*

---

## Key Architecture Decisions & Trade-offs

I approached this problem primarily as a **Aggregation and Data Transformation** challenge. The architecture focuses on structured concurrency and explicit resilience boundaries.

* **Unified View Model (Monadic Wrappers):** Because this service acts as an Aggregator, I bypassed traditional Domain/DTO separation to avoid boilerplate. To handle partial failures explicitly, I used a Kotlin `sealed interface` (`Resolvable<T>`). This explicitly maps soft-dependency failures into `Unavailable` states, ensuring the frontend receives deterministic JSON rather than ambiguous `null` values.
* **Concurrency & Resilience via Coroutines:** I utilized Kotlin Coroutines (`async`/`await` within a `coroutineScope`) to fetch the four upstream services concurrently. This structured concurrency ensures that if the mandatory Catalog service fails, in-flight sibling requests are automatically cancelled, preventing wasted compute and I/O.
* **API Contract (Context Resolution):** Market is passed as a query parameter (`?market=NL`) because it fundamentally alters domain logic (pricing, stock), not just translation. Customer ID is passed via an `X-Customer-Id` header to simulate secure token extraction.
* **Exception Handling:** A failure in the mandatory Catalog service throws a `CatalogUnavailableException` mapped to an `HTTP 502 Bad Gateway`, correctly signaling an upstream fault rather than an internal 500 error.

---

## Design Question: Option A ("Related Products")

> *"The Assortment team wants to add a 'Related Products' service (200ms latency, 90% reliability). How would your design accommodate this? Should it be required or optional?"*

**It must absolutely be an Optional/Soft Dependency.** A 90% reliability SLA means 1 in 10 requests will fail. If this were a required dependency, the uptime of the entire Product Details page would artificially drop to a maximum of 90%.

**How the current design accommodates this:**
Currently, my Aggregator enforces a strict global timeout SLA of `150ms` (configured in `application.yml` via `aggregator.timeout-ms`). Because the Assortment team's p50 latency is `200ms`, adding it to the current `coroutineScope` would mean it *always* times out and falls back to an empty state, as it breaches our global budget.

To resolve this, we have two architectural options:
1. **Separate Endpoint (Preferred)**: Remove it from the main aggregation payload entirely. The BFF should expose a secondary, asynchronous endpoint (e.g., /api/v1/products/{id}/related). The frontend loads the core product instantly, and fires a background fetch for the related products, gracefully hiding the 200ms latency and 10% failure rate behind UI skeletons.
2. **The Aggregator Approach**: If it must be in the same payload, we would launch it in a separate coroutine with a dedicated, longer timeout (`withTimeout(250)`). If it fails or times out, the sealed interface resolves to Unavailable or Resolved(emptyList()), allowing the main product data to render safely.

---

## What I Would Do With More Time

Given the 3-4 hour time box, I prioritized the core concurrency model and the API contract. With more time, I would improve the following:

1. **Probabilistic Fault Injection in WireMock:** While I successfully implemented realistic latencies using `lognormal` distributions, standard WireMock JSON mappings do not easily support probabilistic HTTP 5xx errors (e.g., failing exactly 0.5% of the time for Pricing). I would implement a custom WireMock Java extension to strictly enforce the error rates at the network layer.
2. **Circuit Breaking (e.g. Resilience4j):** Currently, failures and timeouts are handled per-request via Kotlin's `withTimeout`. For production readiness, I would integrate Resilience4j to add proper Circuit Breakers. If the Availability service drops below its 98% SLA, the circuit should open, immediately returning the `Unavailable` fallback state without waiting for timeouts, protecting the downstream service from cascading failure.
3. **Caching Strategy:** I would implement a caching layer (e.g., Redis) with short TTLs for Catalog data to reduce network overhead, along with `Cache-Control` headers for the BFF response.
4. **Model Mapping**: Currently, the upstream data models (e.g. PricingData) are passed directly into the final API response. For production, I would decouple these by mapping the upstream representations into dedicated downstream DTOs, protecting the frontend from unexpected API changes in the internal domains. 
5. **Secure Token Extraction (Spring Security)**: The X-Customer-Id header is used as a pragmatic simulation. In a real environment, I would configure a Spring Security OAuth2ResourceServer to securely extract the customer identity directly from the JWT claims in the Security Context.
6. **Observability & Distributed Tracing**: In a fan-out aggregation pattern, debugging latency requires deep visibility. I would integrate Micrometer Tracing (OpenTelemetry) to automatically propagate standard W3C Trace Context headers to all upstream calls, allowing for seamless integration with tools like GCP Cloud Trace.