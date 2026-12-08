# HTTP & Web Services Practice — Bank Accounts & Transfers

A Spring Boot banking API designed to explore HTTP, REST, idempotency, optimistic concurrency, GraphQL, and gRPC.

The application models customers, bank accounts, ledger transactions, and money transfers. It includes seeded customers `USER-A` and `USER-B` for testing authentication and account ownership.

## 1. Project Overview

| Area | Features |
|---|---|
| REST API | Accounts, transfers, Problem Details, cursor pagination, BOLA, OpenAPI |
| HTTP | Methods, status codes, headers, caching, conditional requests |
| Concurrency | Idempotency keys, ETags, `If-Match`, JPA `@Version` |
| GraphQL | Queries, mutations, batching, query depth limits |
| gRPC | Protobuf, unary RPC, server streaming, status mapping, deadlines |
| Architecture | API design decisions (ADRs), service-layer architecture |

**Technology Stack:** Java 21, Spring Boot 3.5.7, Spring Web, Spring Data JPA, H2, springdoc-openapi, Spring GraphQL, gRPC Java, and REST Assured.

## 2. Architecture

```text
Client (Postman / Mobile App / Partner)
                 |
       +---------+---------+
       |         |         |
      REST    GraphQL     gRPC
     :8080     :8080      :9090
       |         |         |
       +---------+---------+
                 |
       AccountService
       TransferService
                 |
              H2
           (bankdb)
```

- REST and GraphQL use port `8080`.
- gRPC uses port `9090` and requires the `grpc` Spring profile.
- `AccountService` and `TransferService` contain the core business logic.
- H2 is used for persistence.

**Request identification:** Clients identify themselves using the `X-User-Id` header (`USER-A` or `USER-B`). Account ownership is enforced to prevent Broken Object Level Authorization (BOLA), ensuring users can only access their own accounts.

## 3. Lab 1 — HTTP Fundamentals

HTTP communication involves requests, responses, headers, status codes, and message bodies. HTTPS additionally uses TLS to secure communication.

### Practical commands

