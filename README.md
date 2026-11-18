# Lab 04 — Spring Core with Java `@Configuration` (XML replaced)

The domain model is the same shape as Lab 03 (`Student`, `Address`, `Subject`). The XML file is removed. Bean definitions are written as `@Bean` factory methods on a `@Configuration` class. The context type changes from `ClassPathXmlApplicationContext` to `AnnotationConfigApplicationContext`. Prototype scope is applied to `Student` so that identity of two `getBean` results can be observed.

## What this lab is for (quick orientation)

This branch is the annotation-era counterpart of Lab 03. The IoC container is unchanged in role; only the metadata format and one scope differ. `@Qualifier` is used because two beans of type `Subject` exist.

## Runtime behaviour

`main` creates an `AnnotationConfigApplicationContext` with `AppConfig.class`. Spring scans that configuration class, invokes each `@Bean` method according to dependencies, and stores the results.

Two lookups of `Student.class` are performed. Because `@Scope("prototype")` is present on the student factory method, **two distinct instances** are created. `student1 == student2` prints `false`.

`student1.setName("John Doe")` mutates only the first instance. `student2.getDetails()` still prints the original name `Mohammed Ali` from the factory method, which confirms that prototype beans do not share mutable state.

`Address` and `Subject` remain singletons. Both student instances receive the **same** `Address` object (singleton injected into prototypes).

`ClassPathXmlApplicationContext` is imported in `App` but is not used.

## Project layout

| Path | Role |
| --- | --- |
| `src/main/java/org/obssa/AppConfig.java` | Java configuration: `@Bean` definitions, `@Scope`, `@Qualifier` |
| `src/main/java/org/obssa/App.java` | Annotation-config context bootstrap and prototype demo |
| `src/main/java/org/obssa/Student.java` | Same POJO shape as Lab 03 |
| `src/main/java/org/obssa/Address.java` | Same POJO shape as Lab 03 |
| `src/main/java/org/obssa/Subject.java` | Same POJO shape as Lab 03 |

There is no `beansConfig.xml` and no `src/main/resources` configuration in this snapshot.

## Dependencies

The dependency set matches Lab 03 (`spring-context` 7.0.8, Lombok, JUnit 3). No new libraries are introduced. The change is configuration style, not classpath.

Artifact id is `lab-04`; package is `org.obssa`.

## Conceptual background: Java configuration as a replacement for XML

### Same container, different definition source

A `BeanDefinition` is an internal Spring object describing type, name, scope, and property values. XML `<bean>` tags and `@Bean` methods both produce `BeanDefinition` instances. After refresh, `getBean` does not know which syntax was used.

### `@Configuration`

`@Configuration` marks a class as a source of bean definitions. It is itself a bean. Spring typically enhances it with CGLIB so that calls from one `@Bean` method to another go through the container (singleton caching) instead of `new` each time. In this `AppConfig`, beans collaborate through **method parameters**, not by calling `address()` from `student()`. Parameter injection is the clearer form:

```text
public Student student(Address address, @Qualifier("java") Subject java, ...)
```

The container sees the parameters, looks up matching beans, and supplies them when the factory method runs. That is constructor-style injection **into the factory method**, not into `Student`’s constructor (`Student` is still populated with setters inside the method body).

### `@Bean`

`@Bean` on a method tells Spring:

1. Call this method during context initialization (for singletons) or on each request (for prototypes).
2. Register the return value as a bean.
3. Use the method name as the default bean name (`address`, `java`, `math`).

`@Bean(name = "Student")` overrides the default. The bean name becomes `Student` (capital S). Lookup in `App` is done by **type** (`getBean(Student.class)`), so the name override does not affect that call. A lookup by the string `"student"` would fail; `"Student"` would succeed.

Default bean name rules:

| Source | Default name |
| --- | --- |
| `@Bean` method `address()` | `address` |
| `@Component` class `ActorController` | `actorController` (decapitalized) |
| `@Bean(name = "Student")` | `Student` |

### `@Qualifier`

Two beans have type `Subject` (`java` and `math`). Injection by type alone is ambiguous and would throw `NoUniqueBeanDefinitionException`. `@Qualifier("java")` selects the bean whose **name** is `java` (the method name). XML equivalent is `ref="java"` — an explicit id, which was never ambiguous.

`@Qualifier` is not a stereotype. It only disambiguates. It is often paired with `@Autowired` on fields; here it is paired with `@Bean` method parameters, which are autowired automatically.

Related annotations that are *not* used in this lab but sit in the same family:

| Annotation | Role |
| --- | --- |
| `@Primary` | Marks one bean as the default when multiple candidates exist, without a qualifier at the injection point |
| `@Autowired` | Requests injection (field, setter, constructor). Constructor injection without `@Autowired` also works when there is a single constructor (Spring 4.3+). |
| `@Resource` (Jakarta) | Injection by **name** first, then type |
| `@Inject` (Jakarta) | JSR-330 analogue of `@Autowired` |

### `@Scope("prototype")`

XML equivalent: `<bean ... scope="prototype">`.

| Scope | Instance policy |
| --- | --- |
| `singleton` (default) | One object per container; stored in the singleton cache |
| `prototype` | A new object every time `getBean` is called (or every time the bean is injected into a newly created collaborator) |

Subtle rule: a prototype **injected into a singleton** is created once, when the singleton is created. The singleton then holds that one prototype forever. That trap is not shown here because `Student` is retrieved from the context directly, twice.

`student1 == student2` is the identity check that proves prototype behaviour. For a singleton it would print `true`.

### Stereotype annotations versus `@Bean`

This lab uses **explicit factory methods** (`@Bean`). It does not put `@Component` on `Student`. That is a deliberate parallel with XML: the class stays a POJO with no Spring imports; metadata lives in `AppConfig`.

The other style (Labs 05–07) puts `@Component`, `@Service`, `@Repository`, or `@RestController` on the class and relies on **component scanning**.

| Mechanism | Where metadata lives | Typical use |
| --- | --- | --- |
| XML `<bean>` | `beansConfig.xml` | Lab 03 |
| `@Bean` in `@Configuration` | Java config class | Lab 04; also used for objects from third-party classes that cannot be annotated |
| `@Component` and specializations | On the class + `@ComponentScan` | Spring Boot default |

`@Component`, `@Service`, `@Repository`, and `@Controller` / `@RestController` are **almost the same** to the container: all are discovered by scanning and registered as beans. Differences:

| Annotation | Extra meaning |
| --- | --- |
| `@Component` | Generic stereotype |
| `@Service` | Semantic: business layer. No extra behaviour by default. |
| `@Repository` | Semantic: persistence. Enables persistence exception translation (`DataAccessException`) when a post-processor is present. |
| `@Controller` | MVC controller; used with view resolvers |
| `@RestController` | `@Controller` + `@ResponseBody` (return values written as HTTP body, typically JSON) |

`@Configuration` is also a `@Component`. `@SpringBootApplication` in later labs includes `@Configuration`, so `@Bean` methods can be placed on the application class (Lab 06 does this with `CommandLineRunner`).

### `AnnotationConfigApplicationContext` versus XML context versus Spring Boot

| Bootstrap | Configuration source |
| --- | --- |
| `ClassPathXmlApplicationContext("beansConfig.xml")` | XML |
| `new AnnotationConfigApplicationContext(AppConfig.class)` | One or more `@Configuration` classes |
| `SpringApplication.run(App.class, args)` (Boot) | `@SpringBootApplication` class + auto-configuration + `application.properties` |

Spring Boot still creates an `ApplicationContext`. `getBean` still works. Auto-configuration is a large set of conditional `@Configuration` classes on the classpath (Lab 05).

### What was not moved from XML

No `init-method`, `destroy-method`, `factory-method`, `lazy-init`, or `depends-on` is declared. Those XML attributes map to `@Bean(initMethod=..., destroyMethod=...)`, `@Lazy`, and `@DependsOn`.

Property values (`"Addis Ababa"`, age `60`) are hard-coded in Java rather than in `<property value="...">`. Externalization to `.properties` files would use `@Value("${city}")` or `@ConfigurationProperties`.

## How the code proceeds, step by step

1. `AnnotationConfigApplicationContext` is created with `AppConfig`.
2. Singleton beans `address`, `java`, and `math` are instantiated by calling the corresponding `@Bean` methods.
3. The first `getBean(Student.class)` calls `student(...)`, injecting the three singletons, and returns a new `Student`.
4. The second `getBean(Student.class)` calls `student(...)` again (prototype), producing a second `Student` that still shares the same `Address`.
5. Identity comparison prints `false`.
6. The first instance’s name is changed; the second instance’s `getDetails()` still shows `Mohammed Ali`.

## How the application is run

No database is required.

```text
mvn compile exec:java -Dexec.mainClass=org.obssa.App
```

(`App` is package-private in this snapshot; the IDE run configuration for the class is the reliable launcher.)

## Notes for assessment

- XML from Lab 03 is fully replaced; the object graph is equivalent in kind.
- Prototype scope is the behavioural addition.
- `@Qualifier` is required because two `Subject` beans share a type.
- Unused import of `ClassPathXmlApplicationContext` is leftover from the XML lab and is not part of the running path.
- Bean name `"Student"` is easy to confuse with the default `"student"`.
