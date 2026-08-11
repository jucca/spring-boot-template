# Agent guide for `spring-boot-template`

Compact rules for AI coding agents and developers. Read this before changing code.

Deeper docs: `ARCHITECTURE.md`, `docs/MODULITH.md`, `docs/NEXUS.md`, `local-stack/README.md`, `README.md`.

## Stack baseline

Spring Boot **4.0.2**, Spring Modulith **2.0.6**, **Java 17**, Hibernate 7, Jackson 3 (`tools.jackson.*`). Observability via OTLP.

Single bootable module: `core/core-api`. Every other module is a library JAR registered via `META-INF/spring/...AutoConfiguration.imports`.

Virtual threads are **off** (`spring.threads.virtual.enabled=false`). Do not enable them unless the toolchain moves to Java 21+.

## Before you change anything

1. Find the nearest existing example and mirror it (usually `user` domain or `storage-jpa`).
2. Prefer a new package inside an existing Maven module over a new top-level module.
3. Do not add Lombok, Spring Cloud, or Feign.
4. Do not downgrade Spring Boot, Modulith, Hibernate, or Java without an explicit user request.
5. Do not edit or suppress `ModulithStructureTest` — fix the boundary violation.
6. Finish with `./mvnw verify` before claiming done.

## Invariants (build fails if broken)

1. `core-domain` has zero Spring/Jakarta dependencies. Pure Java.
2. Storage / clients / support modules never import from `core-api`.
3. Types that cross module boundaries come from `core-domain`. Never expose a JPA `@Entity` outside `storage-jpa`.
4. `ModulithStructureTest` passes.
5. `./mvnw verify` is the gate (compile + tests + Spotless + Modulith verification).

## Where things live

```
core/core-domain/    pure domain types + value objects + domain exceptions + PORT INTERFACES
core/core-api/       @SpringBootApplication + Modulith business packages
clients/client-*/    outbound HTTP/queue clients (@HttpExchange, KafkaTemplate, ...)
storage/storage-*/   persistence adapters (JPA, Redis, ...)
support/*/           cross-cutting: observability, security
tests/api-docs/      shared test / OpenAPI helpers
local-stack/         docker-compose: Redis + Grafana/Tempo/Loki/Prometheus/Alertmanager
```

## Recipes

### New business domain (Modulith module)

```
core/core-api/.../com/example/app/<name>/
├── <Name>Facade.java          public interface — the entire public API
├── <Name>Service.java         package-private impl (no `public` on class)
├── <Name>Controller.java      package-private @RestController
├── <Name>NotFoundException.java
├── package-info.java          @ApplicationModule(displayName="<Name>", allowedDependencies = { ... })
├── events/                    public event records, exposed via @NamedInterface("events")
│   └── package-info.java      @NamedInterface("events")
└── internal/                  auto-internal (Modulith hides sub-packages)
```

Other modules talk to this one **only through events**. Direct facade-to-facade calls need an explicit entry in `allowedDependencies`.

### New storage adapter

1. Create `storage/storage-<tech>/`.
2. `pom.xml`: parent `storage`, depend on `core-domain`.
3. Add `<module>storage-<tech></module>` in `storage/pom.xml`.
4. `@AutoConfiguration` + `@ComponentScan("com.example.storage.<tech>")`.
5. Register in `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`.
6. Adapter implements a port from `core-domain`. Never expose persistence types upward.
7. Add the dependency in `core/core-api/pom.xml`.

### New alert / dashboard

- Alert: `local-stack/prometheus/alerts.yml` (include a `dashboard` annotation).
- Dashboard: JSON under `local-stack/grafana/dashboards/` (auto-loaded ≤10s).
- Loki log alerts: `local-stack/loki/rules/fake/spring-boot-template.yml` (polled every 1m).

### New Flyway migration

`storage/storage-jpa/src/main/resources/db/migration/V<N>__<description>.sql`

Strict-incrementing `N`, one change per file, never edit an already-applied migration.

## Code style — required

- Constructor injection only. No `@Autowired` / `@Value` on fields.
- `record` for DTOs, requests, responses, value objects.
- `final` classes by default.
- Package-private by default. `public` is deliberate.
- Domain invariants live on the domain object, not in a service procedure.
- Business errors: subtype of `DomainException`. `GlobalExceptionHandler` maps them to HTTP status.

## Code style — forbidden

- No Lombok.
- No field injection.
- No `static` for non-utility methods.
- No business logic in controllers.
- No JPA `@Entity` outside `storage-jpa`.
- No catching `Exception` / `Throwable` (use specific types; global advice in `GlobalExceptionHandler`).
- No `Util` / `Helper` / `Manager` class names.
- No `@SpringBootApplication` outside `core-api`.
- No comments that restate the code. Comment only for non-obvious *why*, external workarounds, or invariants the compiler cannot express.

## Async context propagation

