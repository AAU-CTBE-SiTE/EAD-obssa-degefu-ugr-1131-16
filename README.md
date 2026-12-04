# HTTP & Web Services Practice — Bank Accounts & Transfers

A Spring Boot bank API used to study HTTP, REST, idempotency, optimistic concurrency, GraphQL, and gRPC. The domain is accounts and money transfers (payments), with seeded customers `USER-A` and `USER-B`.

---

## 1. Project overview

| Area | Content |
| --- | --- |
| Domain | Customers, accounts, ledger transactions, transfers |
| REST | `/v1/accounts`, `/v1/transfers`, Problem Details, cursor pagination, BOLA, OpenAPI |
| Concurrency | `Idempotency-Key`, ETag / `If-Match`, JPA `@Version` |
| GraphQL | Home-screen query, `createTransfer` mutation, `@BatchMapping`, max query depth |
| gRPC | Protobuf service (unary + server stream), status mapping, Java client, deadlines |
| Docs in this README | HTTP wire concepts, caching policy, API-style ADRs |

**Stack:** Java 21, Spring Boot 3.5.7, Spring Web, Spring Data JPA, H2, springdoc-openapi, Spring GraphQL, gRPC Java, REST Assured.

---

## 2. Repository location

```text
C:\Users\User\Desktop\My files\4Y1S\EAD\Lab\http_web_services_wt
```

```powershell
cd "C:\Users\User\Desktop\My files\4Y1S\EAD\Lab\http_web_services_wt"
git branch --show-current
```

---

## 3. Architecture

```text
Client (Postman / mobile / partner)
        |
        +-- HTTP REST  :8080  /v1/...
        +-- GraphQL    :8080  /graphql
        +-- gRPC       :9090  (Spring profile "grpc")
                |
         AccountService / TransferService
                |
              H2 (bankdb)
```

Requests identify the caller with header **`X-User-Id`** (`USER-A` or `USER-B`). Account operations enforce ownership (BOLA): a caller only accesses their own accounts.

---

## 4. Lab 1 — HTTP on the wire

Useful reference commands against a public echo service:

| # | Command | Observation |
| --- | --- | --- |
| 1 | `curl -v https://httpbin.org/get` | TLS, ALPN (`h2` / `http/1.1`), request line, status, headers, body |
| 2 | `curl -v -L https://httpbin.org/redirect/2` | `3xx` responses and `Location`, then followed requests |
| 3 | `curl -s https://httpbin.org/headers -H "X-Request-ID: lab1-team7"` | Custom request headers |
| 4 | `curl -o /dev/null -s https://httpbin.org/get -w "%{time_connect} %{time_appconnect} %{time_starttransfer}\n"` | Connect / TLS / time-to-first-byte |

### Common headers

| Header | Side | Purpose |
| --- | --- | --- |
| `Host` | Request | Target authority (required on HTTP/1.1) |
| `User-Agent` | Request | Client identity |
| `Accept` | Request | Preferred response media types |
| `Content-Type` | Request / Response | Body format (`application/json`, …) |
| `Authorization` | Request | Credentials (Bearer, Basic, …) |
| `X-Request-ID` | Request / Response | Correlation id; this API echoes it |
| `Location` | Response | URI of a created or redirected resource |
| `Cache-Control` | Response | Freshness and store directives |
| `ETag` | Response | Validator for conditional requests |
| `Idempotency-Key` | Request | Safe retry key for `POST /v1/transfers` |

### Browser DevTools

- Protocol column: `h2` / `h3`
- Timing waterfall for one request
- Five request headers and five response headers on a real navigation

---

## 5. Lab 2 — Methods, status codes, and caching

### Reference behaviours (httpbin)

| Call | Point |
| --- | --- |
| `DELETE /delete` | Method semantics |
| `POST /get` | **405 Method Not Allowed** and `Allow` |
| `/status/429` | Rate limiting |
| `/status/503` | Service unavailable |
| `/cache/60` | `Cache-Control: max-age=60` |
| `/etag/v42` with `If-None-Match` | Conditional request; **200** becomes **304** when unchanged |

The `Allow` header on a 405 response lists the methods the resource accepts.

### Caching policy for this bank API

