# HikariCP Practice — JDBC Connection Pooling

This branch is a small practice lab branched from **Lab 01** (raw JDBC). Lab 01 opened a MySQL connection with `DriverManager.getConnection(...)`. This project keeps that idea and adds **HikariCP**, the connection pool that Spring Boot uses by default for JDBC / JPA datasources.

No Spring Boot application is required to understand HikariCP. The code here is plain Java + Maven so the pool itself stays visible.

---

## 1. What HikariCP is

**HikariCP** is a high-performance JDBC **connection pool**.

A connection pool keeps a small set of already-opened database connections ready for the application. When code needs SQL access, it **borrows** a connection from the pool. When it is finished, it **returns** the connection to the pool (usually by calling `connection.close()`). The physical TCP connection to MySQL is typically kept alive and reused.

Without a pool (Lab 01 style):

```text
request SQL  -> open TCP + authenticate + handshake  -> run SQL  -> close TCP
next request -> open TCP + authenticate + handshake  again ...
```

With HikariCP:

```text
startup      -> open a few connections into the pool
request SQL  -> borrow pooled Connection  -> run SQL  -> return to pool
next request -> borrow again (often the same physical connection)
shutdown     -> close the pool and its connections
```

Opening a database connection is relatively expensive (network + authentication). Reusing connections is the main reason pools exist.

HikariCP implements `javax.sql.DataSource` / `jakarta`-era usage through `HikariDataSource`. Application code asks the `DataSource` for a `Connection` instead of calling `DriverManager` directly.

---

## 2. How this lab relates to Lab 01 / Lab 02

| Lab | Connection style |
| --- | --- |
| Lab 01 | `DriverManager.getConnection(url, user, password)` — no pool |
| Lab 02 | Hibernate / JPA uses a provider-managed connection underneath `EntityManager` (still ultimately JDBC) |
| **This branch** | Explicit `HikariDataSource` in front of the same MySQL JDBC driver |
| Labs 07–10 (Spring Boot) | HikariCP is usually present **automatically** as Boot’s default pool |

So this practice sits conceptually **between Lab 01 and Spring Boot**: same JDBC target, but with a real pool API you can see in code.

---

## 3. Simple usages shown in the code

### 3.1 Configure the pool (`HikariPoolFactory`)

```java
HikariConfig config = new HikariConfig();
config.setJdbcUrl("jdbc:mysql://localhost:3306/studentsdb");
config.setUsername("root");
config.setPassword("...");
config.setMaximumPoolSize(5);
config.setMinimumIdle(1);
HikariDataSource dataSource = new HikariDataSource(config);
```

Important settings:

| Setting | Meaning |
| --- | --- |
| `jdbcUrl` / `username` / `password` | How to reach MySQL |
| `maximumPoolSize` | Upper limit of connections the pool may hold |
| `minimumIdle` | Connections kept warm when traffic is low |
| `connectionTimeout` | How long a borrower waits for a free connection |
| `idleTimeout` | When idle connections may be retired |

Spring Boot apps often also expose `spring.datasource.hikari.max-lifetime` for absolute connection lifetime.

### 3.2 Borrow and return a connection

```java
try (HikariDataSource dataSource = HikariPoolFactory.createDataSource()) {
    try (Connection connection = dataSource.getConnection()) {
        // run SQL with PreparedStatement / Statement
    } // close() returns the connection to the pool
} // dataSource.close() shuts the pool down
```

**Critical detail:** on a pooled connection, `connection.close()` does **not** mean “destroy the MySQL session immediately”. It means “I am done; put this connection back in the pool.”

### 3.3 Run a simple query

The demo runs:

```sql
SELECT DATABASE() AS db_name, NOW() AS server_time;
SELECT 1;
```

Those queries only need a live MySQL session. No special application table is required beyond an existing schema such as `studentsdb` (same idea as Lab 01).

### 3.4 Inspect pool metrics

```java
dataSource.getHikariPoolMXBean().getActiveConnections();
dataSource.getHikariPoolMXBean().getIdleConnections();
dataSource.getHikariPoolMXBean().getTotalConnections();
```

Useful while learning: after a borrow/return cycle, idle count usually goes back up.

---

## 4. HikariCP in Spring (without Boot)

Classic Spring (XML or `@Configuration`) does **not** invent a pool by itself. You declare a `DataSource` bean.

Example pattern (not required to run this practice project):

```java
@Bean(destroyMethod = "close")
public DataSource dataSource() {
    HikariConfig config = new HikariConfig();
    config.setJdbcUrl("jdbc:mysql://localhost:3306/studentsdb");
    config.setUsername("root");
    config.setPassword("...");
    config.setMaximumPoolSize(10);
    return new HikariDataSource(config);
}
```

