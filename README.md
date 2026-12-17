# Enterprise Microservices Platform

A production-oriented learning portfolio project demonstrating how to design, implement, test, and operate a small Spring Boot microservices ecosystem.

**Author:** Jayendra Achen  
**GitHub:** [@jayendraach-del](https://github.com/jayendraach-del)

## Current scope

The platform includes four independently deployable services:

| Service | Responsibility | Local port |
|---|---|---:|
| Customer Service | Customer profile lifecycle | 8081 |
| Product Service | Product catalog lifecycle | 8082 |
| Order Service | Order creation and lifecycle events | 8083 |
| Inventory Service | Stock initialization, lookup and order reservations | 8084 |
| Number Printer | Prints numbers 1 through 10 on startup | — |

Infrastructure:
- Java 21 and Spring Boot 3.5
- Maven multi-module build
- PostgreSQL with a separate database per service
- Apache Kafka (KRaft mode) for order events
- Actuator health endpoints
- Bean Validation and centralized API error responses
- Docker Compose for local infrastructure

## Inventory setup

New PostgreSQL volumes create `inventory_db` automatically. For an existing volume,
run this once with PostgreSQL running. It creates only missing databases.

```sh
docker compose exec -T postgres psql -U platform -d postgres -v ON_ERROR_STOP=1 -f /docker-entrypoint-initdb.d/01-init.sql
```

Send `{"productId":"11111111-1111-1111-1111-111111111111","availableQuantity":10}`
to `POST /api/v1/inventory`. Reserved stock starts at zero. Repeating initialization
returns 409. Use `GET /api/v1/inventory/{productId}` to read stock.

## Architecture

```mermaid
flowchart LR
  Client[API Client] --> C[Customer Service :8081]
  Client --> P[Product Service :8082]
  Client --> O[Order Service :8083]
  Client --> I[Inventory Service :8084]
  I --> IDB[(inventory_db)]
  C --> CDB[(customer_db)]
  P --> PDB[(product_db)]
  O --> ODB[(order_db)]
  O --> K[(Kafka: order-created)]
  K --> I
```

Each service owns its data store. Order creation writes the order and a serialized
`OrderCreatedEvent` to the same database transaction. The outbox publisher reuses
that payload on retries. Version 1 includes a UUID `eventId`, integer `eventVersion`,
`orderId`, `customerId`, `productId`, positive integer `quantity` and `occurredAt`.
Legacy messages without an event ID use the order ID for deduplication.

### Inventory consumer

The `inventory-service` group reads `order-created` from the earliest retained offset
when it has no committed position. Initialize stock before first startup if historical
orders should reserve it. Missing or insufficient stock creates a final `REJECTED`
reservation. Restocking and replaying the same order will not change that decision.

PostgreSQL commits the event claim, unique order reservation and stock change together.
Kafka commits the record offset afterward. A crash between commits can cause redelivery.
Keep processed IDs and reservations for the entire replay window.

Technical failures get three retries one second apart. Malformed messages and unsupported
versions go directly to `order-created.DLT`. Monitor the dead-letter topic and consumer
lag. Provision both topics when auto-creation is disabled. If dead-letter publishing
fails the record remains eligible for redelivery and can block its partition.
After investigating, replay corrected messages to the source topic with their original IDs.
Dead-letter writes can repeat after a crash. There is no automatic replay.

## Prerequisites

- JDK 21
- Maven 3.9+
- Docker Desktop / Docker Engine with Compose
- Git

## Run locally

1. Start infrastructure:

   ```bash
   docker compose up -d
   ```

2. Build all services:

   ```bash
   mvn clean verify
   ```

3. Start each service in a separate terminal:

   ```bash
   mvn -pl customer-service spring-boot:run
   mvn -pl product-service spring-boot:run
   mvn -pl order-service spring-boot:run
   mvn -pl inventory-service spring-boot:run
   mvn -pl number-printer spring-boot:run
   ```

4. Check health:

   ```bash
   curl http://localhost:8081/actuator/health
   curl http://localhost:8082/actuator/health
   curl http://localhost:8083/actuator/health
   curl http://localhost:8084/actuator/health
   ```

## Sample API calls

Create a customer:

```bash
curl -X POST http://localhost:8081/api/v1/customers \
  -H 'Content-Type: application/json' \
  -d '{"name":"Alex Morgan","email":"alex@example.com"}'
```

Create a product:

```bash
curl -X POST http://localhost:8082/api/v1/products \
  -H 'Content-Type: application/json' \
  -d '{"name":"Wireless Headphones","sku":"AUDIO-100","price":149.99}'
```

Create an order (use an existing customer UUID):

```bash
curl -X POST http://localhost:8083/api/v1/orders \
  -H 'Content-Type: application/json' \
  -d '{"customerId":"00000000-0000-0000-0000-000000000001","productId":"00000000-0000-0000-0000-000000000002","quantity":1}'
```

Inventory decisions remain local. Order status stays `CREATED` until outcome publishing
and order coordination are implemented. Customer and product existence checks and
payment authorization are also pending.

## Configuration

Services use environment variables with local defaults. Do not commit secrets. For real deployments, use a secrets manager and environment-specific configuration.

## Engineering roadmap

- [x] Independent Spring Boot services and Maven reactor
- [x] Service-owned PostgreSQL databases
- [x] Kafka order-created event
- [x] Validation, consistent error payloads, health endpoints
- [x] Docker Compose infrastructure and CI workflow
- [ ] API Gateway and service-to-service authentication
- [x] Transactional outbox and idempotent inventory reservation
- [ ] HTTP idempotency keys, inventory outcome events and Saga orchestration
- [ ] Resilience4j retries, timeouts, and circuit breakers
- [ ] Testcontainers integration tests and contract tests
- [ ] OpenTelemetry, Prometheus, and Grafana
- [ ] Kubernetes manifests and deployment pipeline

## Design principles

- Database-per-service ownership
- Explicit API contracts and DTOs
- Stateless service instances
- Fail-fast input validation
- Health and readiness visibility
- Automated build verification
- Incremental delivery with documented trade-offs

## License

MIT. See [LICENSE](LICENSE).
