# spring-boot-template

Base Spring Boot service for new development work. Use this repository as the starting point for backend services.

## What this project provides

| Area | What you get |
|------|----------------|
| Runtime | Spring Boot 4.1.0, Java 17, Maven Wrapper 3.9.9 |
| Structure | Multi-module Maven (technical layers) + Spring Modulith 2.1.0 (business modules) |
| Domain sample | User registration API (`/api/v1/users`) |
| Persistence | JPA/Hibernate 7 + Flyway; Redis cache adapter |
| HTTP clients | `@HttpExchange` + `RestClient` (no Feign) |
| Security | JWT resource-server on `dev` / `stg` / `prod`; open on `local` |
| API docs | Springdoc OpenAPI / Swagger UI |
| Observability | OTLP → Grafana, Tempo, Loki, Prometheus (via `local-stack`) |
| Quality gates | Spotless, Modulith structure test, GitHub Actions CI, Jenkinsfile (Trivy, Sonar, Nexus) |

## Versions

| Component | Version |
|-----------|---------|
| Java | 17 |
| Spring Boot | 4.1.0 |
| Spring Modulith | 2.1.0 |
| Spring Framework | 7.0.3 |
| Hibernate ORM | 7.2.1 |
| Jackson | 3.x (`tools.jackson.*`) |
| Tomcat | 11.0.15 |
| Maven | 3.9.9 (wrapper — use `./mvnw` or `.\mvnw.cmd` on Windows) |

## Prerequisites

- JDK 17
- Docker (for Redis and the local observability stack)
- Optional: JWT issuer URL when you use any profile other than `local`

On Ubuntu, if `docker compose` is missing:

```bash
sudo apt install docker-compose-v2
```

If you see permission denied on `/var/run/docker.sock`, join the `docker` group, then re-login (or run `newgrp docker`).

Windows (PowerShell or WSL2): see [docs/WINDOWS.md](./docs/WINDOWS.md) for an equal-weight setup guide. On native Windows use `.\mvnw.cmd` instead of `./mvnw`.

## How to run locally

```bash
# 1. Start Redis + Grafana / Tempo / Loki / Prometheus / Alertmanager
docker compose -f local-stack/docker-compose.yml up -d

# Stop the stack when needed
docker compose -f local-stack/docker-compose.yml down --remove-orphans

# 2. Build and test
./mvnw verify

# 3. Start the application (default profile: local → H2 + Redis + OTLP to local-stack)
./mvnw -pl core/core-api -am spring-boot:run
```

After start:

| Resource | URL / port |
|----------|------------|
| Application | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui/index.html |
| Redis | localhost:6379 (password `localdev`) |
| Grafana | http://localhost:3000 (anonymous admin) |

### Run as a container

```bash
docker build -t spring-boot-template:local .
docker run --rm -p 8080:8080 \
  -e JWT_ISSUER_URI=https://<tenant>.auth0.com/ \
  -e DB_URL=jdbc:postgresql://host.docker.internal:5432/app \
  -e DB_USER=app -e DB_PASSWORD=secret \
  -e REDIS_HOST=host.docker.internal -e REDIS_PASSWORD=localdev \
  spring-boot-template:local
```

The image defaults to `prod` (fail-closed without `JWT_ISSUER_URI`).
## Project layout

```
spring-boot-template/
├── pom.xml                 # parent POM (versions, Spotless, Nexus, Sonar)
├── Jenkinsfile             # Trivy + SonarQube + Nexus deploy
├── settings.xml.example    # Nexus credentials template
├── core/
│   ├── core-domain/        # pure Java domain + ports (no Spring)
│   └── core-api/           # bootable app + Modulith business packages
├── clients/
│   └── client-http/        # outbound HTTP (@HttpExchange)
├── storage/
│   ├── storage-jpa/        # JPA + Flyway migrations
│   └── storage-redis/      # Redis adapters
├── support/
│   ├── observability/      # OTel, logging, async context
│   └── security/           # Spring Security config
├── tests/
│   └── api-docs/           # shared OpenAPI / REST Docs helpers
└── local-stack/            # docker-compose for local Redis + observability
```

