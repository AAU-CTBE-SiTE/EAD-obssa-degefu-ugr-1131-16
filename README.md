# Lab 09 — Spring Boot Microservices (`customer-service` & `order-service`)

The single-application REST API from Labs 05, 07, and 08 is decomposed into **two independent Spring Boot 4.2.0 microservices**: `customer-service` (port **8082**, backed by **MySQL**) and `order-service` (port **8081**, backed by **MongoDB**). Services communicate synchronously over HTTP using Spring’s **`RestClient`**, enforce input contracts with **Java `record` DTOs** and **Bean Validation (`@Valid`)**, and translate both local and remote failures into structured HTTP error responses via **`@RestControllerAdvice`**.

## What this lab is for (quick orientation)

This branch introduces core microservice patterns in Spring Boot: **database-per-service** with **polyglot persistence** (relational SQL + document NoSQL), **DTO isolation** (`record` requests/responses instead of exposing persistence entities), **synchronous HTTP service-to-service calls** via `RestClient`, and **cross-service error handling** (`404`, `400`, `502`, `503`).

## Runtime behaviour

Each directory (`customer-service/` and `order-service/`) is a standalone Spring Boot application with its own `pom.xml`, `mvnw`, and `application.properties`. They run as two separate JVM processes:

1. **`customer-service`** starts on port **8082**, connects to MySQL at `jdbc:mysql://localhost:3306/customer_db`, and lets Hibernate (`ddl-auto=update`) create/update the `customers` table. It exposes CRUD endpoints at `/api/customers`.
2. **`order-service`** starts on port **8081**, connects to MongoDB at `mongodb://localhost:27017/order_db`, and builds a `RestClient` bean whose base URL (`http://localhost:8082`) is injected from `customer.service.base-url`. It exposes endpoints at `/api/orders`.

When `order-service` receives `POST /api/orders`:

- Bean Validation checks `CreateOrderRequest` (including nested `OrderItemRequest` items).
- `OrderService` calls `CustomerClient.getCustomerById(customerId)` -> HTTP `GET http://localhost:8082/api/customers/{id}`.
- If the customer does not exist (`404`) or `customer-service` is unreachable/failing, `CustomerClient` throws a domain exception that `GlobalExceptionHandler` turns into `404`, `503`, or `502`.
- If the customer exists but `active` is `false`, `OrderService` throws `IllegalArgumentException` (`400 Bad Request`).
- Otherwise `OrderService` computes `totalAmount` on the server from `quantity * unitPrice`, sets status `PENDING` and `orderDate`, and saves the `Order` document (with embedded `OrderItem` subdocuments) into MongoDB.

When `order-service` receives `GET /api/orders/customer/{customerId}`, it fetches the customer profile over HTTP from `customer-service` **and** queries MongoDB (`findByCustomerId`), returning a combined `CustomerOrdersResponse`.

## Project layout

This branch has two independent Maven project directories at the repository root (there is no root parent `pom.xml`).

### `customer-service/` (Port 8082 · MySQL)

| Path | Role |
| --- | --- |
| `customer-service/pom.xml` | Boot 4.2.0, Web MVC, Data JPA, Validation, MySQL driver, Lombok |
| `customer-service/.../CustomerServiceApplication.java` | `@SpringBootApplication` entry point |
| `customer-service/.../model/Customer.java` | JPA `@Entity` (`customers`), `@PrePersist` for `createdAt`, `active = true` default |
| `customer-service/.../repository/CustomerRepository.java` | `JpaRepository<Customer, Long>` with derived `findByEmail` |
| `customer-service/.../dto/CustomerRequest.java` | Java `record` input DTO with Jakarta Bean Validation annotations |
| `customer-service/.../dto/CustomerResponse.java` | Java `record` output DTO |
| `customer-service/.../service/CustomerService.java` | CRUD logic, entity-to-DTO mapping, throws `CustomerNotFoundException` |
| `customer-service/.../controller/CustomerController.java` | REST endpoints at `/api/customers` (`201`, `200`, `204`) |
| `customer-service/.../exception/CustomerNotFoundException.java` | Unchecked domain exception for missing customer IDs |
| `customer-service/.../exception/GlobalExceptionHandler.java` | `@RestControllerAdvice` mapping `404` and validation `400` responses |
| `customer-service/src/main/resources/application.properties` | `server.port=8082`, MySQL datasource `customer_db`, Hibernate SQL flags |

### `order-service/` (Port 8081 · MongoDB)

