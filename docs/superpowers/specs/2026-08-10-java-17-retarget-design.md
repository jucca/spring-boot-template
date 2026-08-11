# Design: Retarget template to Java 17 (keep Spring Boot 4)

**Date:** 2026-08-10  
**Status:** Approved (awaiting implementation plan)  
**Scope:** Toolchain + runtime config + docs only. No Spring / Modulith major downgrade.

## Goal

Run and build this Spring Boot Modulith template on **Java 17**, while keeping Spring Boot **4.0.2**, Spring Modulith **2.0.6**, Hibernate 7, and Jackson 3.

## Context

- Root `pom.xml` currently sets `java.version` / `maven.compiler.release` to **21**.
- CI (`.github/workflows/ci.yml`) and `Dockerfile` use Temurin **21**.
- Application code already uses Java 17–compatible features (records, text blocks). No `Thread.ofVirtual` / other Java 21-only APIs in source.
- `spring.threads.virtual.enabled=true` is the main Java 21–dependent runtime setting (virtual threads are final only from Java 21).
- Spring Boot 4.0 requires **at least Java 17** and supports up through Java 26 — so Boot 4 + Java 17 is a supported combination.

## Non-goals

- Downgrading Spring Boot to 3.x or Modulith to 1.x
- Changing `reference/` sample services
- Rewriting domain/API code for older language levels (unnecessary)
- Dual-compile / multi-release JAR setups

## Approach (chosen)

**Keep Boot 4 / Modulith 2; flip the toolchain to 17; disable virtual threads.**

Rejected alternatives:

- Leave virtual threads enabled → incorrect / broken on JDK 17
- Optional profile to re-enable VTs on 21+ → extra complexity for a template default

## Changes

### Build / CI / image

| Location | Change |
|---|---|
| `pom.xml` | `java.version` → `17`; `maven.compiler.release` → `17` |
| `.github/workflows/ci.yml` | Temurin `java-version: '17'`; step name “Set up JDK 17” |
| `Dockerfile` | `eclipse-temurin:17-jdk-alpine` (build), `eclipse-temurin:17-jre-alpine` (runtime) |

Leave Dockerfile `UseZGC` as-is (ZGC is available on Java 17).

### Runtime config

| Location | Change |
|---|---|
| `core/core-api/src/main/resources/application.yml` | Set `spring.threads.virtual.enabled: false` (keep the key explicit so intent is obvious in reviews) |

### Docs (claim Java 17; stop presenting VT as the default)

| Location | Change |
|---|---|
| `README.md` | Version matrix / toolchain / Lombok blurb → Java 17 |
| `AGENTS.md` | Stack line + async/VT wording → platform threads / Java 17 |
| `ARCHITECTURE.md` | “Virtual threads on by default” section → document that VTs are off on the Java 17 baseline; note they require Java 21+ if re-enabled later |
| `CLAUDE.md` | No change (does not assert Java 21) |

## Verification

```bash
./mvnw clean verify
```

Must pass on a JDK 17 toolchain (compile + tests + spotless + Modulith structure). Optional follow-up: boot the app with `local` profile after verify.

## Risks

| Risk | Mitigation |
|---|---|
| Someone re-enables VTs without upgrading JDK | Docs state Java 17 baseline; VT flag stays `false` |
| Docs/`reference/` still mention Java 21 | Update primary docs; leave `reference/` alone (out of scope) |
| No git repo in workspace | Spec is written to disk; commit when/if repo is initialized |

## Success criteria

1. Maven release/target is 17.
2. CI and Docker build images use JDK/JRE 17.
3. App does not enable virtual threads by default.
4. Docs describe Java 17 as the template baseline.
5. `./mvnw clean verify` succeeds on JDK 17.