The following commands use [httpbin](https://httpbin.org/) as a public HTTP testing service.

| Command | What it demonstrates |
|---|---|
| `curl -v https://httpbin.org/get` | TLS, ALPN, request line, headers, status, and response body |
| `curl -v -L https://httpbin.org/redirect/2` | HTTP redirects and the `Location` header |
| `curl -s https://httpbin.org/headers -H "X-Request-ID: lab1-team7"` | Custom request headers |
| `curl -o /dev/null -s https://httpbin.org/get -w "%{time_connect} %{time_appconnect} %{time_starttransfer}\n"` | Connection time, TLS time, and time to first byte |

### Important HTTP Headers

| Header | Purpose |
|---|---|
| `Host` | Identifies the target authority in HTTP/1.1 |
| `User-Agent` | Identifies the client |
| `Accept` | Specifies acceptable response media types |
| `Content-Type` | Specifies the request or response body format |
| `Authorization` | Carries authentication credentials |
| `X-Request-ID` | Correlates requests and responses |
| `Location` | Identifies a created or redirected resource |
| `Cache-Control` | Controls caching behavior |
| `ETag` | Identifies a particular resource version |
| `Idempotency-Key` | Makes transfer retries safe |

### Browser Developer Tools

The Network tab can be used to inspect:

- HTTP protocol versions (`h2`, `h3`).
- Request and response headers.
- Request timing and network waterfalls.
- Status codes and response bodies.

## 4. Lab 2 — HTTP Methods, Status Codes, and Caching

### HTTP Method and Status Code Demonstrations

| Request | Concept |
|---|---|
| `DELETE /delete` | DELETE method semantics |
| `POST /get` | `405 Method Not Allowed` and the `Allow` header |
| `/status/429` | Rate limiting |
| `/status/503` | Service unavailable |
| `/cache/60` | Cache freshness using `max-age=60` |
| `/etag/v42` with `If-None-Match` | Conditional requests and `304 Not Modified` |

The `Allow` header in a `405` response identifies the HTTP methods supported by the resource.

### Caching Policy

The banking API uses different caching policies depending on the sensitivity and behavior of each endpoint.

| Endpoint | Caching Policy | Reason |
|---|---|---|
| `GET /v1/accounts` | `no-store` | User-specific account information |
| `GET /v1/accounts/{id}` | Private + ETag | Supports conditional requests |
| `GET /v1/accounts/{id}/transactions` | Private | Contains financial information |
| `POST /v1/accounts` | `no-store` | Creates resources |
| `PATCH /v1/accounts/{id}` | `no-store` | Modifies account state |
| `POST /v1/transfers` | `no-store` | Performs financial transactions |
| `GET /v1/transfers/{id}` | Private | User-specific transfer information |
| `/v3/api-docs` | Cacheable in principle | API specification |
| `POST /graphql` | `no-store` | Personalized GraphQL requests |
| gRPC RPCs | Not HTTP-cached | Uses application-level retry and deadline mechanisms |

**Important:** Balances and personally identifiable information (PII) should use `Cache-Control: no-store`. ETags in this application primarily support optimistic concurrency rather than public CDN caching.

## 5. Lab 3 — Accounts and Transfers REST API

### API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| GET | `/v1/accounts?owner=&limit=&after=` | Retrieves accounts using cursor pagination |
| GET | `/v1/accounts/{id}` | Retrieves an account and its ETag |
| POST | `/v1/accounts` | Creates an account and returns `201` with `Location` |
| GET | `/v1/accounts/{id}/transactions` | Retrieves an account's transaction history |
| PATCH | `/v1/accounts/{id}` | Updates an account using `If-Match` |
| POST | `/v1/transfers` | Creates a transfer using an idempotency key |
| GET | `/v1/transfers/{id}` | Retrieves a transfer owned by the source account's owner |

### API Design Rules

- Validation errors return `400 Bad Request` using Problem Details.
- Business rule violations, such as insufficient funds or currency mismatches, return `422 Unprocessable Content`.
- Monetary amounts are represented as decimal strings in JSON (e.g., `"1000.00"`) and persisted using Java `BigDecimal`.
- `X-Request-ID` is accepted from the client or generated by the application and returned in the response.
- Account ownership is checked before allowing access to account resources.
- Account listing supports cursor pagination with a maximum page size of 100.

### Request Headers

```http
X-User-Id: USER-A
X-Request-ID: optional-correlation-id
```

### API Documentation

Once the application is running:

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI specification: `http://localhost:8080/v3/api-docs`

## 6. Lab 4 — Idempotency and Optimistic Concurrency

### Idempotency

Idempotency ensures that repeating the same request does not accidentally perform the same operation multiple times.

This is especially important for financial transactions. For example, if a client sends a transfer request but does not receive a response because of a network failure, it may retry the request.

The `Idempotency-Key` header allows the server to recognize that the retry represents the same operation.

For `POST /v1/transfers`:

| Scenario | Expected Result |
|---|---|
| New key | Creates and stores a transfer |
| Same key and same request body | Replays the original response (`201`, same transfer ID) |
| Same key and different request body | `422` idempotency conflict |
| Same key while the original request is processing | `409` conflict |
| Parallel requests using the same key | Only one debit is applied |

### Optimistic Concurrency

Optimistic concurrency prevents multiple clients from unintentionally overwriting each other's changes.

This application uses JPA's `@Version` annotation and HTTP ETags.

**How it works:**

1. A client retrieves an account using `GET /v1/accounts/{id}`.
2. The server returns an ETag representing the current account version.
3. The client sends an update using `PATCH` and includes the ETag in `If-Match`.
4. The server checks whether the version is still current.
5. If the version matches, the update succeeds and a new ETag is returned.

| Scenario | HTTP Response |
|---|---|
| Missing `If-Match` | `428 Precondition Required` |
| Stale ETag | `412 Precondition Failed` |
| Matching ETag | Update succeeds |

This prevents lost updates when multiple clients modify the same account concurrently.

## 7. Lab 5 — GraphQL

The GraphQL schema is located at:

`src/main/resources/graphql/schema.graphqls`

### Example Query

```graphql
query Home {
  me {
    name
    accounts {
      id
      balance
      transactions {
        amount
        bookedAt
      }
    }
  }
}
```

### Implementation Features

- `createTransfer` mutation delegates business operations to `TransferService`.
- `@BatchMapping` loads transactions for multiple accounts in a single database round trip, helping prevent the N+1 query problem.
- Maximum query depth is configurable through `app.graphql.max-depth` (default: `7`).
- GraphiQL is available at `http://localhost:8080/graphiql`.
- GraphQL requests also require the `X-User-Id` header.

**Why GraphQL?**

GraphQL allows clients to request exactly the data they need instead of making multiple REST requests or receiving unnecessarily large responses. Query depth limits help control expensive nested queries.

## 8. Lab 6 — gRPC

The application also exposes banking operations through gRPC using Protocol Buffers.

### Protocol Definition

Located at:

`src/main/proto/bank_transfer.proto`

The service provides two RPC operations:

| RPC | Type | Description |
|---|---|---|
| `CreateTransfer` | Unary | Creates a money transfer |
| `WatchAccount` | Server streaming | Streams account snapshots |

### Running the Application with gRPC

Start the application with the `grpc` Spring profile:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--spring.profiles.active=grpc"
```

REST remains available on port `8080`, while gRPC listens on port `9090` with server reflection enabled.

### HTTP and gRPC Status Mapping

The application maps HTTP-style errors to appropriate gRPC status codes.

| HTTP Error | gRPC Status |
|---|---|
| 400 | `INVALID_ARGUMENT` |
| 403 | `PERMISSION_DENIED` |
| 404 | `NOT_FOUND` |
| 409 | `ABORTED` |
| 422 | `FAILED_PRECONDITION` |

### Java Client and Deadlines

`GrpcTransferClientDemo` demonstrates a unary transfer followed by a `WatchAccount` streaming request.

The streaming request uses a **300 ms deadline**. Because the server emits events with short delays, the client typically receives `DEADLINE_EXCEEDED`.

Run the client using:

```powershell
.\mvnw.cmd -q exec:java "-Dexec.mainClass=com.ob22a.bank.grpc.GrpcTransferClientDemo"
```

The application must already be running with the `grpc` profile.

**Key concept:** Deadlines prevent clients from waiting indefinitely for an RPC to complete. They are particularly important in distributed systems where network delays and service failures are possible.

## 9. Lab 7 — Comparing API Styles (Architecture Decision Records)

Different API styles offer different advantages depending on the client and communication requirements.

### Home-Screen Request Comparison

Consider a mobile application that needs customer information, accounts, and recent transactions.

| API Style | Requests | Advantages | Limitations |
|---|---|---|---|
| REST | One account-list request plus transaction requests per account, unless an aggregate endpoint exists | Clear HTTP semantics and resource-oriented design | Can require multiple round trips |
| GraphQL | One query | Client controls the requested data | Requires query complexity and authorization controls |
| gRPC | One aggregate unary RPC or a stream | Compact Protobuf messages and explicit deadlines | Weaker browser support |

Latency percentiles (p50 and p95) can be measured using a load-testing tool such as k6.

### ADR-001 — Mobile Application

- **Context:** The mobile home screen needs customer details, accounts, and recent transactions over potentially unreliable networks.
- **Options:** REST, GraphQL, and gRPC.
- **Decision:** GraphQL for mobile read operations. Mutations reuse the existing transfer service.
- **Consequences:** Reduces the number of client round trips, but requires query depth limits and proper authorization. HTTP caching is also less straightforward than with REST GET requests.

### ADR-002 — External Partner API

- **Context:** External integrators need documented resources, predictable status codes, and broad tooling support.
- **Decision:** REST with OpenAPI, URI versioning under `/v1/...`, Problem Details, and idempotent POST operations.
- **Consequences:** Provides familiar HTTP semantics and compatibility with common API tools.

### ADR-003 — Internal Streaming and Fraud Checks

- **Context:** Internal services need low-latency communication and account event streaming.
- **Decision:** gRPC using unary and server-streaming RPCs.
- **Consequences:** Provides compact messages, explicit deadlines, and strong service-to-service communication. Browser support is less straightforward.

## 10. Project Structure

```text
http_web_services_wt/
├── pom.xml
├── README.md
└── src/
    ├── main/
    │   ├── java/com/ob22a/bank/
    │   │   ├── web/          REST controllers, DTOs, Problem Details
    │   │   ├── service/      AccountService, TransferService
    │   │   ├── model/        JPA entities and @Version
    │   │   ├── graphql/      GraphQL controllers and configuration
    │   │   ├── grpc/         gRPC service, bootstrap, client demo
    │   │   └── security/     X-User-Id request context
    │   ├── proto/
    │   │   └── bank_transfer.proto
    │   └── resources/
    │       └── graphql/
    │           └── schema.graphqls
    └── test/
        └── java/             REST Assured and GraphQL tests
```

## 11. Seed Data

The application initializes two customers and three accounts.

| User | Account | Initial Balance |
|---|---|---:|
| `USER-A` | `ACC-001` | 1000.00 ETB |
| `USER-A` | `ACC-002` | 250.00 ETB |
| `USER-B` | `ACC-003` | 500.00 ETB |

## 12. Running the Application

Run these commands from the project root.

### Start the application (REST and GraphQL)

```powershell
.\mvnw.cmd spring-boot:run
```

### Start with gRPC enabled

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--spring.profiles.active=grpc"
```

### Run automated tests

```powershell
.\mvnw.cmd test
```

### Example Transfer Request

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

## 13. Automated Tests

Run the test suite using:

```powershell
.\mvnw.cmd test
```

The tests cover:

- **BOLA protection:** User A cannot access User B's account.
- **Validation:** Invalid requests return `400`.
- **Business rules:** Business rule violations return `422`.
- **Idempotency:** Repeated requests replay the original transfer.
- **Idempotency conflicts:** Reusing a key with a different body is rejected.
- **Concurrency:** Parallel requests with the same idempotency key result in a single debit.
- **ETag handling:** Missing ETags return `428`, and stale ETags return `412`.
- **OpenAPI:** API documentation is accessible.
- **GraphQL:** Query depth restrictions and successful shallow queries are tested.

## 14. Key Learning Outcomes

This project demonstrates the following concepts:

1. **HTTP fundamentals:** Understanding TCP, TLS, ALPN, headers, request bodies, and response structures.
2. **HTTP methods and status codes:** Using appropriate methods, status codes, and headers such as `Allow`.
3. **HTTP caching:** Applying cache-control policies to sensitive banking information.
4. **REST API design:** Designing resource-oriented APIs with pagination, validation, and OpenAPI documentation.
5. **BOLA prevention:** Enforcing resource ownership and authorization.
6. **Idempotency:** Making financial POST requests safe to retry.
7. **Optimistic concurrency:** Using ETags, `If-Match`, and JPA `@Version` to prevent lost updates.
8. **GraphQL:** Reducing client round trips, using batching to prevent N+1 queries, and controlling query complexity.
9. **gRPC:** Implementing Protobuf-based communication, streaming, status mapping, and deadlines.
10. **API architecture decisions:** Evaluating REST, GraphQL, and gRPC based on actual application requirements.

