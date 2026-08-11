# Java 17 Retarget Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Retarget this Spring Boot 4 Modulith template to build and run on Java 17 without downgrading Spring Boot or Modulith.

**Architecture:** Keep Spring Boot 4.0.2 / Modulith 2.0.6. Change Maven `release` to 17, CI/Docker images to Temurin 17, and disable virtual threads (Java 21+). Update primary docs to match. No application Java source changes expected.

**Tech Stack:** Java 17, Spring Boot 4.0.2, Spring Modulith 2.0.6, Maven Wrapper, Temurin Docker images, GitHub Actions.

**Spec:** `docs/superpowers/specs/2026-08-10-java-17-retarget-design.md`

## Global Constraints

- Keep Spring Boot parent at `4.0.2` and Modulith at `2.0.6` — do not downgrade frameworks.
- Target language level is exactly `17` (`java.version` and `maven.compiler.release`).
- Virtual threads must be explicitly off: `spring.threads.virtual.enabled: false`.
- Do not modify `reference/` samples.
- Do not add Lombok / Spring Cloud.
- Prefer `./mvnw` over system `mvn`.
- This workspace may have no `.git` directory — skip commit steps if git is unavailable; do not `git init` unless the user asks.
- Verification must use a real JDK 17 (this host currently has 21/25 only — install Temurin/OpenJDK 17 before the final verify).

---

## File map

| File | Responsibility |
|---|---|
| `pom.xml` | Maven Java language level |
| `core/core-api/src/main/resources/application.yml` | Runtime threading mode |
| `.github/workflows/ci.yml` | CI JDK |
| `Dockerfile` | Build/runtime container JDK/JRE |
| `README.md` | Public version matrix / wording |
| `AGENTS.md` | Agent stack baseline / async wording |
| `ARCHITECTURE.md` | Threading architecture decision |

---

### Task 1: Maven toolchain → Java 17

**Files:**
- Modify: `pom.xml` (properties `java.version`, `maven.compiler.release`)

**Interfaces:**
- Consumes: none
- Produces: Maven `release=17` for all modules

- [ ] **Step 1: Confirm current properties**

Run:

```bash
grep -n 'java.version\|maven.compiler.release' /home/jukka/Desktop/spring-boot-template-main/pom.xml
```

Expected: both show `21`.

- [ ] **Step 2: Change properties to 17**

In `pom.xml`, replace:

```xml
        <java.version>21</java.version>
        <maven.compiler.release>21</maven.compiler.release>
```

with:

```xml
        <java.version>17</java.version>
        <maven.compiler.release>17</maven.compiler.release>
```

- [ ] **Step 3: Evaluate effective properties**

Run:

```bash
cd /home/jukka/Desktop/spring-boot-template-main
./mvnw -q help:evaluate -Dexpression=java.version -DforceStdout
./mvnw -q help:evaluate -Dexpression=maven.compiler.release -DforceStdout
```

Expected: each command prints `17`.

- [ ] **Step 4: Commit (if git available)**

```bash
git add pom.xml
git commit -m "$(cat <<'EOF'
build: target Java 17 language level

EOF
)"
```

Skip if not a git repository.

---

### Task 2: Disable virtual threads

**Files:**
- Modify: `core/core-api/src/main/resources/application.yml`

**Interfaces:**
- Consumes: Java 17 baseline from Task 1
- Produces: platform-thread Tomcat executor at runtime

- [ ] **Step 1: Confirm current setting**

Run:

```bash
sed -n '1,20p' /home/jukka/Desktop/spring-boot-template-main/core/core-api/src/main/resources/application.yml
```

Expected: `spring.threads.virtual.enabled: true` (or YAML equivalent).

- [ ] **Step 2: Set enabled to false**

Change the block to:

```yaml
  threads:
    virtual:
      enabled: false
```

Keep the key present (do not delete the block) so the Java 17 intent is reviewable.

- [ ] **Step 3: Confirm file content**

Run:

```bash
grep -A2 'threads:' /home/jukka/Desktop/spring-boot-template-main/core/core-api/src/main/resources/application.yml
```

Expected:

```text
  threads:
    virtual:
      enabled: false
```

- [ ] **Step 4: Commit (if git available)**