| Endpoint | Cacheability | Notes |
| --- | --- | --- |
| `GET /v1/accounts` | no-store | User-specific; balances change |
| `GET /v1/accounts/{id}` | private + ETag | Not for shared/public caches |
| `GET /v1/accounts/{id}/transactions` | private | Contains money-movement detail |
| `POST /v1/accounts` | no-store | Creates state |
| `PATCH /v1/accounts/{id}` | no-store | Conditional write with `If-Match` |
| `POST /v1/transfers` | no-store | Money movement; retries use idempotency keys |
| `GET /v1/transfers/{id}` | private | Per-user; not public |
| `/v3/api-docs` | cacheable in principle | Spec document |
| `POST /graphql` | no-store | Personalized POST |
| gRPC RPCs | not HTTP-cached | Use deadlines and application retries |

Balances and PII default to `Cache-Control: no-store`. ETags in this project support **optimistic concurrency**, not public CDN caching.

---

## 6. Lab 3 — Accounts and transfers REST API

### Endpoints

| Method | Path | Behaviour |
| --- | --- | --- |
| GET | `/v1/accounts?owner=&limit=&after=` | Cursor pagination; `limit` max 100 |
| GET | `/v1/accounts/{id}` | Returns body and `ETag` |
| POST | `/v1/accounts` | `201` and `Location` |
| GET | `/v1/accounts/{id}/transactions` | Owner-scoped ledger |
| PATCH | `/v1/accounts/{id}` | Requires `If-Match` |
| POST | `/v1/transfers` | Requires `Idempotency-Key` |
| GET | `/v1/transfers/{id}` | Readable by owner of the source account |

### API rules

- Validation failures → **400** Problem Details
- Business rule failures (insufficient funds, currency mismatch) → **422**
- Money amounts are decimal **strings** in JSON (`"1000.00"`); persistence uses `BigDecimal`
- `X-Request-ID` is accepted or generated and returned
- Owner checks on account access (BOLA)
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI document: `http://localhost:8080/v3/api-docs`

### Request headers

```http
X-User-Id: USER-A
X-Request-ID: optional-correlation-id
```

---

## 7. Lab 4 — Idempotency and optimistic concurrency

### Idempotency on `POST /v1/transfers`

| Case | Result |
| --- | --- |
| New key | Transfer is created and stored with the key |
| Same key, same body | Stored transfer is replayed (`201`, same id) |
| Same key, different body | **422** idempotency conflict |
| Same key still in progress | **409** |
| Parallel requests with the same key | A single debit is applied |

### Optimistic concurrency on accounts

- `GET /v1/accounts/{id}` returns `ETag: "<version>"` from `@Version`
- `PATCH` without `If-Match` → **428**
- Stale `If-Match` → **412**
- Matching `If-Match` → update succeeds and a new ETag is returned

---

## 8. Lab 5 — GraphQL

Schema file: `src/main/resources/graphql/schema.graphqls`

```graphql
query Home {
  me {
    name
    accounts {
      id
      balance
      transactions { amount bookedAt }
    }
  }
}
```

- `createTransfer` mutation delegates to `TransferService`
- `@BatchMapping` loads transactions for multiple accounts in one database round trip
- Maximum query depth: `app.graphql.max-depth` (default `7`)
- GraphiQL: `http://localhost:8080/graphiql`
- GraphQL HTTP calls also require `X-User-Id`

---

## 9. Lab 6 — gRPC

### Proto

`src/main/proto/bank_transfer.proto`

- `CreateTransfer` — unary
- `WatchAccount` — server streaming account snapshots

