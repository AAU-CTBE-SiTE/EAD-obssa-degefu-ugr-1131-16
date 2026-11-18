# Lab 03 — Spring Core with XML Bean Configuration

JPA is left behind. This branch is a **Spring Framework IoC (Inversion of Control)** demonstration. Three plain Java objects (`Student`, `Address`, `Subject`) are declared as **beans** in `beansConfig.xml`. The container instantiates them, injects collaborators, and hands a fully wired `Student` to `main`. No web server, no database, and no Spring Boot are involved.

This is the first branch in which the word *bean* has a Spring-specific meaning.

## What this lab is for (quick orientation)

Object graphs that would otherwise be assembled with `new` and setters in `main` are assembled by the container from XML. Setter injection, `ref`, nested `<list>`, and `ClassPathXmlApplicationContext` are the techniques under assessment.

## Runtime behaviour

`main` constructs a `ClassPathXmlApplicationContext` with the classpath resource `beansConfig.xml`. During context refresh the following takes place, in order:

1. The XML is parsed against the Spring beans schema.
2. Bean definitions are registered: `address`, `oop`, `ead`, `student`.
3. Singletons are instantiated (default scope).
4. Properties are injected: scalars from `value`, collaborators from `ref`, the subject collection from `<list>`.
5. `context.getBean("student", Student.class)` returns the singleton already sitting in the container.
6. `toString` (Lombok) is printed, then `getDetails()` prints the name and each subject title.

No bean is created with `new` inside `App`. The only `new` is the application context itself.

## Project layout

| Path | Role |
| --- | --- |
| `src/main/resources/beansConfig.xml` | Bean definitions (the IoC configuration) |
| `src/main/java/org/example/App.java` | Bootstraps the XML context and retrieves `student` |
| `src/main/java/org/example/Student.java` | Aggregate root: id, name, age, `Address`, `List<Subject>` |
| `src/main/java/org/example/Address.java` | Nested value object (city, country) |
| `src/main/java/org/example/Subject.java` | Nested value object (subjectName) |
| `pom.xml` | `spring-context` and Lombok |

## Dependencies (new relative to Labs 01–02)

MySQL, Hibernate, and the JPA API are **absent**. This module is not a persistence lab.

| Artifact | Role |
| --- | --- |
| `org.springframework:spring-context:7.0.8` | IoC container, `ApplicationContext`, XML bean factory, `ClassPathXmlApplicationContext`. Transitively brings `spring-beans`, `spring-core`, `spring-aop`, and `spring-expression`. |
| `org.projectlombok:lombok` | `@Data` / `@ToString` on the model classes so XML-injected fields are printable. |
| `junit:junit:3.8.1` (test) | Legacy JUnit 3, unused by the demonstration. |

`spring-context` is the classic “Spring Core” dependency. Spring Boot starters in Labs 05–07 pull a managed version of the same libraries plus auto-configuration.

## Conceptual background: IoC, DI, and beans (focus of this lab)

### Inversion of Control

Without Spring, `App` would own construction:

```text
Address a = new Address();
a.setCity("Addis");
Student s = new Student();
s.setAddress(a);
```

Control over *which* implementations exist and *how* they are wired sits in application code. IoC **inverts** that: the container owns construction. Application code asks for a ready object (`getBean`). The direction of dependency is inverted relative to `new`.

### Dependency Injection as the mechanism of IoC

Injection is how the container fills collaborators.

| Style | XML form | What happens |
| --- | --- | --- |
| Setter injection | `<property name="address" ref="address"/>` | `setAddress(...)` is called after construction |
| Constructor injection | `<constructor-arg ref="address"/>` | Not used in this file; the constructor is called with arguments |
| Field injection | annotations in later labs (`@Autowired` on a field) | The field is set by reflection |

This XML uses **setter injection** exclusively. Lombok `@Data` generates the setters Spring needs. If a setter were missing, context refresh would fail with a `BeanCreationException` / `NotWritablePropertyException`.

### What a Spring bean is

A bean is an object whose lifecycle is managed by the container: instantiation, dependency population, initialization callbacks, and (for singletons) a single shared instance.

It is not required to implement a Spring interface. `Address`, `Subject`, and `Student` are POJOs. Spring metadata lives in XML (this lab) or in annotations (Lab 04 onward).

### Anatomy of `beansConfig.xml`

The root `<beans>` element declares the Spring beans namespace. Each `<bean>` has:

| Attribute | Meaning |
| --- | --- |
| `id` | Lookup name (`getBean("student")`). Must be unique in the context. |
| `class` | Fully qualified class to instantiate. Spring calls the no-arg constructor, then setters. |