| Path | Role |
| --- | --- |
| `order-service/pom.xml` | Boot 4.2.0, Web MVC, Data MongoDB, `spring-boot-starter-restclient`, Validation, Lombok |
| `order-service/.../OrderServiceApplication.java` | `@SpringBootApplication` entry point |
| `order-service/.../model/Order.java` | MongoDB `@Document(collection = "orders")`, `String id`, embedded `List<OrderItem>` |
| `order-service/.../model/OrderItem.java` | Embedded item POJO (`productId`, `productName`, `quantity`, `unitPrice`) |
| `order-service/.../model/OrderStatus.java` | Enum (`PENDING`, `CONFIRMED`, `PROCESSING`, `SHIPPED`, `DELIVERED`, `CANCELLED`) |
| `order-service/.../repository/OrderRepository.java` | `MongoRepository<Order, String>` with derived `findByCustomerId(Long)` |
| `order-service/.../config/CustomerClientConfig.java` | `@Configuration` defining `@Bean RestClient customerRestClient` |
| `order-service/.../client/CustomerClient.java` | HTTP client calling `customer-service` and translating `RestClient` errors |
| `order-service/.../dto/CreateOrderRequest.java` | `record` with nested `OrderItemRequest` and cascading `@Valid` |
| `order-service/.../dto/CustomerResponse.java` | Service-local `record` representing the Customer Service JSON contract |
| `order-service/.../dto/OrderResponse.java` | `record` output DTO for a single order |
| `order-service/.../dto/CustomerOrdersResponse.java` | Composite `record` (`customer`, `orders`, `totalOrders`) |
| `order-service/.../service/OrderService.java` | Cross-service validation, total calculation, MongoDB persistence |
| `order-service/.../controller/OrderController.java` | REST endpoints at `/api/orders` (`201`, `200`, `204`) |
| `order-service/.../exception/*` | `OrderNotFoundException`, `CustomerNotFoundException`, `CustomerServiceUnavailableException`, `CustomerServiceErrorException`, `GlobalExceptionHandler` |
| `order-service/src/main/resources/application.properties` | `server.port=8081`, `spring.mongodb.uri`, `customer.service.base-url` |

## Dependencies (new relative to Lab 08)

Both services use **Java 21** and **Spring Boot 4.2.0**.

| Artifact | Service(s) | Role |
| --- | --- | --- |
| `spring-boot-starter-validation` | Both | Hibernate Validator + Jakarta Bean Validation (`@Valid`, `@NotBlank`, `@Email`, `@Positive`, `@Size`, `@NotEmpty`) |
| `spring-boot-starter-data-mongodb` | `order-service` | Spring Data MongoDB, `MongoRepository`, `@Document` mapping, MongoDB driver |
| `spring-boot-starter-restclient` | `order-service` | Auto-configures `RestClient.Builder` and Jackson converters for synchronous HTTP client calls |
| `spring-boot-starter-data-jpa` + `mysql-connector-j` | `customer-service` | Relational persistence (same stack as Lab 08) |
| `spring-boot-starter-webmvc` + `lombok` | Both | REST controllers and boilerplate reduction |

Notice how `spring-boot-starter-restclient` is its own starter in Spring Boot 4 (separated from `webmvc` and dedicated to client-side HTTP).

## HTTP surface

### `customer-service` (`http://localhost:8082/api/customers`)

| Method | Path | Response Status | Behaviour |
| --- | --- | --- | --- |
| POST | `/api/customers` | `201 Created` | Validates `CustomerRequest`, persists `Customer` (`active=true`, `createdAt` via `@PrePersist`), returns `CustomerResponse` |
| GET | `/api/customers` | `200 OK` | Returns `List<CustomerResponse>` |
| GET | `/api/customers/{id}` | `200 OK` / `404` | Returns `CustomerResponse` or structured 404 error body |
| PUT | `/api/customers/{id}` | `200 OK` / `404` | Validates `CustomerRequest`, updates fields (`firstName`, `lastName`, `email`, `phone`), returns `CustomerResponse` |
| DELETE | `/api/customers/{id}` | `204 No Content` / `404` | Deletes customer if found, or returns 404 |

Example `POST /api/customers`:

```json
{
  "firstName": "Abebe",
  "lastName": "Kebede",
  "email": "abebe@example.com",
  "phone": "+251911000000"
}
```

### `order-service` (`http://localhost:8081/api/orders`)

| Method | Path | Response Status | Behaviour |
| --- | --- | --- | --- |
| POST | `/api/orders` | `201 Created` | Validates request, verifies customer exists & is active via `customer-service`, calculates total, saves `Order` in MongoDB |
| GET | `/api/orders` | `200 OK` | Returns `List<OrderResponse>` |
| GET | `/api/orders/{orderId}` | `200 OK` / `404` | Returns `OrderResponse` by MongoDB `String` id |
| GET | `/api/orders/customer/{customerId}` | `200 OK` / `404` / `503` | Calls `customer-service` for customer details + queries MongoDB for orders, returns `CustomerOrdersResponse` |
| DELETE | `/api/orders/{orderId}` | `204 No Content` / `404` | Checks `existsById`, deletes order or throws `OrderNotFoundException` |

