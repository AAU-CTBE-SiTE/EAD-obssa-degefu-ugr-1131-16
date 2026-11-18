# Lab 01 — JDBC Connectivity

A Maven Java application is used to open a raw JDBC connection to a local MySQL database. No object-relational mapping, no Spring container, and no web layer are present. The exercise is limited to proving that a Java process can talk to a relational database through the JDBC API.

## What this lab is for (quick orientation)

Enterprise Java persistence is built on JDBC even when later labs hide it behind JPA, Hibernate, or Spring Data. This branch shows that lowest layer: a driver, a connection URL, credentials, and `DriverManager`.

## Runtime behaviour

When `App.main` is started, a JDBC URL of the form `jdbc:mysql://localhost:3306/studentsdb` is assembled together with a username and password. `DriverManager.getConnection` is invoked. The MySQL Connector/J driver on the classpath is selected from that URL prefix. A TCP connection to MySQL on port 3306 is attempted against schema `studentsdb`.

If the driver handshake succeeds, a non-null `java.sql.Connection` is obtained and the message `Successfully connected` is printed. If the server is down, the schema is missing, the credentials are rejected, or the driver cannot be loaded, an exception is caught and the stack trace is printed. The connection is not used for SQL, and it is not closed in a `finally` / try-with-resources block.

No `Statement`, `PreparedStatement`, or `ResultSet` is created. Connectivity is the entire demonstration.

## Project layout

| Path | Role |
| --- | --- |
| `pom.xml` | Maven coordinates, Java compilation settings, JDBC driver and JUnit |
| `src/main/java/org/example/firstlab/obssa/App.java` | Entry point that requests a `Connection` |
| `src/test/java/org/example/firstlab/obssa/AppTest.java` | Placeholder JUnit 5 test (`assertTrue(true)`) |

## Dependencies (introduced here)

| Artifact | Why it is on the classpath |
| --- | --- |
| `com.mysql:mysql-connector-j:8.4.0` | JDBC driver implementation for MySQL 8. `DriverManager` locates `com.mysql.cj.jdbc.Driver` from the `jdbc:mysql:` URL. |
| `org.junit.jupiter:junit-jupiter-engine` and `junit-jupiter-params` (test) | JUnit 5 test runtime. Not used for database assertions in this lab. |

Maven Compiler Plugin is configured for **source/target 16**, while the POM properties still list 1.8. The plugin configuration is the one that is applied at compile time.

Packaging is a plain `jar`. There is no application server and no embedded servlet container.

## Conceptual background: JDBC without a framework

### The JDBC contract

JDBC is a JDK API (`java.sql`) plus a vendor driver JAR. Application code depends on interfaces (`Connection`, `Statement`, `PreparedStatement`, `ResultSet`). The vendor JAR supplies the classes that implement those interfaces. That split is why the same `DriverManager` call works for MySQL, PostgreSQL, or H2 after only the URL and driver change.

A JDBC URL is not an HTTP URL. It is a driver-specific locator:

- protocol: `jdbc`
- subprotocol: `mysql`
- host and port: `localhost:3306`
- database/schema: `studentsdb`

Optional query parameters (`useSSL`, `serverTimezone`, and similar) are omitted here.

### `DriverManager` versus a `DataSource`

`DriverManager.getConnection` opens a new physical connection on every call. Connection pools (`HikariCP`, Tomcat JDBC, and the pools Spring Boot auto-configures in later labs) implement `javax.sql.DataSource` and reuse connections. This lab uses the unpooled `DriverManager` path, which is enough for a connectivity check and is not suitable under concurrent load.

### Driver loading in modern Connector/J

Older tutorials call `Class.forName("com.mysql.cj.jdbc.Driver")`. JDBC 4 drivers register themselves through `META-INF/services/java.sql.Driver` inside the JAR, so that call is no longer required when the driver is on the classpath. Connector/J 8.4 is a JDBC 4 driver; service loading is relied upon.

### What is *not* shown (and appears in later branches)

- SQL execution and result mapping — Lab 02 (JPA) and Lab 07 (Spring Data)
- Externalized credentials — later `application.properties` / `persistence.xml` (still not a secrets manager)
- Inversion of Control — Lab 03 onward
- HTTP APIs — Lab 05 onward

## How the code proceeds, step by step

1. The JVM starts `org.example.firstlab.obssa.App`.
2. Three local strings are bound: URL, user, password.
3. `DriverManager.getConnection` is called inside `try`.
4. Connector/J accepts the URL, opens a socket, authenticates, and selects `studentsdb`.
5. A truthy `Connection` causes a success line to be written to stdout.
6. Any `SQLException` or other `Exception` is printed.

## How the application is run

MySQL must be listening on `localhost:3306`, and a schema named `studentsdb` must exist. The account used in `App.java` must be allowed to connect.

```text
mvn compile exec:java -Dexec.mainClass=org.example.firstlab.obssa.App
```

Alternatively the class is run from the IDE after Maven has downloaded `mysql-connector-j`.

## Notes for assessment

- The lab demonstrates **driver-based connectivity**, not CRUD.
- Credentials are hard-coded in source. That pattern is acceptable only as a classroom shortcut; it must not be treated as a production practice.
- The `Connection` should be closed after use (`try-with-resources`). Resource cleanup is left incomplete in this snapshot.
- The unit test does not verify the database. A green test suite does not imply a successful MySQL connection.