`@Async`, `CompletableFuture`, scheduled tasks, and the application task executor preserve MDC + `traceId` + `spanId` + `module` automatically. Wiring: `AsyncContextPropagationConfig` in `support/observability`.

```java
@Async
void sendNotification(UserId id) {
    log.info("sending");   // same traceId/spanId/module as the caller
}
```

Raw `Executors.newFixedThreadPool(...)` is **not** auto-decorated. Wrap with `ContextPropagatingTaskDecorator` or use `applicationTaskExecutor`.

## Observability

- Custom span: `@io.micrometer.observation.annotation.Observed` (`ObservedAspect` is auto-wired).
- Structured log K/V: `log.atInfo().addKeyValue("userId", id).log("registered")`. Do not string-concat IDs into messages.
- Custom counter/timer: inject `MeterRegistry`. Name pattern: `<domain>.<action>.<outcome>`.
- Cross-module signaling: `ApplicationEventPublisher.publishEvent` when an event is enough.

Never: `System.out.println`, `e.printStackTrace()`. Always logger. Always `throw new XxxException(msg, cause)`.

## Modulith — short version

- Sub-packages under `com.example.app` are modules. Boundaries enforced by `ModulithStructureTest`.
- Events go to the `event_publication` outbox table. Incomplete listeners retry on restart.
- `/actuator/modulith` shows the module graph and incomplete-publication count.
- Cross-module calls become Tempo spans `[<app>] <Module>` and set MDC `module` (Loki can filter on it).

Full reference: `docs/MODULITH.md`.

## Testing — which type to use

| Type | When | Notes |
|------|------|-------|
| Unit `@Tag("unit")` | Pure domain / logic | No Spring. `./mvnw -Dgroups=unit test` |
| Slice (`@WebMvcTest`, `@DataJpaTest`) | Narrow framework slice | Use sparingly |
| `@SpringBootTest` | End-to-end behaviour | Controller → service → adapter → H2 |
| `PostgresRedisSmokeTest` | Real Postgres + Redis | Needs Docker |
| `@ApplicationModuleTest` + `PublishedEvents` | Module events | See `UserModuleEventTest` |
| `ModulithStructureTest` | Boundary check | Do not weaken it |

If a test needs `@MockBean` on a Spring bean, you probably need a port in `core-domain` instead of a mock.

## Decision short-list (prefer left)

| Prefer | Avoid |
|--------|-------|
| `record` | class with getters |
| Facade interface + package-private impl | public class everywhere |
| constructor injection | field injection |
| composition | inheritance |
| event-driven cross-module | direct facade-to-facade call |
| `core-domain` port + adapter | framework call from business code |
| failing test that asserts behaviour | mock that only asserts a call |
| rename for clarity | comment that explains the name |

## Verify before claiming done

```bash
./mvnw clean verify
docker compose -f local-stack/docker-compose.yml up -d
./mvnw -pl core/core-api -am spring-boot:run
./mvnw spotless:apply   # if Spotless failed
```

On native Windows PowerShell, use `.\mvnw.cmd` in place of `./mvnw`. Full Windows / WSL2 setup: [docs/WINDOWS.md](./docs/WINDOWS.md).

CI runs `./mvnw verify`. Jenkins adds Trivy, SonarQube, Nexus. For alerts/dashboards: start `local-stack`, generate traffic, check Grafana — green build alone is not enough.

## Lint / format / hooks

- Spotless + import order run in `verify`. Fix: `./mvnw spotless:apply`.
- Pre-commit: `git config core.hookspath .githooks` (runs `spotless:check`).
- The pre-commit hook is bash (Git Bash or WSL). On native PowerShell, run `.\mvnw.cmd spotless:check` or `.\mvnw.cmd spotless:apply` manually.
- CI: `.github/workflows/ci.yml`.
- Jenkins: `Jenkinsfile`.
- Dependabot: `.github/dependabot.yml`.
- Nexus: `docs/NEXUS.md` + `settings.xml.example`.

## Things that look wrong but are intentional

- `core-domain` has no Spring deps — use a port.
- `JpaConfig` `@EntityScan` includes `org.springframework.modulith.events.jpa` — required for outbox shutdown.
- `storage-redis` Mac-only Netty DNS native dependency — silences a Mac warning; Linux ignores it.
- Shared versions live in the root `pom.xml`, not per-module POMs.
- `local` profile has no JWT. `dev` / `stg` / `prod` need `JWT_ISSUER_URI` or the app fails closed at startup.

## Where to find things

| Topic | File |
|-------|------|
| Architecture decisions | `ARCHITECTURE.md` |
| Modulith deep dive | `docs/MODULITH.md` |
| Nexus publish | `docs/NEXUS.md` |
| Local Redis + observability | `local-stack/README.md` |
| Human usage / runbook | `README.md` |
| Alerts | `local-stack/prometheus/alerts.yml` |
| Dashboards | `local-stack/grafana/dashboards/` |