```bash
git add core/core-api/src/main/resources/application.yml
git commit -m "$(cat <<'EOF'
config: disable virtual threads for Java 17 baseline

EOF
)"
```

---

### Task 3: CI and Docker → Temurin 17

**Files:**
- Modify: `.github/workflows/ci.yml`
- Modify: `Dockerfile`

**Interfaces:**
- Consumes: Maven release 17 from Task 1
- Produces: CI and images that compile/run on JDK/JRE 17

- [ ] **Step 1: Update CI workflow**

In `.github/workflows/ci.yml`, change the setup step to:

```yaml
      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'
          cache: maven
```

- [ ] **Step 2: Update Dockerfile base images**

In `Dockerfile`, replace:

```dockerfile
FROM eclipse-temurin:21-jdk-alpine AS build
```

with:

```dockerfile
FROM eclipse-temurin:17-jdk-alpine AS build
```

and replace:

```dockerfile
FROM eclipse-temurin:21-jre-alpine
```

with:

```dockerfile
FROM eclipse-temurin:17-jre-alpine
```

Leave `ENTRYPOINT` / `-XX:+UseZGC` unchanged (ZGC exists on Java 17).

- [ ] **Step 3: Sanity-check strings**

Run:

```bash
grep -n "java-version\|JDK\|temurin:" /home/jukka/Desktop/spring-boot-template-main/.github/workflows/ci.yml /home/jukka/Desktop/spring-boot-template-main/Dockerfile
```

Expected: only `17` for JDK/JRE versions (no remaining `21` on those lines).

- [ ] **Step 4: Commit (if git available)**

```bash
git add .github/workflows/ci.yml Dockerfile
git commit -m "$(cat <<'EOF'
ci: use Temurin 17 in GitHub Actions and Docker images

EOF
)"
```

---

### Task 4: Docs → Java 17 baseline

**Files:**
- Modify: `README.md`
- Modify: `AGENTS.md`
- Modify: `ARCHITECTURE.md`

**Interfaces:**
- Consumes: decisions from Tasks 1–3
- Produces: docs that match the Java 17 + VT-off reality

- [ ] **Step 1: Update README version claims**

Replace:

```markdown
Built against Spring Boot **4.0.2** / Spring Modulith **2.0.6** / Java **21** / Maven **3.9.9**. Every version combination has been verified by running the full stack end-to-end.
```

with:

```markdown
Built against Spring Boot **4.0.2** / Spring Modulith **2.0.6** / Java **17** / Maven **3.9.9**. Every version combination has been verified by running the full stack end-to-end.
```

In the versions table, replace:

```markdown
| Java toolchain   | 21                              |
```

with:

```markdown
| Java toolchain   | 17                              |
```

Replace:

```markdown
- **Lombok** — Java 21 records cover most VO needs; add yourself if you want it
```

with:

```markdown
- **Lombok** — Java records cover most VO needs; add yourself if you want it
```

- [ ] **Step 2: Update AGENTS.md stack + async wording**

Replace:

```markdown
Spring Boot 4.0 service template. Multi-module Maven (technical isolation) + Spring Modulith (business-domain isolation). Java 21, Hibernate 7, Jackson 3. All observability via OTLP.
```

with:

```markdown
Spring Boot 4.0 service template. Multi-module Maven (technical isolation) + Spring Modulith (business-domain isolation). Java 17, Hibernate 7, Jackson 3. All observability via OTLP.
```

Replace:

```markdown
`@Async`, `CompletableFuture`, scheduled tasks, virtual-thread executors all preserve MDC + traceId + spanId + `module` automatically. Wiring lives in `AsyncContextPropagationConfig` (support/observability).
```

with:

```markdown
`@Async`, `CompletableFuture`, scheduled tasks, and the application task executor all preserve MDC + traceId + spanId + `module` automatically. Wiring lives in `AsyncContextPropagationConfig` (support/observability). Virtual threads stay disabled on the Java 17 baseline (`spring.threads.virtual.enabled=false`); re-enable only on Java 21+.
```

- [ ] **Step 3: Rewrite ARCHITECTURE.md threading section**

Replace the entire `## Virtual threads on by default` section with:

