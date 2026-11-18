# Lab 06 — Spring AOP on a Service Bean

No REST API is implemented. A `StudentService` singleton is invoked from a `CommandLineRunner` at startup so that Aspect-Oriented Programming (AOP) advice can be observed on the console. Three `@Aspect` beans (`TimingAspect`, `LoggingAspect`, `AuditAspect`) intercept selected join points. A custom annotation `@TrackExecution` is used as a pointcut marker.

Spring Core IoC from Labs 03–04 is assumed: `StudentService` and the aspects are beans. The new topic is **cross-cutting behaviour** attached without editing the service methods themselves.

## What this lab is for (quick orientation)

Advice types (`@Before`, `@After`, `@AfterReturning`, `@AfterThrowing`, `@Around`), named `@Pointcut` expressions (`execution`, `within`, `args`, `target`, `this`, `@annotation`), `@Order` among multiple aspects, self-invocation limitations, and a custom annotation are demonstrated.

## Runtime behaviour

`SpringApplication.run` starts a Boot context (starter **without** web MVC as a required API surface; `server.port=5000` is set but the lab’s purpose is the runner, not HTTP).

A `@Bean` method on `AopPracticeApplication` produces a `CommandLineRunner`. After the context is ready, that runner is executed. It calls, in sequence:

1. `registerStudent("Obssa")` — `@Around` timing + logging pointcuts
2. `getStudent("Obssa")` — `@AfterReturning` (result is `void`, so the bound result is `null`)
3. `deleteStudent("Obssa")` — `@After`
4. `riskyOperation()` — exception is thrown, `@AfterThrowing` runs, caller catches it
5. `updateStudent("Obssa")` — methods annotated `@TrackExecution` also fire `AuditAspect`
6. `outerMethod()` — `innerMethod()` is called **inside** the same class; the inner call does **not** go through the proxy
7. `printStudentName` / `printStudentDetails` — `args(String)` matches only the one-string method

Console lines prefixed `[AROUND]`, `[BEFORE]`, `[WITHIN]`, `[ARGS]`, `[TARGET]`, `[THIS]`, `[AFTER RETURNING]`, `[AFTER]`, `[AFTER THROWING]`, `[AUDIT]` are printed by aspects, not by the service.

## Project layout

| Path | Role |
| --- | --- |
| `AopPracticeApplication.java` | Boot entry + `CommandLineRunner` `@Bean` |
| `service/StudentService.java` | Target object (`@Service`); business methods are stubs that print |
| `aspect/TimingAspect.java` | `@Around` on `registerStudent`, `@Order(1)` |
| `aspect/LoggingAspect.java` | Multiple pointcuts and advice, `@Order(2)` |
| `aspect/AuditAspect.java` | `@annotation(TrackExecution)`, `@Order(3)` |
| `annotation/TrackExecution.java` | Custom marker annotation (runtime retention) |
| `application.properties` | `spring.application.name`, `server.port=5000` |

## Dependencies (new relative to Lab 05)

| Artifact | Role |
| --- | --- |
| `spring-boot-starter` | Core Boot + auto-config **without** MVC being the focus |
| `spring-boot-starter-aspectj` | Spring AOP, AspectJ weaver/runtime used by `@Aspect` proxying |
| `spring-boot-starter-test` | Tests |
| `spring-boot-devtools` | Development restarts |

Lombok is not used. There is no web starter on this branch (unlike Lab 05). Java version is **21**.

`@EnableAspectJAutoProxy` is **not** written by hand. Boot’s AOP starter / auto-configuration enables it when `spring-boot-starter-aspectj` is present.

## Conceptual background: AOP in Spring

### Why AOP exists

Logging, timing, auditing, and transaction boundaries are **cross-cutting**: they would otherwise be copy-pasted into every service method. AOP keeps that code in aspect classes. The service stays focused on domain steps (`Registering student: ...`).

Transactions in later JPA labs (`@Transactional`) are implemented with the same proxy mechanism.

### Join point, pointcut, advice, aspect, weaving

| Term | Meaning in this project |
| --- | --- |
| Join point | A well-defined point in execution — here, a **method execution** on a Spring bean |
| Pointcut | A predicate selecting join points (`execution(* ...StudentService.registerStudent(..))`) |
| Advice | Code that runs at those join points (`@Before`, `@Around`, …) |
| Aspect | A class that holds pointcuts + advice (`@Aspect` + `@Component`) |
| Weaving | Combining aspect and target. Spring uses **runtime proxies**, not compile-time bytecode weaving, unless full AspectJ is configured. |

Spring AOP by default intercepts **public method executions on Spring beans**. `new StudentService()` would not be advised. Fields, `private` methods (called internally), and constructors are not join points for Spring AOP.

### Proxies: JDK versus CGLIB, and self-invocation

`StudentService` implements no interface, so a **CGLIB subclass proxy** is created. Calls from the `CommandLineRunner` go to the proxy, then to advice, then to the real method.

