# Lab 07 — Spring Boot REST + Service + Spring Data JPA (H2)

The HTTP API from Lab 05 is kept in spirit (`/actors` on port 3000) and is split into **controller → service → repository**. The in-memory `ArrayList` is replaced by an **H2** relational database accessed through **Spring Data JPA**. Lab 02’s JPA ideas (`@Entity`, `EntityManager`, `persistence.xml`) return in Boot form: annotations plus `application.properties`, with no `persistence.xml` and no manual `EntityManager` calls.

## What this lab is for (quick orientation)

A three-layer Spring Boot application is assembled. `Actor` is a JPA entity mapped to table `actors`. `ActorRepository` extends `JpaRepository`. `ActorService` contains filtering and CRUD. `ActorController` only talks HTTP. The H2 console is enabled for inspection.

## Runtime behaviour

`SpringwebApplication` is started. Auto-configuration detects `spring-boot-starter-data-jpa` and `h2` on the classpath. A DataSource for `jdbc:h2:mem:actorsdb` is created. Hibernate (the JPA provider, as in Lab 02) is started with `ddl-auto=update`, and table `actors` is created from the `Actor` entity.

No seed data is inserted by Java. The comment on `Actor` documents SQL that is meant to be run in the H2 console after startup. Until that SQL (or POST requests) is executed, GET `/actors` returns an empty JSON array.

An HTTP request is received by `ActorController`. The controller delegates to `ActorService`. The service calls `ActorRepository` methods (`findAll`, `findById`, `save`, `delete`). Spring Data supplies the implementation at runtime. JSON is returned as in Lab 05.

## Project layout

| Path | Role |
| --- | --- |
| `SpringwebApplication.java` | `@SpringBootApplication` entry |
| `controller/ActorController.java` | REST mappings; injects `ActorService` |
| `service/ActorService.java` | Business operations; constructor-injected repository |
| `repository/ActorRepository.java` | `JpaRepository<Actor, Integer>` |
| `model/Actor.java` | `@Entity` mapped to `actors` |
| `application.properties` | Port, H2 datasource, JPA, H2 console |

## Dependencies (new relative to Labs 05–06)

Lab 05 already introduced web MVC and Lombok. Lab 02 already introduced JPA conceptually. This branch **combines** them through Boot starters.

| Artifact | Role |
| --- | --- |
| `spring-boot-starter-webmvc` | REST, embedded server, Jackson (same role as Lab 05) |
| `spring-boot-starter-data-jpa` | Spring Data repositories, Hibernate, JPA, transaction manager, DataSource auto-config |
| `com.h2database:h2` | Embedded in-memory SQL database (replaces MySQL from Labs 01–02) |
| `spring-boot-h2console` | H2 web console support in this Boot generation |
| `spring-boot-devtools` | Development restarts |
| `lombok` | Boilerplate on `Actor` |
| `spring-boot-starter-data-jpa-test` / `webmvc-test` | Test slices |

There is no `mysql-connector-j`. There is no `persistence.xml`. JDBC still exists underneath HikariCP + Hibernate.

Java version is **21**. Parent is Spring Boot **4.1.2**.

## HTTP surface

Base URL: `http://localhost:3000/actors`  
H2 console: `http://localhost:3000/h2-console`  
JDBC URL to enter in the console: `jdbc:h2:mem:actorsdb` (user `sa`, empty password).

| Method | Path | Service method |
| --- | --- | --- |
| GET | `/actors?name=&movie=` | `getAllActors` — `findAll` then in-memory filters |
| GET | `/actors/{id}` | `getActorById` — `findById` or `RuntimeException` |
| POST | `/actors` | `createActor` — `save` |
| PUT | `/actors/{id}` | `updateActor` — load, mutate, `save` |
| DELETE | `/actors/{id}` | `deleteActor` — load, `delete`, message string |

Unlike Lab 05, a missing id on GET/PUT/DELETE throws, which typically becomes an HTTP 500 unless a `@ControllerAdvice` is added (none is present).

Seed SQL (from the comment on `Actor`):

```sql
INSERT INTO actors (id, name, movie_name) VALUES
(1, 'Tom Hanks', 'Forrest Gump'),
(2, 'Samuel Jackson', 'Pulp Fiction'),
(3, 'Jim Carrey', 'The Trueman show'),
(4, 'Al Pacino', 'Scarface'),
(5, 'Aaron Paul', 'Malcom in the middle');
```

Column `movie_name` is the default snake-case mapping of field `movieName`.

## Conceptual background: Boot replacing Lab 02 XML and Lab 05 storage

### Layering

| Layer | Type | Stereotype | Allowed dependencies |
| --- | --- | --- | --- |
| Controller | `ActorController` | `@RestController` | Service, HTTP types |
| Service | `ActorService` | `@Service` | Repository, model |
| Persistence | `ActorRepository` | implied `@Repository` via Spring Data | Entity |
| Model | `Actor` | `@Entity` (not `@Component`) | none |

Lab 05 folded persistence into the controller. This split is the standard EAD / Spring web structure.

Injection styles in the same project:

- Controller: **field** `@Autowired` on `ActorService`
- Service: **constructor** injection (`ActorService(ActorRepository ...)`) without `@Autowired` (single constructor)

Constructor injection is the preferred form: the dependency is `final`, testable, and required at creation. Field `@Autowired` is shorter and hides the dependency from the constructor. Both are processed by the same IoC container as Labs 03–04.

XML analogue of the controller field:

```xml
<bean class="...ActorController">
  <property name="actorService" ref="actorService"/>
</bean>
```

XML analogue of the service constructor:

```xml
<bean class="...ActorService">
  <constructor-arg ref="actorRepository"/>
</bean>
```