Only `core/core-api` is bootable. Other modules are library JARs loaded through Spring Boot auto-configuration.

## Module dependency rules

These rules are enforced by the Maven reactor and `ModulithStructureTest`. Breaking them fails the build.

```
core-api  → core-domain, clients/*, storage/*, support/*
storage/*, clients/*, support/*  → core-domain only
core-domain  → nothing (no Spring / Jakarta)
```

- Do not import `com.example.app.*` from storage, clients, or support modules.
- Ports (interfaces) live in `core-domain` under `com.example.domain.<name>.port`.
- Adapters implement those ports in `storage-*` or `clients-*`.
- Do not expose JPA `@Entity` types outside `storage-jpa`.

More detail: [AGENTS.md](./AGENTS.md), [ARCHITECTURE.md](./ARCHITECTURE.md), [docs/MODULITH.md](./docs/MODULITH.md).

## Spring profiles

| Profile | Use for | Config |
|---------|---------|--------|
| `local` | Laptop / offline work (H2 + Redis from local-stack) | `application-local.yml` |
| `dev` | Shared development environment | `application-dev.yml` |
| `stg` | Staging | `application-stg.yml` |
| `prod` | Production | `application-prod.yml` |

```bash
export SPRING_PROFILES_ACTIVE=dev
```

Default is `local` for laptop DX. Docker images default to `prod`. Combining `local` with `dev`/`stg`/`prod` refuses to start without a JWT issuer.

`local` does not require JWT. For `dev`, `stg`, and `prod` you must set a JWT issuer or the app refuses to start:

```bash
export JWT_ISSUER_URI=https://<tenant>.auth0.com/
# or Keycloak:
# export JWT_ISSUER_URI=http://localhost:8081/realms/<realm>
export SPRING_PROFILES_ACTIVE=dev
export REDIS_PASSWORD=...
```
## Common Maven commands

```bash
./mvnw verify                                              # full gate: compile, tests, Spotless, Modulith
./mvnw test                                                # all tests (Testcontainers smoke if Docker is up)
./mvnw -Dgroups=unit test                                  # fast unit tests only
./mvnw -pl core/core-api -Dtest=ModulithStructureTest test
./mvnw -pl core/core-api -Dtest=PostgresRedisSmokeTest test
./mvnw spotless:apply                                      # fix formatting
./mvnw -pl core/core-api -am spring-boot:run
```

Before you push or open a PR, run `./mvnw verify`.

## How to add a business module

1. Create package `core/core-api/src/main/java/com/example/app/<name>/`.
2. Add `package-info.java` with `@ApplicationModule`.
3. Expose a public `*Facade` interface; keep the service and controller package-private.
4. Cross-module communication: prefer domain events. Direct facade calls need an entry in `allowedDependencies`.
5. For persistence: define a port in `core-domain`, implement the adapter in `storage-jpa`, add a Flyway script under `storage/storage-jpa/src/main/resources/db/migration/`.

Follow the existing `user` package as the pattern.

## How to add a storage or client module

Example for a new Kafka client:

1. Create `clients/client-kafka/` (or `storage/storage-kafka/`) with its own `pom.xml`.
2. Register the module in `clients/pom.xml` or `storage/pom.xml`.
3. Depend on `core-domain` (and the needed Spring starters).
4. Add the dependency in `core/core-api/pom.xml`.
5. Register auto-configuration via `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`.

## Observability

Local stack:

```bash
docker compose -f local-stack/docker-compose.yml up -d
```

