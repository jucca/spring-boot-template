# Architecture Decisions

## Why hybrid (multi-module + Modulith)?

Pure multi-module forces a Maven module per business domain — high friction when domains are small or unstable. Pure Modulith puts everything (JPA, web, business logic) in one module — easy to accidentally couple a domain to Redis.

This project splits **technical** concerns (Maven modules) from **business** concerns (Modulith packages):

- Maven modules carry hard, compile-time boundaries. Storage code cannot import application code; the build fails.
- Modulith packages inside `core-api` carry softer boundaries verified by tests. Adding a new domain is a directory, not a parent POM edit.

## Hexagonal lite

Ports (interfaces) live in `core-domain` under `com.example.domain.<bc>.port`. Adapters (implementations) live in `storage-jpa`, `clients/client-http`, etc.

`core-domain` has zero Spring or persistence dependencies — it compiles in isolation, so the domain model stays framework-free and unit-testable in milliseconds.

## Why `core-api` is the single bootable module

A multi-module project where every module is `@SpringBootApplication`-able is hard to operate. One bootable module, one classpath, one set of auto-configurations. All other modules ship as **library JARs** with `@AutoConfiguration` and a `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` file — Spring Boot picks them up automatically.

## Why Sentry-OTel-agentless instead of the Java Agent

The Sentry OTel agent rewrites bytecode at startup and can conflict with Spring Boot 4's own OTel starter. The `agentless` variant lets Sentry consume the spans/logs that `spring-boot-starter-opentelemetry` already produces, with no java agent and no startup bytecode rewriting.

If you later need wider library coverage (for example AWS SDK or OkHttp), prefer individual `opentelemetry-instrumentation-*` libraries over re-enabling the agent.

## Why `RepositoriesMode.FAIL_ON_PROJECT_REPOS`

Repository and deploy URLs live in the root `pom.xml` (Maven Central by default; Nexus via `-Pnexus`). That prevents per-module repo drift — a common cause of “works locally, fails in CI”.

## Threading: platform threads on Java 17

Baseline toolchain is **Java 17**. `spring.threads.virtual.enabled=false` is set in `application.yml`.

Virtual threads need Java 21+. Do not flip the flag to `true` while staying on Java 17.

If you later move to Java 21+ and enable virtual threads, watch for:

1. **Synchronized blocks pin carriers** — prefer `ReentrantLock` on hot paths.
2. **Connection pools** — Hikari sized for OS threads (default 10) is often too small under virtual-thread load. Raise `spring.datasource.hikari.maximum-pool-size` or gate DB work with a semaphore.

## Profiles: 4, not 5

Some reference setups use five profiles (`local` / `local-dev` / `dev` / `staging` / `live`). This project uses four: `local`, `dev`, `stg`, `prod`.

`local-dev` (local code against remote shared infra) is not worth a dedicated profile here — a local env file that points the `local` or `dev` config at remote endpoints does the same job with less config drift.