Example `POST /api/orders`:

```json
{
  "customerId": 1,
  "shippingAddress": "Bole, Addis Ababa",
  "items": [
    {
      "productId": "PROD-101",
      "productName": "Mechanical Keyboard",
      "quantity": 2,
      "unitPrice": 75.50
    }
  ]
}
```

## Conceptual background: Microservices, Polyglot Persistence, and `RestClient`

### Database-per-service and polyglot persistence

In a monolith (Lab 08), all tables live in one database and entities can share foreign keys or joins. In microservices, each service **owns its own database** so schemas can evolve independently and services are not coupled at the storage layer.

This lab goes one step further with **polyglot persistence** — picking the storage model that fits each domain:

| Dimension | `customer-service` (MySQL + JPA) | `order-service` (MongoDB) |
| --- | --- | --- |
| Storage model | Relational table (`customers`) | Document collection (`orders`) |
| Spring Data interface | `JpaRepository<Customer, Long>` | `MongoRepository<Order, String>` |
| Mapping annotation | `@Entity`, `@Table`, `@Column` | `@Document(collection = "orders")` |
| ID generation | `Long` via MySQL `AUTO_INCREMENT` (`GenerationType.IDENTITY`) | `String` auto-generated by MongoDB (ObjectId hex string) |
| Nested items | Would require a separate table + `@OneToMany` join | `List<OrderItem>` embedded directly inside each `Order` document |
| Lifecycle timestamp | `@PrePersist` sets `createdAt` automatically before SQL `INSERT` | `order.setOrderDate(LocalDateTime.now())` in `OrderService` |

Because `order-service` cannot declare a SQL foreign key against `customer_db.customers`, `Order.customerId` is a **logical reference** (`Long`), validated at runtime over HTTP rather than by database constraints.

### DTOs (`record`) and Bean Validation (`@Valid`)

Labs 05, 07, and 08 accepted and returned `@Entity` classes directly in controllers. That couples the public JSON API to internal database columns and allows clients to supply server-owned fields (such as `id`, `active`, `createdAt`, `totalAmount`, or `status`).

Lab 09 separates internal persistence models from external HTTP contracts using **Java `record` DTOs**:

- **Inbound (`CustomerRequest`, `CreateOrderRequest`)**: Carry Jakarta Validation annotations (`@NotBlank`, `@Email`, `@Size`, `@NotNull`, `@Positive`, `@NotEmpty`). `@Valid` on controller `@RequestBody` parameters tells Spring MVC to run validation before the controller method executes.
- **Cascading validation**: `List<@Valid OrderItemRequest> items` uses a type-use `@Valid` annotation so each nested `OrderItemRequest` inside the list is validated as well.
- **Outbound (`CustomerResponse`, `OrderResponse`, `CustomerOrdersResponse`)**: Immutable read-only projections mapped in the service layer via `toResponse(...)`.

Notice that `order-service` defines its own `CustomerResponse` record matching the JSON fields it consumes from `customer-service`, instead of sharing a common DTO JAR. Each service can be built and deployed on its own.

### Synchronous HTTP calls with Spring `RestClient`

In Spring Boot 4 / Spring Framework 6+, **`RestClient`** is the modern fluent synchronous HTTP client (replacing the older `RestTemplate` API and avoiding the reactive `WebFlux` dependency required by `WebClient`).

How `order-service` wires it:

1. `CustomerClientConfig` (`@Configuration`) injects `${customer.service.base-url}` via `@Value` and defines a `@Bean RestClient` using the auto-configured `RestClient.Builder` (which already includes Boot’s Jackson message converters).
2. `CustomerClient` (`@Component`) receives that `RestClient` by constructor injection and invokes:

```text
restClient.get()
        .uri("/api/customers/{id}", customerId)
        .retrieve()
        .body(CustomerResponse.class);
```

This is standard IoC (`@Configuration` + `@Bean` from Lab 04, constructor injection from Labs 07–08) applied to an outbound HTTP collaborator.

### Cross-service error translation & `@RestControllerAdvice`

In Labs 07 and 08, errors either returned `null` with `200 OK` or threw uncaught exceptions resulting in `500 Internal Server Error`. Lab 09 introduces **`@RestControllerAdvice`** (`GlobalExceptionHandler`) in both services:

- Intercepts specific exceptions across all controllers and builds a uniform JSON error body (`timestamp`, `status`, `error`, `message`, plus `details` for `MethodArgumentNotValidException` field errors).
- Uses `@ResponseStatus(HttpStatus.CREATED)` (`201`) on `POST` and `@ResponseStatus(HttpStatus.NO_CONTENT)` (`204`) on `DELETE` for proper REST semantics.

Crucially, `order-service`’s `CustomerClient` catches `RestClient` exceptions and translates them before they leak out:

