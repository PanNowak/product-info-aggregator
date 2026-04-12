# ADR 002: API Contract - Context Resolution

## Context

The service requires three inputs: Product ID, Market/Language, and an optional Customer ID. We needed a secure and semantically correct way to accept these parameters over HTTP.

## Decision

We expose a single GET endpoint. The market is passed as a query parameter (`?market=nl-NL`). The Customer ID is passed via a custom HTTP header (`X-Customer-Id`).

## Rationale & Consequences

### Market as Query Param
The market dictates core business logic (pricing rules, warehouse routing), altering the state of the resource itself, rather than just being a display language. Therefore, it belongs in the URI, not in the `Accept-Language` header.

### Customer ID as Header
Passing Customer IDs in the URI introduces Insecure Direct Object Reference (IDOR) vulnerabilities. Passing it via a header simulates a secure production environment where this identity would be extracted from an authenticated JWT (Spring Security Context).