Then a `JdbcTemplate` or JPA `EntityManagerFactory` can inject that `DataSource`.

**Is HikariCP “in Spring Core”?** No. Spring Framework provides the `DataSource` abstraction and integration points. HikariCP is a separate library you put on the classpath and wire as a bean (unless Boot does it for you).

---

## 5. HikariCP in Spring Boot — is it there?

**Yes — by default.**

When a Spring Boot app uses:

- `spring-boot-starter-jdbc`, or
- `spring-boot-starter-data-jpa` (pulls JDBC support transitively),

Boot’s auto-configuration creates a `DataSource` bean. If HikariCP is on the classpath (it is the **default** pool dependency managed by Spring Boot), that bean is a **`HikariDataSource`**.

You normally do **not** write `new HikariDataSource()` yourself. You configure properties:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/customer_db
spring.datasource.username=root
spring.datasource.password=${DB_PASSWORD}
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

# Hikari-specific settings (Boot maps these onto HikariConfig)
spring.datasource.hikari.pool-name=customer-pool
spring.datasource.hikari.maximum-pool-size=10
spring.datasource.hikari.minimum-idle=2
spring.datasource.hikari.connection-timeout=10000
```

So in Labs **07–10** style apps:

| What you write | What Boot does |
| --- | --- |
| `spring.datasource.*` | Builds a pooled `DataSource` |
| No pool class in your code | Defaults to **HikariCP** |
| JPA / `JdbcTemplate` | Borrow connections from that pool automatically |

You can confirm the pool type at runtime (in a Boot app) by logging:

```java
dataSource.getClass().getName();
// often: com.zaxxer.hikari.HikariDataSource
```

### Other pools Boot can use

Boot can also use Tomcat JDBC or DBCP2 if you exclude Hikari and add another pool. For modern Boot apps, HikariCP is the recommended default.

### Relation to Lab 10 Config / microservices

In Lab 10, each service with MySQL (`customer-service`, `product-service`, `ai-service`) still ends up with a Hikari pool per JVM process via Boot auto-configuration. Eureka and the Gateway do not replace the pool; they only change how services find each other. The pool still sits between the service and MySQL.

---

## 6. Project layout

| Path | Role |
| --- | --- |
| `pom.xml` | MySQL driver + **HikariCP 5.1.0** |
| `HikariPoolFactory.java` | Builds and tunes `HikariDataSource` |
| `App.java` | Side-by-side DriverManager demo and HikariCP demo |
| `README.md` | This guide |

---

## 7. Dependencies

| Artifact | Why |
| --- | --- |
| `com.mysql:mysql-connector-j` | JDBC driver (Lab 01) |
| `com.zaxxer:HikariCP` | Connection pool / `HikariDataSource` |
| JUnit 5 | Placeholder test only |

There is **no** Spring dependency in this practice module on purpose. The pool is learned as a plain library first.

---

## 8. How to run

1. MySQL must be running.
2. Schema `studentsdb` should exist (same expectation as Lab 01), or change `DB_URL`.
3. Set credentials (recommended):

```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/studentsdb"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_password_here"
```

4. Run:

```powershell
mvn -q compile exec:java
```

Or run `org.example.firstlab.obssa.App` from the IDE.

Expected console outline:

```text
=== 1) Lab-01 style: DriverManager (no pool) ===
DriverManager connected: true
...

=== 2) HikariCP DataSource (pooled) ===
Pool name: ead-hikari-practice-pool
Borrowed connection #1
Current schema: studentsdb
...
Borrowed connection #2 (often reused from the pool)
Active connections: ...
Idle connections: ...
```

---

## 9. What to remember for exams / labs

1. HikariCP is a **pool**, not a database and not an ORM.
2. Lab 01 `DriverManager` = no reuse. HikariCP = reuse.
3. Spring Framework can use Hikari if you declare a `DataSource` bean.
4. Spring Boot usually **already includes and auto-configures** HikariCP for JDBC/JPA apps.
5. Closing a pooled `Connection` returns it to the pool; closing the `HikariDataSource` shuts the pool down.
6. Tune `maximumPoolSize` carefully: too large can overwhelm MySQL; too small causes wait timeouts under load.

---

## 10. Optional next steps (not required here)

- Inject `DataSource` into Spring `JdbcTemplate`
- Compare pool behavior under a tiny thread loop that borrows many connections
- In a Boot app, print `dataSource.getClass()` and adjust `spring.datasource.hikari.*`