| Item | Detail |
|------|--------|
| OTLP endpoint | `http://localhost:4318` (override with `OTEL_EXPORTER_OTLP_ENDPOINT`) |
| Grafana | http://localhost:3000 — dashboards for API RED, JVM, HikariCP, logs |
| Alerts | Set `SLACK_WEBHOOK_URL` or `ALERT_WEBHOOK_URL` in `local-stack/.env` |
| Logs | Text format on `local`; JSON on `dev` / `stg` / `prod` |
| Custom spans | `@io.micrometer.observation.annotation.Observed` on methods |

Full local-stack notes: [local-stack/README.md](./local-stack/README.md).

Spring Boot 4 OTLP property names (tracing/logging under `management.opentelemetry.*`; metrics under `management.otlp.*`):

```yaml
management:
  otlp:
    metrics:
      export:
        url: http://localhost:4318/v1/metrics
  opentelemetry:
    tracing:
      export:
        otlp:
          endpoint: http://localhost:4318/v1/traces
    logging:
      export:
        otlp:
          endpoint: http://localhost:4318/v1/logs
```

## Sample API checks (local profile)

```bash
# Liveness
curl localhost:8080/actuator/health/liveness

# Create user → 201
curl -X POST localhost:8080/api/v1/users \
  -H 'Content-Type: application/json' \
  -d '{"email":"foo@example.com","displayName":"Foo"}'

# Invalid email → 400 USER_INVALID_EMAIL
curl -X POST localhost:8080/api/v1/users \
  -H 'Content-Type: application/json' \
  -d '{"email":"not-an-email","displayName":"X"}'

# Blank display name → 400 VALIDATION_FAILED
curl -X POST localhost:8080/api/v1/users \
  -H 'Content-Type: application/json' \
  -d '{"email":"ok@example.com","displayName":" "}'

# Duplicate email → 409 USER_EMAIL_ALREADY_REGISTERED
curl -X POST localhost:8080/api/v1/users \
  -H 'Content-Type: application/json' \
  -d '{"email":"foo@example.com","displayName":"Foo"}'

# Unknown id → 404 USER_NOT_FOUND
curl localhost:8080/api/v1/users/00000000-0000-0000-0000-000000000000
```

## Not included (by design)

- Spring Cloud OpenFeign — use `@HttpExchange` + `RestClient`
- Lombok — use Java records for DTOs and value objects
- Actuator endpoints `loggers`, `env`, `beans` in production exposure
- Kotlin

## Coding conventions (short)

Full rules for humans and AI tools: [AGENTS.md](./AGENTS.md).

- Constructor injection only (no field `@Autowired`)
- No Lombok
- Prefer `record` for data; `final` class for behaviour
- Package-private by default; `public` only when needed
- No business logic in controllers
- Domain errors: subtypes of `DomainException`
- Format with Spotless: `./mvnw spotless:apply`

## Troubleshooting

| Problem | What to do |
|---------|------------|
| `/actuator/health` DOWN / Redis connection refused | Start local-stack first |
| `docker.sock` permission denied | `newgrp docker`, or re-login after joining the `docker` group |
| App fails to start on `dev`/`stg`/`prod` | Set `JWT_ISSUER_URI` |
| Format / import order failures in CI | Run `./mvnw spotless:apply` and commit |
| Spotless fails on Windows after clone | See [docs/WINDOWS.md](./docs/WINDOWS.md) (line endings); run `git add --renormalize .` if needed |
| `spring-boot:run` terminal looks “stuck” | Normal — Maven stays attached while the JVM runs |

## Further reading

| Document | Contents |
|----------|----------|
| [AGENTS.md](./AGENTS.md) | Enforced project rules and recipes |
| [ARCHITECTURE.md](./ARCHITECTURE.md) | Why the module layout is shaped this way |
| [docs/MODULITH.md](./docs/MODULITH.md) | Modulith events, outbox, module boundaries |
| [docs/NEXUS.md](./docs/NEXUS.md) | Nexus publish settings |
| [local-stack/README.md](./local-stack/README.md) | Local Redis and observability stack |
| [docs/WINDOWS.md](./docs/WINDOWS.md) | Windows PowerShell + WSL2 setup |