Nested `<property>` elements:

| Form | Meaning |
| --- | --- |
| `value="Addis"` | Converted to the property type (`String`, `int` via conversion). |
| `ref="address"` | Another bean is injected by id. This creates a **dependency graph**. |
| `<list><ref bean="oop"/>...</list>` | A `java.util.List` is built and `setSubjects` is called. Order in XML is preserved. |

`id` versus `name`: `id` is the canonical identifier. `name` can supply aliases. Only `id` is used here.

`ref` versus `value`: `value` is a literal. `ref` is a pointer to another bean. Using `value` where an object is required would fail conversion.

### Scopes (defaults in this file)

No `scope` attribute is set, so every bean is a **singleton**: one instance per container. `getBean("student")` called twice would return the same object identity. Prototype scope is demonstrated in Lab 04.

Other scopes that exist in Spring but are not used here: `request`, `session` (web-aware contexts), `application`.

### Bean graph in this project

```text
student
  ├── address  (ref)
  └── subjects (list)
        ├── oop
        └── ead
```

`address`, `oop`, and `ead` are first-class beans (they can be retrieved by id on their own). They are not inner beans. Inner beans (`<bean>` nested inside `<property>` without an id) would be anonymous and unusable from `getBean`.

### `ApplicationContext` versus `BeanFactory`

`BeanFactory` is the minimal container (`getBean`). `ApplicationContext` extends it with:

- classpath/file/web environment
- internationalization
- event publication
- **eager singleton pre-instantiation** on refresh (by default)

`ClassPathXmlApplicationContext` is an `ApplicationContext` that loads XML from the classpath root (`src/main/resources`). The file name in code, `beansConfig.xml`, must match the resource name exactly. There is no Spring Boot `application.properties` lookup here.

### Lifecycle (what happens inside refresh)

For each singleton:

1. Instantiation (`new Student()` via reflection)
2. Population of properties
3. Aware callbacks (`BeanNameAware`, `ApplicationContextAware` — unused)
4. `BeanPostProcessor` before-init
5. `@PostConstruct` / `InitializingBean` / `init-method` (none declared)
6. After-init post-processors
7. The instance is stored in the singleton cache

Destruction callbacks run when the context is closed. `main` does not call `close()`. For XML-defined beans with resources, `AbstractApplicationContext.close()` or try-with-resources on `ClassPathXmlApplicationContext` would be required for an orderly shutdown.

### Why XML still matters after annotations exist

Lab 04 and Spring Boot prefer Java and annotation config. XML remains useful conceptually because it makes the container’s job **visible**: ids, refs, and lists are written out instead of inferred. Interview and exam questions still describe `<bean>`, `<property>`, `ref`, and scopes using this model. Annotation config is a different *syntax* for the same bean definitions.

Correspondence that is used in Lab 04 (preview, not duplicated there as a full lecture):

| XML | Java / annotation equivalent |
| --- | --- |
| `<bean id="address" class="...Address">` | `@Bean` method named `address()` or `@Component` on the class |
| `<property name="city" value="Addis"/>` | `setCity` in the `@Bean` method body, or `@Value` |
| `<property name="address" ref="address"/>` | method parameter `Address address` on the `@Bean` factory, or `@Autowired` |
| `<list><ref bean="oop"/></list>` | `Arrays.asList(...)` in the factory method |
| `scope="prototype"` | `@Scope("prototype")` |
| `ClassPathXmlApplicationContext` | `AnnotationConfigApplicationContext` |

## How the code proceeds, step by step

1. `new ClassPathXmlApplicationContext("beansConfig.xml")` starts a refresh.
2. Four bean definitions are loaded.
3. `Address` is created; `city` and `country` are set.
4. Two `Subject` beans are created with different `subjectName` values.
5. `Student` is created; scalar properties are set; `address` is injected; a list containing the two subject beans is injected.
6. `getBean("student", Student.class)` returns that instance.
7. `Student.toString()` and `getDetails()` write to stdout.

## How the application is run

No database is required.

```text
mvn compile exec:java -Dexec.mainClass=org.example.App
```

Expected output includes the Lombok `toString` of the student (with nested address and subjects) and two numbered subject lines from `getDetails()`.

## Notes for assessment

- The container, not `App`, is responsible for wiring.
- Setter injection plus `ref` plus `<list>` is the XML skill being shown.
- Default singleton scope applies to every bean in this file.
- Lombok is a compile-time generator; it is not a Spring stereotype. Spring sees ordinary getters and setters in the bytecode.
- Package `org.example` and resource `beansConfig.xml` must stay aligned; moving the XML out of `src/main/resources` would make the classpath lookup fail.
