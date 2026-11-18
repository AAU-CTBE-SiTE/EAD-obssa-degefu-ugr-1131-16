# Lab 05 — Spring Boot REST CRUD (in-memory)

Spring Boot is introduced. An embedded servlet container serves HTTP endpoints for an `Actor` resource. Data is held in a `List` inside the controller. There is no database, no JPA, and no XML. Component scanning and auto-configuration replace both `beansConfig.xml` (Lab 03) and the explicit `AnnotationConfigApplicationContext` (Lab 04).

## What this lab is for (quick orientation)

A JSON HTTP API is exposed at `/actors` on port **3000**. GET (collection and by id, with optional query filters), POST, PUT, and DELETE are implemented. Persistence is a process-local `ArrayList`; a restart clears user-added rows that were not in the initializer.

## Runtime behaviour

`ActorManagementApplication.main` calls `SpringApplication.run`. A Spring Boot application context is created. `@SpringBootApplication` triggers component scanning of `com.example.actor_management` and auto-configuration of Spring MVC plus an embedded Tomcat (or equivalent) because `spring-boot-starter-webmvc` is on the classpath.

`ActorController` is detected as a `@RestController` and registered as a singleton bean. Handler mappings are built from `@RequestMapping("/actors")` plus `@GetMapping`, `@PostMapping`, `@PutMapping`, and `@DeleteMapping`. Jackson is auto-configured to serialize `Actor` to JSON and to deserialize `@RequestBody` JSON to `Actor`.

The list of five seed actors is created when the controller singleton is constructed. Each HTTP request is dispatched to a controller method that mutates or reads that list. The HTTP response body is the returned object or string.

## Project layout

| Path | Role |
| --- | --- |
| `ActorManagementApplication.java` | Boot entry point |
| `controller/ActorController.java` | HTTP API and in-memory store |
| `model/Actor.java` | DTO / model (`id`, `name`, `movieName`) |
| `src/main/resources/application.properties` | Application name and `server.port=3000` |
| `pom.xml` | Boot parent 4.1.2, web starter, Lombok, devtools |

There is no service class and no repository. That layering is added in Lab 07.

## Dependencies (new relative to Labs 03–04)

| Artifact | Role |
| --- | --- |
| `spring-boot-starter-parent:4.1.2` | Parent POM: dependency versions, plugin management, Java defaults |
| `spring-boot-starter-webmvc` | Spring MVC, embedded servlet container, Jackson, validation APIs as managed by Boot 4 |
| `spring-boot-devtools` | Optional classpath restart during development |
| `lombok` | `@Data`, `@AllArgsConstructor`, `@NoArgsConstructor` on `Actor` |
| `spring-boot-starter-webmvc-test` | `@SpringBootTest` support |

`spring-context` is **not** declared directly. The web starter brings it transitively. XML configuration files are not required.

Java version in the POM is **23**.

## HTTP surface

Base URL: `http://localhost:3000/actors`

| Method | Path | Behaviour |
| --- | --- | --- |
| GET | `/actors` | All actors, optionally filtered by `name` and/or `movie` query parameters (substring, case-insensitive) |
| GET | `/actors/{id}` | Single actor, or JSON `null` if missing |
| POST | `/actors` | Appends the JSON body to the list; no id generation |
| PUT | `/actors/{id}` | Overwrites `name` and `movieName` on the matching element |
| DELETE | `/actors/{id}` | Removes the matching element; returns a plain string |

Example:

```text
GET /actors?name=tom
POST /actors    { "id": 6, "name": "X", "movieName": "Y" }
PUT /actors/1   { "name": "New", "movieName": "New Film" }
DELETE /actors/5
```

Missing entities on GET/PUT return `null` (serialized as JSON `null` with a typical 200 status). No `ResponseEntity` or `@ResponseStatus` is used, so HTTP status codes stay at defaults (200 even for “not found”).

## Conceptual background: Spring Boot as annotated IoC plus auto-configuration

### What Boot actually starts

`SpringApplication.run` still produces an `ApplicationContext` (usually `AnnotationConfigServletWebServerApplicationContext`). Beans are still beans. The difference is how definitions appear:

1. The class annotated with `@SpringBootApplication` is registered as a configuration class.
2. **Component scanning** finds `@Component` / `@RestController` / `@Service` in the same package and subpackages.
3. **Auto-configuration** classes shipped inside Spring Boot JARs are loaded if their conditions match (`@ConditionalOnClass`, `@ConditionalOnMissingBean`, …). A `DispatcherServlet`, `HttpMessageConverters`, and a web server bean appear **without being declared in `AppConfig`**.

