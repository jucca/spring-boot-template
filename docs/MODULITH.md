# Spring Modulith — feature reference

Read this when you need to change module boundaries, events, or Modulith-related observability. For day-to-day coding rules, use `AGENTS.md` first.

Working example to copy: `com.example.app.user` and `com.example.app.notification`.

## What's active in this project

| Feature | How / where |
|---------|-------------|
| `@ApplicationModule` + verification | Sub-packages under `com.example.app` are modules. `ModulithStructureTest` calls `ApplicationModules.verify()`. |
| Named interfaces (`user::events`) | `com.example.app.user.events/package-info.java` has `@NamedInterface("events")`. Other modules depend on the named interface, not the whole module. |
| `ApplicationEventPublisher` + `@ApplicationModuleListener` | `UserService.register()` publishes → `WelcomeEmailListener` listens. |
| Event Publication Registry (outbox) | `modulith-starter-jpa` uses the `event_publication` table. Each `@ApplicationModuleListener` run is recorded. Incomplete publications retry on restart. You do not write outbox code yourself. |
| `@ApplicationModuleTest` + `PublishedEvents` | See `UserModuleEventTest`. |
| `/actuator/modulith` | Runtime module graph, named interfaces, incomplete event publication count. |
| Documentation (PlantUML / AsciiDoc) | `ModulithStructureTest#writesDocumentation()` writes under `core/core-api/target/spring-modulith-docs/`. |
| Module-level observability | `spring-modulith-observability-core` (runtime) + `spring-modulith-observability-api` (compile, for customizers) wraps cross-module calls in Micrometer Observations. Spans look like `[<app>] <ModuleName>` with `module.key`, `module.method`, `module.invocation-type`. Event publications become `modulith_events_processed_total{module_name, event_type}`. |
| Module name in MDC | `ModuleNameMdcPropagator` (in `core-api`, next to `Application.java`) puts the current module key into MDC as `module`. Loki can filter on it. |

## What's not active (add only when needed)

| Feature | Add when | How |
|---------|----------|-----|
| Event externalization (Kafka/Rabbit/JMS) | Cross-process delivery or MSA extraction | `spring-modulith-events-kafka` (or rabbit/jms) + `@Externalized` on the event |
| `Scenario` API | Async event listener tests | From `spring-modulith-starter-test`; use `andWaitForEventOfType(...)` |
| Moments (`HourHasPassed`, etc.) | Time-based domain events | Add `spring-modulith-moments` |

Do not add these “just in case”. Each one costs startup time, complexity, and surface area.

## Agent checklist when adding or changing a module

1. Create / update `package-info.java` with `@ApplicationModule` and the smallest `allowedDependencies` set.
2. Put public events under `events/` with `@NamedInterface("events")`.
3. Prefer events over direct facade calls.
4. If persistence is needed: port in `core-domain`, adapter in `storage-*` — never JPA types in the API module.
5. Add or update a focused test (`@ApplicationModuleTest` and/or API test).
6. Run `./mvnw -pl core/core-api -Dtest=ModulithStructureTest test`, then `./mvnw verify`.

## Module dependency declaration

Every module’s `package-info.java` declares what it may depend on:

```java
@org.springframework.modulith.ApplicationModule(
        displayName = "Notification",
        allowedDependencies = { "user::events" })
package com.example.app.notification;
```

| Declaration | Meaning |
|-------------|---------|
| `{}` | No other module dependencies |
| `{ "user" }` | Whole `user` module allowed |
| `{ "user::events" }` | Only the `user` events named interface (preferred) |

`ModulithStructureTest.verifiesModuleBoundaries()` fails the build if imports go beyond this.

## Useful queries

Run in Grafana → Explore (with `local-stack` up and the app sending OTLP).

### Prometheus (PromQL)

```promql
# Event processing by module
sum by (module_name, event_type) (rate(modulith_events_processed_total[5m]))

# Calls per module span name
sum by (span_name) (rate(traces_spanmetrics_calls_total{span_name=~"\\[.*\\].*"}[5m]))

# User module latency p95
histogram_quantile(0.95,
  sum by (le, span_name) (rate(traces_spanmetrics_latency_bucket{span_name=~"\\[.*\\] User"}[5m])))
```

### Tempo (TraceQL)

```traceql
# Notification module traces
{ name =~ "\\[.*\\] Notification.*" }

# Specific business method
{ .module.method = "register" }

# Errors only
{ status = error }
```

### Loki (LogQL)

`module` is structured metadata — filter with `|`, not inside `{...}`.

```logql
{service_name="spring-boot-template"} | module="user"
{service_name="spring-boot-template"} | module="notification" |= "welcome"
{service_name="spring-boot-template"} | severity_text="ERROR"
```

## Common mistakes

| Symptom | Likely cause |
|---------|--------------|
| `Could not resolve root entity 'DefaultJpaEventPublication'` at shutdown | `@EntityScan` missing `org.springframework.modulith.events.jpa` — see `JpaConfig` |
| `ModulithStructureTest` fails after a new module | Missing `@ApplicationModule` `package-info.java`, or an import crosses a boundary |
| Listener runs but `PublishedEvents.ofType(X)` is empty | Test is not `@ApplicationModuleTest`, or the event is lost across transactions |
| Loki logs missing `module` | `ModuleNameMdcPropagator` not a `@Component`, or component scan misses its package |
| Direct call between modules “works” in IDE but CI fails | Missing / too-wide `allowedDependencies` — tighten to `module::events` when possible |
