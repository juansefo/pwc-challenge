# PwC Land Route Finder

A REST API that calculates the shortest land route between two countries using BFS over a live dataset of 250 countries and their borders.

---

## Stack

| Tool | Version |
|---|---|
| Java | 25 |
| Spring Boot | 4.0.6 |
| Spring WebFlux + Reactor Core | 3.8.5 |
| Gradle | 9.5.1 |
| JUnit | 6.0.3 |

### Why Java 25

Java 25 is the latest LTS release and brings several features that make the codebase cleaner and safer:

- **Records** — immutable data carriers with zero boilerplate, used throughout for Value Objects (`CountryCode`, `Route`) and DTOs (`RouteResponse`, `CountryApiDto`). No manual `equals`, `hashCode`, or `toString` needed.
- **Pattern matching and sealed types** — tighter, exhaustive modelling of domain states without unchecked casts.
- **Virtual threads (Project Loom)** — although this project is fully non-blocking by design, virtual threads are available as an escape hatch for any blocking integration without the cost of OS threads.
- **Sequenced collections** — `List.getFirst()` / `getLast()` / `.reversed()` used directly in the BFS path reconstruction, replacing verbose index arithmetic.
- **Stream enhancements** — `Stream.iterate` with a predicate and `Stream.generate` with `takeWhile` power the functional BFS loop in `CountryGraph`.

### Why Reactor and Spring Boot WebFlux

The countries graph is fetched from an external HTTP API on every cold start. A blocking HTTP call would tie up a thread for the full network round-trip. WebFlux + Reactor solve this without sacrificing developer ergonomics:

- **Non-blocking I/O end to end** — no thread sits idle waiting for the GitHub response. The same thread handles other requests while the network call completes.
- **`Mono.cache()`** — the graph fetch is a one-time cost. The first subscriber triggers the HTTP call; every subsequent subscriber gets the cached result instantly, at zero overhead.
- **Backpressure** — `Flux` propagates demand signals upstream, preventing memory pressure if the countries endpoint ever starts streaming large payloads.
- **Composable error handling** — `Mono.defer()` ensures that domain validation errors (blank country codes, unknown countries, no land route) surface as `onError` signals rather than synchronous throws, giving the `GlobalExceptionHandler` a single, uniform place to map them to RFC 9457 `ProblemDetail` responses.
- **`StepVerifier`** — Reactor's testing utility makes async pipelines as straightforward to assert as synchronous code.

### Why Hexagonal Architecture

The codebase is split into three Gradle modules that enforce the dependency direction at compile time: `domain ← application ← infra`.

- **Domain stays pure** — `CountryGraph`, `CountryCode`, and `Route` have zero Spring imports. The BFS algorithm and all business rules live here and can be tested with plain JUnit, no application context needed.
- **Swappable adapters** — the countries data currently comes from a GitHub JSON file via `WebClient`. Switching to a database or a different API means writing a new `CountryGateway` implementation; the domain and application layers are untouched.
- **Isolated testing** — each layer is tested independently. Domain tests use plain Java. Application tests stub the gateway with a lambda. Infra tests use `@WebFluxTest` slices.
- **Explicit wiring** — `BeanConfig.java` is the single place where interfaces are bound to their implementations. There is no hidden auto-wiring or classpath magic.

---

## Running the Project

### Prerequisites

- **Java 25** — install via [SDKMAN](https://sdkman.io/): `sdk install java 25.0.3-oracle`
- Set `JAVA_HOME`:
  ```bash
  export JAVA_HOME=$(sdk home java 25.0.3-oracle)
  ```

### Build

```bash
./gradlew build
```

Compiles all modules and runs the full test suite (domain + application).

### Run

```bash
./gradlew :infra:bootRun
```

The application starts on **port 8081**.

### Health check

```bash
curl http://localhost:8081/actuator/health
```

Expected: `{"status":"UP"}`

---

## API

### `GET /routing/{origin}/{destination}`

Returns the shortest land route between two countries identified by their [ISO 3166-1 alpha-3](https://en.wikipedia.org/wiki/ISO_3166-1_alpha-3) codes.

**Parameters**

| Parameter | Description | Example |
|---|---|---|
| `origin` | Departure country (case-insensitive) | `CZE` |
| `destination` | Arrival country (case-insensitive) | `ITA` |

**Happy path**

```bash
curl http://localhost:8081/routing/CZE/ITA
```

```json
{"route":["CZE","AUT","ITA"]}
```

**No land route (island nations)**

```bash
curl http://localhost:8081/routing/AUS/JPN
```

```json
{
  "type": "about:blank",
  "title": "No Land Route",
  "status": 404,
  "detail": "No land route found between AUS and JPN"
}
```

**Unknown country code**

```bash
curl http://localhost:8081/routing/XXX/ITA
```

```json
{
  "type": "about:blank",
  "title": "Country Not Found",
  "status": 400,
  "detail": "Country not found: XXX"
}
```

**HTTP status codes**

| Scenario | Status |
|---|---|
| Route found | 200 OK |
| Unknown country code | 400 Bad Request |
| No land route exists | 404 Not Found |

---

## Project Structure

```
com.pwc
├── Application.java                    ← Spring Boot entry point
├── domain                              ← pure Java, zero framework imports
│   ├── exception/                      ← DomainException and typed subtypes
│   ├── model/                          ← CountryCode, Route, CountryGraph (BFS)
│   └── port/
│       ├── in/  RoutingUseCase         ← input port (use case interface)
│       └── out/ CountryGateway         ← output port (data source interface)
├── application
│   └── service/ RoutingService         ← thin orchestrator, no Spring annotations
└── infra
    ├── adapter/in/web/                 ← RoutingController, GlobalExceptionHandler
    ├── adapter/out/http/               ← CountryHttpAdapter (WebClient + cache)
    └── config/ BeanConfig              ← single wiring point for all beans
```