### Spring Data JPA versus Lab 02’s `EntityManager`

Lab 02:

```text
EntityManager em = emf.createEntityManager();
em.getTransaction().begin();
em.persist(student);
em.getTransaction().commit();
```

Lab 07:

```text
public interface ActorRepository extends JpaRepository<Actor, Integer> {}
```

No implementation class is written. At startup, Spring Data creates a proxy that implements `JpaRepository`. `save`, `findById`, `findAll`, `delete` are already defined on that interface. A custom `findByName` would be derived from the method name without SQL.

Transactions: repository methods are `@Transactional` by default. A service-level `@Transactional` is not declared; each repository call is its own transaction. Filtering after `findAll` therefore loads the whole table, then filters in the JVM (acceptable for a tiny lab dataset).

`JpaRepository<Actor, Integer>`: first parameter is the entity type, second is the **id type** (`int` boxed to `Integer`).

### Entity mapping versus Lab 02 and versus Lab 05

| Topic | Lab 02 `Student` | Lab 05 `Actor` | Lab 07 `Actor` |
| --- | --- | --- | --- |
| Persistence | `@Entity` | none (POJO in a `List`) | `@Entity` + `@Table(name = "actors")` |
| Id | `@GeneratedValue(IDENTITY)` | int field, assigned by client | `@Id` only — **no** `@GeneratedValue`; POST must send `id` |
| Spring stereotype | none | `@Component` (misleading) | none — correct for an entity |
| Config | `persistence.xml` | n/a | `application.properties` |

`@Table(name = "actors")` overrides the default table name (`Actor`). Without it, Hibernate would look for `Actor` or `ACTOR` depending on naming strategy.

### `application.properties` as the replacement for `persistence.xml`

| Boot property | Lab 02 XML analogue |
| --- | --- |
| `spring.datasource.url=jdbc:h2:mem:actorsdb` | `jakarta.persistence.jdbc.url` |
| `spring.datasource.driver-class-name=org.h2.Driver` | `jakarta.persistence.jdbc.driver` |
| `spring.datasource.username` / `password` | jdbc user/password |
| `spring.jpa.hibernate.ddl-auto=update` | `hibernate.hbm2ddl.auto` |
| `spring.jpa.show-sql=true` | `hibernate.show_sql` |
| (omitted, auto) Hibernate as provider | `jakarta.persistence.provider` |
| (omitted, auto) dialect from H2 driver | `hibernate.dialect` |

`spring.h2.console.enabled=true` and `spring.h2.console.path=/h2-console` have no Lab 02 equivalent; they expose a browser SQL UI.

`jdbc:h2:mem:actorsdb` is **in-memory**. Process exit drops the data. A file-based URL (`jdbc:h2:file:...`) would persist on disk. MySQL from Labs 01–02 would be restored by changing the URL and adding `mysql-connector-j`; the Java code would stay the same — that is the point of the `DataSource` abstraction from Lab 01’s conceptual notes.

### Auto-configuration beans (invisible XML)

Because of the starters, the container receives beans that used to be dozens of XML lines:

- `DataSource` (HikariCP)
- `EntityManagerFactory` (replaces `Persistence.createEntityManagerFactory("studentPU")`)
- `PlatformTransactionManager` (`JpaTransactionManager`)
- `ActorRepository` proxy
- `DispatcherServlet`, message converters
- H2 console servlet

`@SpringBootApplication` still means `@Configuration` + `@EnableAutoConfiguration` + `@ComponentScan` (see Lab 05). `@EnableJpaRepositories` and `@EntityScan` are implied by the Data JPA starter when entities and repositories sit under the application package `com.ob22a.springweb`.

### Stereotype recap used in this branch

| Annotation | Layer | Similar to |
| --- | --- | --- |
| `@SpringBootApplication` | bootstrap | XML context + component-scan + Boot auto-config |
| `@RestController` | web | `@Controller` + `@ResponseBody` |
| `@Service` | business | `@Component` (documentation + layer) |
| (`JpaRepository` interface) | persistence | `@Repository` on a DAO; exception translation included |
| `@Entity` | mapping | JPA, **not** a Spring stereotype |
| `@Autowired` | injection | XML `ref` / `<property>` |
| `@RequestMapping` family | HTTP | servlet mappings |

`@Repository` is not written on `ActorRepository`. Spring Data marks the proxy as a repository bean anyway.

## How a write request proceeds (passive)

1. JSON is deserialized to `Actor`.
2. `ActorController.createActor` is invoked.
3. `ActorService.createActor` calls `actorRepository.save`.
4. The repository proxy opens a transaction, asks the `EntityManager` to persist or merge, and flushes an `INSERT` or `UPDATE` to H2.
5. The saved entity is serialized back to JSON.

## How the application is run

```text
mvn spring-boot:run
```

The H2 console is opened, the JDBC URL `jdbc:h2:mem:actorsdb` is used, and the `INSERT` script is executed if seed rows are required. REST clients then hit port 3000.

A second connection from an external SQL tool to `mem:actorsdb` sees a **different** empty database unless `DB_CLOSE_DELAY=-1` and the same JVM are used; the built-in console shares the application’s DataSource.

## Notes for assessment

- Layering is the architectural improvement over Lab 05.
- Spring Data removes handwritten `EntityManager` code from Lab 02 while keeping `@Entity`.
- Filtering is still not a derived query (`findByNameContainingIgnoreCase`); it is stream filtering after `findAll`.
- Missing ids surface as uncaught `RuntimeException`.
- In-memory H2 is not MySQL; schema and data vanish when the process stops.
- `@Component` is correctly omitted from the entity, unlike Lab 05.
