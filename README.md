# Lab 10 — Microservices, Config, Eureka, API Gateway, and Ollama

Lab 10 extends the Lab 09 services (`customer-service` and `order-service`) with Spring Cloud Config, Netflix Eureka, a Spring Cloud Gateway, a new `product-service`, and an `ai-service`. Clients call one public port. Services find each other by name. Shared settings live in `ead-lab10-config/`. The AI service answers questions from rows in `ai_qa_db`, then asks a local Ollama model to phrase those rows in a sentence.

## What this lab adds

| Concern | Lab 09 | Lab 10 |
| --- | --- | --- |
| Services | Customer, Order | Customer, Order, Product, AI |
| Where settings live | `application.properties` in each service | YAML in `ead-lab10-config/`, served by Config Server |
| How Order finds Customer | `http://localhost:8082` | `http://customer-service` through Eureka and a load-balanced `RestClient` |
| Public entry | Ports 8081 and 8082 | API Gateway on port 8080 |
| AI | None | `ai-service` plus Ollama |

Lab 09 HTTP contracts stay in place: `/api/customers` and `/api/orders` still behave as before.

## Runtime

Java 21, Spring Boot 4.2.0, Spring Cloud 2026.0.0, Spring AI 2.1.0 (`spring-ai-starter-model-ollama`). Each directory is its own Maven project, same layout as Lab 09. There is no parent POM.

| Application | Port | Role |
| --- | --- | --- |
| `api-gateway` | 8080 | WebFlux gateway. Routes `/api/**` with `lb://` |
| `order-service` | 8081 | MongoDB `order_db`. Calls customer-service by service name |
| `customer-service` | 8082 | MySQL `customer_db` |
| `product-service` | 8083 | MySQL `product_db` |
| `ai-service` | 8084 | MySQL `ai_qa_db` and Ollama at `http://127.0.0.1:11434` |
| `eureka-server` | 8761 | Service registry |
| `config-server` | 8888 | Serves `ead-lab10-config/*.yml` from disk |

```text
jdbc_connection/          (branch lab-10)
├── customer-service/
├── order-service/
├── product-service/
├── ai-service/
├── config-server/
├── eureka-server/
├── api-gateway/
├── ead-lab10-config/     # YAML read by Config Server
├── scripts/init-mysql-databases.sql
├── .env.example
└── README.md
```

## How configuration is loaded

`ead-lab10-config/` is a directory in this repository. It is not a second project and it is not a nested Git repository. Config Server uses the native filesystem backend and reads that directory:

- `application.yml` — Eureka URL and actuator exposure shared by every client
- `{spring.application.name}.yml` — port, datasource, and gateway routes for that application

Each client has:

```properties
spring.config.import=configserver:${CONFIG_SERVER_URI:http://localhost:8888}
```

The import is mandatory. If Config Server is down, the client stops at startup instead of running on a stale copy of the YAML. Local `application.properties` still set `spring.application.name` and the same defaults, so a service file shows the values it expects.

Database passwords are environment variables (`DB_USERNAME`, `DB_PASSWORD`), listed in `.env.example`. They are not written into the YAML.

Check what Config Server is serving:

```text
GET http://localhost:8888/customer-service/default
GET http://localhost:8888/order-service/default
GET http://localhost:8888/api-gateway/default
```

The `default` label in those URLs is the Spring profile. Config Server reads the files on disk, so a YAML edit is visible on the next request to port 8888. Clients still load that config at startup, so restart a service after changing its YAML.

## Eureka

Eureka Server listens on `http://localhost:8761` and does not register with itself.

Every business service and the gateway use `spring-cloud-starter-netflix-eureka-client` and `@EnableDiscoveryClient`. The registry name is `spring.application.name`. The dashboard lists `CUSTOMER-SERVICE`, `ORDER-SERVICE`, `PRODUCT-SERVICE`, `AI-SERVICE`, and `API-GATEWAY`.

`order-service` no longer calls `localhost:8082`. `ead-lab10-config/order-service.yml` sets:

```properties
customer.service.base-url=http://customer-service
```

`CustomerClientConfig` builds the `RestClient` from a `@LoadBalanced` `RestClient.Builder`. LoadBalancer asks Eureka for a live `customer-service` instance and replaces the host. The host name does not resolve on its own if the builder is not load-balanced.

## API Gateway

`api-gateway` depends on `spring-cloud-starter-gateway-server-webflux` and does not use Spring MVC. Routes are in `ead-lab10-config/api-gateway.yml`:

| External path | Target |
| --- | --- |
| `/api/customers/**` | `lb://customer-service` |
| `/api/orders/**` | `lb://order-service` |
| `/api/products/**` | `lb://product-service` |
| `/api/ai/**` | `lb://ai-service` |

The path is forwarded unchanged. `GET http://localhost:8080/api/customers` is the same call `customer-service` exposes on port 8082.

