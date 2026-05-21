# PwC Challenge

## Stack

| Tool | Version                            |
|---|------------------------------------|
| Java | 25                                 |
| Spring Boot | 4.0.6                              |
| Gradle | 9.5.1       |
| Reactor Core | 3.8.5                              |
| JUnit | 6.0.3                              |

## Build & Run

```bash
./gradlew build                  # compile + test all modules
./gradlew :infra:bootRun         # start the application
./gradlew :infra:bootJar         # produce executable jar
```

Application runs on **port 8081**. Health check: `GET /actuator/health`.

## Architecture — Hexagonal (Ports & Adapters)

Three Gradle submodules enforce the layering at compile time:

```
domain       ← pure Java, zero framework dependency
application  ← use cases only, zero Spring annotations
infra        ← Spring Boot entry point + all adapters
```

Dependency direction: `infra` → `application` → `domain`. The domain knows nothing about its consumers.

### domain (`com.pwc.domain`)

- **model/** — entities as Java records with compact constructor validation
- **port/in/** — input port interfaces (use cases); implemented by `application`
- **port/out/** — output port interfaces (repositories, gateways); implemented by `infra`
- **exception/** — `DomainException` (base) and typed subtypes like `ItemNotFoundException`

Rules:
- No Spring imports. No framework imports of any kind except Reactor.
- Reactor (`Mono`/`Flux`) is permitted — declared as `api` so consumers get it transitively.
- All business invariant violations throw a `DomainException` subtype, never return null.

### application (`com.pwc.application`)

- **service/** — one class per use case, implementing the matching `domain/port/in` interface

Rules:
- Plain Java classes only. No `@Service`, `@Component`, `@Autowired`, or any Spring annotation.
- Receives `domain/port/out` interfaces via constructor injection; never instantiates adapters.
- All Spring wiring happens exclusively in `infra/config/BeanConfig.java`.

### infra (`com.pwc.infra`)

- **adapter/in/web/** — WebFlux `@RestController` classes + `GlobalExceptionHandler`
- **adapter/in/web/dto/** — `*Request` and `*Response` records; never passed to `application` or `domain`
- **adapter/out/persistence/** — implementations of `domain/port/out` interfaces
- **config/BeanConfig.java** — the single `@Configuration` that wires domain interfaces to their implementations

Rules:
- `BeanConfig` is the only place that creates `application` service instances.
- DTOs convert to/from domain types at the controller boundary — never leak into inner layers.
- `Application.java` lives in `com.pwc` (parent package) so `@SpringBootApplication` component-scans `com.pwc.infra`.

## Dependency Management — Version Catalog

All versions live in **`gradle/libs.versions.toml`**. Never hard-code a version string in a `build.gradle.kts`.

```toml
[versions]
spring-boot                  = "4.0.6"
spring-dependency-management = "1.1.7"
reactor                      = "3.8.5"
junit                        = "6.0.3"
```

To bump a dependency, change the version in `libs.versions.toml` only.

### How versions reach each module

| Module | Version source |
|---|---|
| `domain` | Catalog only — `api(libs.reactor.core)` carries an explicit version |
| `application` | Inherits reactor via `domain`'s `api` config; test deps use catalog refs |
| `infra` | Spring dependency management plugin imports the Spring Boot BOM; starters need no version in the build file |

### Catalog accessor convention

Alias names use kebab-case → Kotlin DSL accessors use dots:

```kotlin
libs.reactor.core                     // reactor-core
libs.spring.boot.starter.webflux      // spring-boot-starter-webflux
libs.bundles.spring.web               // bundle: webflux + actuator + validation
alias(libs.plugins.spring.boot)       // plugin
```

## Coding Conventions

- **Reactive-first**: all chains return `Mono<T>` or `Flux<T>`. Never call `.block()` anywhere in the codebase.
- **Constructor injection only**: no field `@Autowired`. All dependencies passed through the constructor.
- **Records** for domain entities and infra DTOs.
- **`HttpStatus` is deprecated in Spring Framework 7.0**: use `HttpStatusCode.valueOf(nnn)` for non-standard codes (e.g., 422). Common codes like `HttpStatus.NOT_FOUND` and `HttpStatus.BAD_REQUEST` remain available.
- **Error mapping**: domain throws typed `DomainException` subtypes → `GlobalExceptionHandler` maps them to RFC 9457 `ProblemDetail` responses. Do not add try/catch blocks in controllers or services.
- **No version strings in build files**: always reference `libs.*` from the version catalog.

## Package Structure

```
com.pwc
├── Application.java                          ← infra, Spring Boot entry point
├── domain
│   ├── exception/
│   │   ├── DomainException.java
│   │   ├── CountryNotFoundException.java
│   │   └── NoLandRouteException.java
│   ├── model/
│   │   ├── CountryCode.java                  ← VO: cca3 string, self-validates, normalises to uppercase
│   │   ├── CountryGraph.java                 ← domain model: adjacency map + BFS findRoute()
│   │   └── Route.java                        ← VO: immutable ordered list of CountryCode
│   └── port/
│       ├── in/RoutingUseCase.java
│       └── out/CountryGateway.java
├── application
│   └── service/RoutingService.java
└── infra
    ├── adapter/
    │   ├── in/web/
    │   │   ├── dto/RouteResponse.java
    │   │   ├── RoutingController.java
    │   │   └── GlobalExceptionHandler.java
    │   └── out/http/
    │       ├── CountryApiDto.java
    │       └── CountryHttpAdapter.java
    └── config/BeanConfig.java
```

## Business Context

See [.context/countries-api.md](.context/countries-api.md) for the full field catalogue
of the countries data source, routing constraints, and candidate future features.