That is the replacement for XML: not a 1:1 rewrite of each `<bean>`, but a convention that registers infrastructure beans automatically.

### `@SpringBootApplication` unpacked

`@SpringBootApplication` is a composed annotation. It is equivalent to:

| Included annotation | Effect |
| --- | --- |
| `@SpringBootConfiguration` (a `@Configuration`) | The class may declare `@Bean` methods |
| `@EnableAutoConfiguration` | Activates Boot auto-configuration |
| `@ComponentScan` | Scans the package of the annotated class downward |

Placing the main class in `com.example.actor_management` is therefore required for `controller` and `model` to be found. A main class in the default package would scan too little or too much.

### Web annotations and their XML / servlet ancestors

| Annotation | Meaning | Older equivalent |
| --- | --- | --- |
| `@RestController` | Bean + MVC controller + `@ResponseBody` on every method | `<bean>` + `@Controller` + each method annotated `@ResponseBody`; or XML servlet mappings |
| `@Controller` | MVC controller that typically returns a **view name** | Spring MVC XML `DispatcherServlet` handlers |
| `@RequestMapping("/actors")` | Class-level path prefix | `url-pattern` / handler mapping |
| `@GetMapping` | Shortcut for `@RequestMapping(method = GET)` | same |
| `@PostMapping` / `@PutMapping` / `@DeleteMapping` | HTTP verbs for REST | same |
| `@PathVariable` | Binds `{id}` from the URI | path template variables |
| `@RequestParam` | Binds query string (`?name=`). `required = false` allows omission. | servlet `getParameter` |
| `@RequestBody` | Deserializes HTTP body (JSON → `Actor`) | `HttpMessageConverter` (Jackson) |

`@GetMapping` is **not** a different bean stereotype. It is only a mapping. The bean stereotype is `@RestController`.

`@RestController` versus `@Controller`: both are scanned as beans. `@RestController` = `@Controller` + `@ResponseBody`. Without `@ResponseBody`, a return of `List<Actor>` would be interpreted as a **view name**, not as JSON.

### `@Component` on `Actor`

`Actor` is annotated with `@Component` as well as Lombok constructors. That registers **one singleton `Actor` bean** in the context (fields defaulted to 0 / null) **in addition to** the ordinary Java objects stored in the controller list.

Those list elements are created with `new Actor(...)`. They are **not** Spring beans. The `@Component` on the class does not make every `new Actor` a bean. Only the single container-managed instance is a bean, and it is never injected into the controller.

For a request DTO / entity, `@Component` is usually omitted. Stereotypes belong on services, controllers, and repositories. The annotation is harmless but misleading: it suggests that `Actor` is a managed collaborator rather than data.

### Why the list is `final` and lives on the controller

`final private List<Actor> actors` (written as `final private` rather than the conventional `private final`) is initialized in the field declaration. The controller is a singleton, so the list is effectively an application-wide in-memory database. Concurrent HTTP requests would share it without synchronization; that is acceptable for a lab and incorrect under load.

Lab 07 moves this state into H2 via a repository so that the controller no longer owns storage.

### `application.properties` versus XML

| Property | Meaning | XML-era analogue |
| --- | --- | --- |
| `spring.application.name` | Logical name of the application | not typical in core XML |
| `server.port=3000` | Embedded server port (default 8080) | connector port in a `server.xml` or not applicable |

There is no `DispatcherServlet` bean in this file. Boot registers it because the web starter is present.

### Jackson and Lombok

JSON property names follow JavaBean getters: `movieName` → `"movieName"`. `@NoArgsConstructor` is required for Jackson to instantiate `Actor` on POST/PUT before setters run. `@AllArgsConstructor` supports the seed `new Actor(1, "Tom Hanks", ...)`.

## How a request is processed (passive)

1. An HTTP request arrives on port 3000.
2. The embedded server forwards it to Spring MVC’s `DispatcherServlet`.
3. A handler mapping selects a method on the `ActorController` singleton.
4. Arguments are bound (`@PathVariable`, `@RequestParam`, `@RequestBody`).
5. The method runs against the in-memory list.
6. The return value is written as JSON (or a raw string for DELETE) with default status 200.

## How the application is run

```text
mvn spring-boot:run
```

or the `ActorManagementApplication` main method from the IDE. The Maven Wrapper (`mvnw`) is present on this branch.

## Notes for assessment

- This is Spring Boot MVC, not Spring Data.
- Filtering is done in Java loops, not in SQL.
- `@Component` on the model is not required for JSON mapping.
- The API is stateful only for the lifetime of the JVM process.
- Port **3000** is a deliberate override of Boot’s 8080.