## Product service

`product-service` is a catalog CRUD API on MySQL `product_db`.

| Method | Path | Status |
| --- | --- | --- |
| POST | `/api/products` | 201 |
| GET | `/api/products` | 200. Optional `?name=` search |
| GET | `/api/products/{id}` | 200 or 404 |
| PUT | `/api/products/{id}` | 200 or 404 |
| DELETE | `/api/products/{id}` | 204 or 404 |

Example body:

```json
{
  "name": "Samsung 29",
  "description": "29-inch Samsung display",
  "price": 399.99,
  "stockQuantity": 50,
  "category": "Electronics"
}
```

Customer and order endpoints are unchanged from Lab 09. Through the gateway they are `http://localhost:8080/api/customers` and `http://localhost:8080/api/orders`. Direct ports 8082 and 8081 still work for debugging.

## AI service

`ai-service` does not ask the model to invent orders. `QuestionInterpreter` matches the question to an intent, a repository query reads `ai_qa_db`, and `AiAnswerService` sends the question plus that JSON to Ollama (`llama3.2:1b` by default). The model only writes the sentence.

`POST /api/ai/ask`

```json
{ "question": "How many orders does customer 101 have?" }
```

The response includes the original question, the sentence, the intent name, and the fact map.

| Question | Fact the query returns |
| --- | --- |
| How many orders does customer 101 have? | `orderCount` 3 |
| What did customer 102 purchase? | Samsung 29, Dell Laptop |
| Who ordered Samsung 29? | Customers 101 and 102 |
| How many units of Samsung 29 were ordered? | 4 |
| Which products did customer 101 purchase? | Samsung 29, iPhone 16, Samsung 29 |
| Which customer placed the most orders? | Customer 101 |
| A customer id that is not in the dataset | 404 |

Seed data is `ai-service/src/main/resources/data.sql`. It is a separate database from `customer_db`, `order_db`, and `product_db`. Customer 101 has three orders. Customer 102 has two. Samsung 29 appears as 2 + 1 + 1 units.

Supported product names in the interpreter are `Samsung 29`, `iPhone 16`, and `Dell Laptop`. A question outside those patterns returns 200 with example questions, and Ollama is not called. A recognized question that is missing a customer id or product name returns 400. A customer or product that is not in `ai_qa_db` returns 404. If Ollama is down, a supported question returns 503.

## Dependencies added on top of Lab 09

| Artifact | Used by |
| --- | --- |
| `spring-cloud-config-server` | config-server |
| `spring-cloud-starter-config` | gateway and the four business services |
| `spring-cloud-starter-netflix-eureka-server` | eureka-server |
| `spring-cloud-starter-netflix-eureka-client` | gateway and the four business services |
| `spring-cloud-starter-loadbalancer` | api-gateway, order-service |
| `spring-cloud-starter-gateway-server-webflux` | api-gateway |
| `spring-ai-starter-model-ollama` | ai-service |

Spring Cloud **2026.0.0** is the release train that matches Spring Boot **4.2.x**.

## Run the stack

Prerequisites: JDK 21, MySQL 8, MongoDB, and [Ollama](https://ollama.com).

```sql
SOURCE scripts/init-mysql-databases.sql;
```

That creates `customer_db`, `product_db`, and `ai_qa_db`. MongoDB creates `order_db` on first write.

```powershell
ollama pull llama3.2:1b
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
```

Start processes in this order, each in its own terminal, from that service directory:

```text
config-server
eureka-server
customer-service
order-service
product-service
ai-service
api-gateway
```

```text
.\mvnw.cmd spring-boot:run
```

`http://localhost:8761` should list the five applications above before you call the gateway. `http://localhost:8888/customer-service/default` should show the customer YAML, including port 8082 and `customer_db`.

If something else is already listening on port 8080, start the gateway with another port:

```powershell
$env:API_GATEWAY_PORT="8070"
.\mvnw.cmd spring-boot:run
```

## Failure modes worth checking

| What you see | What it usually means |
| --- | --- |
| Client exits during startup and mentions config | Config Server is not on 8888, or `ead-lab10-config` is missing beside the services |
| Application missing on the Eureka page | That process started before Eureka, or `spring.application.name` does not match the route |
| Gateway returns 503 | The route matched and no instance is registered |
| Gateway returns 404 | No route for that path. Check `ead-lab10-config/api-gateway.yml` |
| Order calls fail with “customer-service” | Load balancer dependency or `@LoadBalanced` builder is missing |
| MySQL access denied | `DB_PASSWORD` is unset or wrong |
| AI returns 503 | Ollama is not running, or `llama3.2:1b` is not pulled |

`mvnw test` uses H2 for the JPA services and does not call Config Server, Eureka, or Ollama. `order-service` tests still need a local MongoDB.