```markdown
## Threading: platform threads on Java 17

`spring.threads.virtual.enabled=false` is set globally. This template baselines on **Java 17**, where virtual threads are not available as a production feature.

If you later move the toolchain to Java 21+ and flip the flag to `true`, watch for two pitfalls:

1. **Synchronized blocks pin carriers** — replace `synchronized` with `ReentrantLock` in hot paths.
2. **Connection pools** — Hikari sized for OS threads (default 10) becomes too small under virtual-thread concurrency. Raise `spring.datasource.hikari.maximum-pool-size` or gate DB work with a semaphore.
```

- [ ] **Step 4: Confirm no primary-doc Java 21 claims remain**

Run:

```bash
rg -n 'Java 21|java\.version.|toolchain.*21|virtual\.enabled=true|Virtual threads on by default' \
  /home/jukka/Desktop/spring-boot-template-main/README.md \
  /home/jukka/Desktop/spring-boot-template-main/AGENTS.md \
  /home/jukka/Desktop/spring-boot-template-main/ARCHITECTURE.md \
  /home/jukka/Desktop/spring-boot-template-main/pom.xml \
  /home/jukka/Desktop/spring-boot-template-main/Dockerfile \
  /home/jukka/Desktop/spring-boot-template-main/.github/workflows/ci.yml \
  /home/jukka/Desktop/spring-boot-template-main/core/core-api/src/main/resources/application.yml
```

Expected: no matches (ignore `reference/` and `docs/superpowers/` if they appear elsewhere). Mentions of “Java 21+” as a future opt-in in `AGENTS.md` / `ARCHITECTURE.md` are allowed.

- [ ] **Step 5: Commit (if git available)**

```bash
git add README.md AGENTS.md ARCHITECTURE.md
git commit -m "$(cat <<'EOF'
docs: document Java 17 baseline and platform threads

EOF
)"
```

---

### Task 5: Install JDK 17 (if missing) and verify

**Files:**
- None (verification only)

**Interfaces:**
- Consumes: all prior tasks
- Produces: evidence that `./mvnw clean verify` passes on JDK 17

- [ ] **Step 1: Ensure JDK 17 is installed**

Run:

```bash
ls /usr/lib/jvm | grep -E '17|jdk-17' || true
```

If missing, install (Ubuntu/Debian):

```bash
sudo apt-get update && sudo apt-get install -y openjdk-17-jdk
```

Or Temurin via your preferred method. Then:

```bash
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
java -version
```

Expected: `openjdk version "17..."` (path may vary; use the actual 17 home from `ls /usr/lib/jvm`).

- [ ] **Step 2: Full verify on JDK 17**

Run:

```bash
cd /home/jukka/Desktop/spring-boot-template-main
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
./mvnw clean verify
```

Expected: `BUILD SUCCESS` (Spotless + tests + Modulith structure). If Spotless fails on formatting only:

```bash
./mvnw spotless:apply
./mvnw clean verify
```

- [ ] **Step 3: Confirm compiler target in a module**

Run:

```bash
javap -verbose -classpath core/core-domain/target/classes com.example.domain.user.UserId | grep 'major version'
```

Expected: `major version: 61` (Java 17 bytecode).

- [ ] **Step 4: Final commit if verify produced formatting fixes (if git available)**

```bash
git status
# only if spotless changed files:
git add -u
git commit -m "$(cat <<'EOF'
chore: apply spotless after Java 17 retarget

EOF
)"
```

---

## Spec coverage checklist

| Spec requirement | Task |
|---|---|
| `pom.xml` java 17 | Task 1 |
| CI Temurin 17 | Task 3 |
| Dockerfile Temurin 17 | Task 3 |
| `spring.threads.virtual.enabled: false` | Task 2 |
| README / AGENTS / ARCHITECTURE updates | Task 4 |
| Leave `CLAUDE.md` / `reference/` alone | Task 4 (explicit non-touch) |
| `./mvnw clean verify` on JDK 17 | Task 5 |
| Keep Boot 4.0.2 / Modulith 2.0.6 | Global Constraints |

## Plan self-review

1. **Spec coverage:** All success criteria mapped to tasks above.
2. **Placeholders:** None — exact strings and commands included.
3. **Consistency:** VT flag is `false` everywhere; docs say Java 17; future VT notes say Java 21+ only.
