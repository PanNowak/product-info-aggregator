# ADR 003: Concurrency & Resilience via Kotlin Coroutines

## Context

The service must aggregate data from four HTTP services concurrently within strict latency SLAs. A failure in the Catalog service must halt the request, while failures in other services must trigger fallbacks.

## Decision

We bypassed heavy, external circuit-breaking libraries (like Resilience4j) in favor of Kotlin Coroutines with native structured concurrency (`coroutineScope`, `async`, `await`) and standard timeout blocks (`withTimeout`). We utilize Spring's reactive `WebClient` bridged to coroutines via `awaitBody()`.

## Rationale & Consequences

### Pros
*   Highly resource-efficient and non-blocking, making it ideal for scalable cloud deployments (like GCP Cloud Run).
*   Structured concurrency ensures that if the mandatory Catalog request fails, in-flight soft dependency requests are automatically cancelled, saving network bandwidth and compute.

### Cons
*   Does not provide advanced circuit-breaking (e.g., opening a circuit after a 50% failure rate over 10 seconds). For the scope of this assignment, individual request timeouts and `runCatching` fallbacks provide the exact required resilience without configuration bloat.