`outerMethod()` calls `innerMethod()` with `this.innerMethod()` on the **raw target**. The proxy is skipped. `[BEFORE]` for `innerMethod` does not run (or runs only if some other path called it through the proxy). That is the **self-invocation** demonstration.

XML-era equivalent of creating a proxy: `ProxyFactoryBean` or `<aop:config>` in an AOP XML namespace. Annotation equivalent used here: `@Aspect` + component scan.

### Advice types (and when they run)

| Annotation | When it runs | Can prevent the method? |
| --- | --- | --- |
| `@Before` | Immediately before the join point | Only by throwing |
| `@AfterReturning` | After a normal return; may bind the return value | No |
| `@AfterThrowing` | After an exception leaves the method | No |
| `@After` | Finally: both success and failure | No |
| `@Around` | Surrounds the join point; must call `proceed()` to run the method | Yes (skip or replace `proceed`) |

`@Around` is a superset: timing is implemented by recording milliseconds, calling `proceed()`, then printing the delta. If `proceed()` were omitted, `registerStudent` would never run.

### Pointcut designators used in `LoggingAspect`

| Designator | Expression in code | Selects |
| --- | --- | --- |
| `execution` | `execution(* com.example.aop_practice.service.*.*(..))` | Any return type, any method name, any parameters, on types in that package |
| `within` | `within(com.example.aop_practice.service..*)` | Any join point **in types** under that package (`..*` includes subpackages) |
| `args` | `args(String)` | Methods whose **runtime** arguments are a single `String` |
| `target` | `target(StudentService)` | The proxied object is `StudentService` |
| `this` | `this(StudentService)` | The **proxy** (`this` in AOP terminology) is assignable to `StudentService` |
| `@annotation` | `@annotation(...TrackExecution)` | The method carries that annotation |

`execution` versus `within`: `execution` matches method signatures; `within` matches the declaring type. For a simple service they overlap; they diverge with inheritance and nested types.

`target` versus `this`: `target` is the real `StudentService`. `this` is the proxy. Both match here because the proxy extends/implements the service type.

Named pointcuts (`studentServiceMethods()`) are empty methods whose purpose is reuse. Advice refers to them by method name: `@Before("studentServiceMethods()")`. Composition uses `&&` (`studentServiceMethods() && methodsWithStringArgument()`).

### `@Order` on aspects

Lower values run **earlier** on the way in.

- `TimingAspect` `@Order(1)` — outermost `@Around` for `registerStudent`
- `LoggingAspect` `@Order(2)` — `@Before` runs inside the around
- `AuditAspect` `@Order(3)` — only on `@TrackExecution` methods

For `@Around`, “before `proceed`” runs from lowest order to highest, and “after `proceed`” unwinds in reverse.

### Custom annotation `@TrackExecution`

```text
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
```

- `METHOD` — may be placed only on methods (`updateStudent`)
- `RUNTIME` — visible to Spring via reflection; `SOURCE` would make the pointcut never match
- `@Documented` — appears in Javadoc; no runtime effect

The annotation has no attributes. It is a **marker**. XML analogue would be listing the method in an `<aop:pointcut expression="execution(...updateStudent..)"/>`. The annotation is more stable when method names change: the pointcut stays `@annotation(...)`.

### `@Service` and `@Component` on aspects

`StudentService` uses `@Service` so it is a scanned singleton. Aspects use `@Component` **and** `@Aspect`. `@Aspect` alone is not enough without a bean: the class must be registered (`@Component`, `@Bean`, or XML `<bean>`). Boot scanning picks up `aspect` and `service` packages under `com.example.aop_practice`.

### `CommandLineRunner` as a `@Bean`

Lab 04 defined domain beans with `@Bean`. Here `@Bean CommandLineRunner run(StudentService studentService)` registers a callback bean. The `StudentService` parameter is injected by type (only one such bean). After startup, Boot calls `run(String... args)` on every `CommandLineRunner`. This is the replacement for putting demo calls in `main` after `getBean`.

`ApplicationRunner` is similar; it receives `ApplicationArguments` instead of a raw `String[]`.

## How the code proceeds, step by step

1. Context refresh creates proxies for `StudentService` and registers aspect beans.
2. `CommandLineRunner` is invoked.
3. Each service call hits matching advice according to pointcuts.
4. `riskyOperation` throws; `@AfterThrowing` logs; `main` runner catches and continues.
5. `updateStudent` matches both generic service pointcuts and `@TrackExecution` audit advice.
6. `innerMethod` from `outerMethod` is not intercepted.
7. `printStudentDetails(String, int)` does not match `args(String)`; `printStudentName(String)` does.

## How the application is run

```text
mvn spring-boot:run
```

The log of prefixed aspect messages is the lab output. No HTTP client is required.

## Notes for assessment

- Aspects are beans; pointcuts only apply to Spring-managed calls through a proxy.
- Self-invocation is a standard exam trap and is intentionally exercised.
- `@Order` makes multi-aspect sequencing explicit.
- `getStudent` is `void`, so `[AFTER RETURNING] Result: null` is expected.
- This lab does not persist students; names are only arguments to `System.out.println`.
