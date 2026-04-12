# Kramp Mock Upstream Services

A single WireMock instance simulating all four upstream services.

## Endpoints

All services run on **`localhost:8080`**, differentiated by URL path:

| Service              | Base path                      | Reliability | Latency (median) |
|----------------------|--------------------------------|-------------|------------------|
| Catalog Service      | `/api/catalog/products/{id}`   | 99.9%       | ~50ms            |
| Pricing Service      | `/api/pricing/products/{id}`   | 99.5%       | ~80ms            |
| Availability Service | `/api/availability/products/{id}` | 98%      | ~100ms           |
| Customer Service     | `/api/customers/{id}`          | 99%         | ~60ms            |

## Start

```bash
docker compose up -d
docker compose ps   # wait until healthy
```

## Example requests

```bash
# Catalog
curl "http://localhost:8080/api/catalog/products/PUMP-HYD-001?market=pl-PL"

# Pricing — with customer discount
curl "http://localhost:8080/api/pricing/products/PUMP-HYD-001?market=nl-NL&customerId=CUST-42"

# Pricing — anonymous
curl "http://localhost:8080/api/pricing/products/PUMP-HYD-001?market=de-DE"

# Availability
curl "http://localhost:8080/api/availability/products/PUMP-HYD-001?market=nl-NL"

# Customer
curl "http://localhost:8080/api/customers/CUST-42"
```

## How failures are simulated

WireMock uses **weighted stubs**: when multiple stubs match the same request, one is
chosen at random proportional to its weight. A 98% reliable service is two stubs —
`weight: 980` (success) and `weight: 20` (503).

Verify it yourself:
```bash
for i in $(seq 1 100); do
  curl -s -o /dev/null -w "%{http_code}\n" \
    "http://localhost:8080/api/availability/products/PUMP-HYD-001"
done | sort | uniq -c
```

## How latency is simulated

All stubs use a **lognormal delay distribution** instead of a fixed value:
```json
"delayDistribution": { "type": "lognormal", "median": 100, "sigma": 0.3 }
```
This produces realistic latency with occasional slow outliers, matching real service
behaviour far better than a constant delay.

## WireMock Admin API

```bash
curl http://localhost:8080/__admin/mappings          # all registered stubs
curl http://localhost:8080/__admin/requests          # recent request journal
curl -X DELETE http://localhost:8080/__admin/requests  # clear journal
curl http://localhost:8080/__admin/health
```

## Connecting your aggregator service

The container joins the `kramp-mock-network` bridge network.
Add this to your aggregator's `docker-compose.yml` to share it:

```yaml
networks:
  kramp-mock-network:
    external: true
```

Then reach the mock at `http://mock-upstream-services:8080`.

## Stop

```bash
docker compose down
```