### Start with gRPC enabled

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--spring.profiles.active=grpc"
```

REST remains on port **8080**. gRPC listens on **9090** with server reflection enabled.

### Status mapping

| HTTP-style problem | gRPC status |
| --- | --- |
| 400 | `INVALID_ARGUMENT` |
| 403 | `PERMISSION_DENIED` |
| 404 | `NOT_FOUND` |
| 409 | `ABORTED` |
| 422 | `FAILED_PRECONDITION` |

### Java client and deadlines

`GrpcTransferClientDemo` performs a unary transfer, then calls `WatchAccount` with a **300 ms** deadline. The stream emits events with short delays, so the client typically receives **`DEADLINE_EXCEEDED`**.

```powershell
.\mvnw.cmd -q exec:java "-Dexec.mainClass=com.ob22a.bank.grpc.GrpcTransferClientDemo"
```

The application must already be running with the `grpc` profile.

---

## 10. Lab 7 — Compare API styles (ADRs)

### Home-screen load shape

| Style | Round trips for customer + accounts + last transactions | Payload | Fit |
| --- | --- | --- | --- |
| REST | One list call plus per-account transaction calls, unless an aggregate endpoint exists | Multiple JSON resources | Clear HTTP semantics; can be chatty |
| GraphQL | One query | Client-shaped JSON | Controls over/under-fetch; needs depth limits |
| gRPC | One unary aggregate RPC or a stream | Protobuf | Stable internal or mobile contracts; deadlines |

Latency percentiles (p50 / p95) can be measured with a load tool such as k6 against a running instance.

### ADR-001 — Mobile app

- **Context:** Home screen needs customer, accounts, and recent transactions over variable networks.
- **Options:** REST · GraphQL · gRPC
- **Decision:** GraphQL for mobile reads; mutations reuse the transfer service.
- **Consequences:** Single round trip; depth and auth must be enforced; HTTP caching is weaker than for REST GETs.

### ADR-002 — Partner API

- **Context:** External integrators need documented resources and status codes.
- **Decision:** REST + OpenAPI under `/v1/...`, Problem Details, idempotent POSTs.
- **Consequences:** Wide tooling support; URI versioning; familiar HTTP error model.

### ADR-003 — Fraud / internal streaming

- **Context:** Low-latency internal checks and account watch streams.
- **Decision:** gRPC (unary + server streaming).
- **Consequences:** Compact payloads and deadlines; weaker browser support; strong fit for service-to-service traffic.

---

## 11. Project structure

```text
http_web_services_wt/
  pom.xml
  README.md
  src/main/java/com/ob22a/bank/
    web/          REST controllers, DTOs, Problem Details
    service/      AccountService, TransferService
    model/        JPA entities (@Version on Account)
    graphql/      Controllers, depth config, auth interceptor
    grpc/         Service implementation, server bootstrap, client demo
    security/     X-User-Id request context
  src/main/proto/bank_transfer.proto
  src/main/resources/graphql/schema.graphqls
  src/test/java/  REST Assured and GraphQL tests
```

---

## 12. Seed data

| User | Accounts |
| --- | --- |
| `USER-A` | `ACC-001` (1000.00 ETB), `ACC-002` (250.00 ETB) |
| `USER-B` | `ACC-003` (500.00 ETB) |

---

## 13. Run

```powershell
cd "C:\Users\User\Desktop\My files\4Y1S\EAD\Lab\http_web_services_wt"
.\mvnw.cmd spring-boot:run
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--spring.profiles.active=grpc"
.\mvnw.cmd test
```

### Example transfer

```http
POST /v1/transfers
X-User-Id: USER-A
Idempotency-Key: demo-1
Content-Type: application/json

{
  "fromAccountId": "ACC-001",
  "toAccountId": "ACC-003",
  "amount": "25.00",
  "currency": "ETB"
}
```

---

## 14. Automated tests

`mvnw test` covers:

- BOLA (user A cannot read user B’s account)
- Validation **400** and business-rule **422**
- Idempotent replay and conflicting body
- Parallel idempotent transfer with a single debit
- ETag missing (**428**) and stale (**412**)
- OpenAPI document availability
- GraphQL depth rejection and a shallow successful query

---

## 15. Summary

1. HTTP layers TCP, TLS/ALPN, headers, and bodies.
2. Methods and status codes are part of the contract (`Allow`, 304, 429, 503).
3. Banking responses with balances or PII default to no-store; ETags protect concurrent writers.
4. REST suits resource APIs and partner OpenAPI contracts.
5. Idempotency keys make POST retries safe for transfers.
6. `@Version` with `If-Match` prevents lost updates.
7. GraphQL reduces mobile round trips; batching addresses N+1; depth limits bound cost.
8. gRPC suits internal binary contracts with explicit deadlines and status codes.
9. API style choices are recorded as ADRs tied to each client class.