| Upstream failure from `customer-service` | Caught `RestClient` exception | Translated exception | HTTP response from `order-service` |
| --- | --- | --- | --- |
| Customer ID missing (`404`) | `RestClientResponseException` (404) | `CustomerNotFoundException` | `404 Not Found` |
| Customer Service internal failure (`5xx`) | `RestClientResponseException` (5xx) | `CustomerServiceUnavailableException` | `503 Service Unavailable` |
| Other `4xx` rejection | `RestClientResponseException` (other) | `CustomerServiceErrorException` | `502 Bad Gateway` |
| Process down / connection refused / timeout | `ResourceAccessException` | `CustomerServiceUnavailableException` | `503 Service Unavailable` |

### Architectural trade-offs (important for assessment)

- **Temporal coupling**: `POST /api/orders` and `GET /api/orders/customer/{customerId}` make synchronous HTTP calls to `customer-service`. If `customer-service` is stopped, `order-service` returns `503 Service Unavailable` for those endpoints (while `GET /api/orders` and `GET /api/orders/{orderId}` still work from MongoDB).
- **Hardcoded base URL**: `customer.service.base-url=http://localhost:8082` works locally, whereas production microservices typically add service discovery (e.g., Eureka) or Kubernetes DNS, timeouts/circuit breakers (Resilience4j), and/or asynchronous messaging (Kafka/RabbitMQ).
- **No cross-service referential integrity**: Deleting a customer in MySQL does not cascade-delete or notify `order-service`’s MongoDB `orders` collection; a subsequent `GET /api/orders/customer/{customerId}` would return `404` when `CustomerClient` tries to look up the deleted customer.
- **Minor schema/DTO mismatch to note**: `CustomerRequest` enforces `@Size(max = 14)` on `phone`, while `Customer`’s JPA column allows `length = 20`. Bean Validation rejects `phone` strings longer than 14 characters before JPA ever runs.

## How a cross-service request proceeds (`POST /api/orders`)

1. Client sends `POST http://localhost:8081/api/orders` with `customerId`, `items`, and `shippingAddress`.
2. `OrderController.createOrder` triggers `@Valid` on `CreateOrderRequest` (and every nested `OrderItemRequest`). Validation failures short-circuit to `GlobalExceptionHandler` (`400 Bad Request`).
3. `OrderService.createOrder` invokes `customerClient.getCustomerById(customerId)`.
4. `CustomerClient` sends `GET http://localhost:8082/api/customers/{id}` via `RestClient`.
5. `CustomerController` -> `CustomerService` -> `CustomerRepository` queries MySQL `customer_db.customers` and returns `CustomerResponse` (or `404` via `customer-service`’s `GlobalExceptionHandler`).
6. Back in `OrderService`, `customer.active()` is checked; items are mapped to `OrderItem`; `totalAmount` is summed server-side; `status` is set to `PENDING` and `orderDate` to `LocalDateTime.now()`.
7. `orderRepository.save(order)` inserts the JSON/BSON document into MongoDB `order_db.orders` and returns the generated `String id`.
8. `OrderController` serializes `OrderResponse` and responds with `201 Created`.

## How the applications are run

Prerequisites:

- **MySQL** running on `localhost:3306` with database `customer_db` created (`CREATE DATABASE IF NOT EXISTS customer_db;`) and credentials matching `customer-service/src/main/resources/application.properties`.
- **MongoDB** running on `localhost:27017` (`order_db` is created automatically on first insert).

Start both services in **two separate terminals**:

Terminal 1 (`customer-service` on port 8082):

```text
cd customer-service
mvn spring-boot:run
```

Terminal 2 (`order-service` on port 8081):

```text
cd order-service
mvn spring-boot:run
```

(Or use `./mvnw spring-boot:run` / `mvnw.cmd spring-boot:run` inside each service directory.)

Create a customer on `8082` first, note the returned `id`, and then create orders for that `customerId` on `8081`.

## Notes for assessment

- Two separate Spring Boot applications (`customer-service` on `8082`, `order-service` on `8081`) demonstrate microservice isolation and database-per-service.
- Polyglot persistence: MySQL + Spring Data JPA (`customer-service`) vs. MongoDB + Spring Data MongoDB (`order-service`).
- Java `record` DTOs + Jakarta Bean Validation (`@Valid`, nested `List<@Valid ...>`) replace direct entity exposure from Labs 05–08.
- Synchronous inter-service communication uses Spring’s `RestClient` configured via `@Configuration` + `@Bean`, with upstream `404`/`5xx`/connection errors translated cleanly via `@RestControllerAdvice`.
- `CustomerOrdersResponse` demonstrates application-level data composition across HTTP + MongoDB.
- `CustomerRepository.findByEmail` is declared as a derived query method in `customer-service` even though `CustomerService` does not call it directly yet.
