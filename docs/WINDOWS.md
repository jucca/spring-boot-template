# Windows development guide

This guide covers **two equal paths** for developing on Windows:

1. **Native Windows (PowerShell)** — run everything from PowerShell using `mvnw.cmd` and Docker Desktop.
2. **WSL2 (Ubuntu)** — run inside a Linux distro using `./mvnw`, matching the main [README](../README.md).

Both paths reach the same outcome: start local-stack, verify the build, run the app on the `local` profile, and use Swagger / Grafana.

## Prerequisites

| Requirement | Native PowerShell | WSL2 (Ubuntu) |
|-------------|-------------------|---------------|
| **JDK 17** | [Eclipse Temurin](https://adoptium.net/) or Oracle JDK 17; `java -version` should show 17 | `sudo apt install openjdk-17-jdk` |
| **Docker** | [Docker Desktop for Windows](https://docs.docker.com/desktop/setup/install/windows-install/) with WSL2 backend enabled | Docker Desktop with WSL integration **or** Docker Engine inside WSL |
| **Git** | [Git for Windows](https://git-scm.com/download/win) (includes Git Bash) | `sudo apt install git` |

Optional for non-`local` profiles: a JWT issuer URL (`JWT_ISSUER_URI`).

---

## IDE and filesystem: pick one side

When developing on Windows, **do not mix** a Windows IDE opening `/mnt/c/...` or Windows paths with builds in WSL (or the reverse). That causes path confusion, slow I/O, and CRLF/Spotless failures.

Pick one approach and stick to it:

- **WSL workflow:** Clone under `~/...` in WSL and open that folder via **WSL remote** / **Open Folder in WSL** in VS Code or Cursor.
- **Native Windows workflow:** Clone on the Windows filesystem and use PowerShell with `.\mvnw.cmd` throughout.

---

## Native Windows (PowerShell)

Use this path when you work directly in PowerShell without entering WSL.

### Clone the repository

Clone your fork or the template repository, then `cd` into it:

```powershell
git clone <repo-url> spring-boot-template
cd spring-boot-template
```

### Start and stop local-stack

From the repository root:

```powershell
# Start Redis + Grafana / Tempo / Loki / Prometheus / Alertmanager
docker compose -f local-stack/docker-compose.yml up -d

# Stop services, keep data volumes
docker compose -f local-stack/docker-compose.yml down

# Stop services and delete volumes (clears Redis data)
docker compose -f local-stack/docker-compose.yml down -v
```

Ensure Docker Desktop is running before these commands.

### Build and run

```powershell
# Full gate: compile, tests, Spotless, Modulith
.\mvnw.cmd verify

# Start the application (default profile: local → H2 + Redis + OTLP)
.\mvnw.cmd -pl core/core-api -am spring-boot:run
```

Before you push or open a PR, run `.\mvnw.cmd verify`.

### Environment variables

PowerShell uses `$env:` instead of `export`:

```powershell
$env:SPRING_PROFILES_ACTIVE = "dev"
$env:JWT_ISSUER_URI = "https://<tenant>.auth0.com/"
$env:REDIS_PASSWORD = "localdev"
```

Default profile is `local` (no JWT required). For `dev`, `stg`, or `prod` you must set `JWT_ISSUER_URI` or the app refuses to start.

### URLs and ports

| Resource | URL / port |
|----------|------------|
| Application | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui/index.html |
| Redis | localhost:6379 (password `localdev`) |
| Grafana | http://localhost:3000 (anonymous admin) |
| Prometheus | http://localhost:9090 |
| Tempo | http://localhost:3200 |
| Loki | http://localhost:3100 |
| Alertmanager | http://localhost:9093 |
| OTel Collector | localhost:4317 (gRPC), 4318 (HTTP) |

More detail: [local-stack/README.md](../local-stack/README.md).

### Sample API checks

Using `curl.exe` (bundled with Windows 10+):

```powershell
# Liveness
curl.exe localhost:8080/actuator/health/liveness

# Create user → 201
curl.exe -X POST localhost:8080/api/v1/users `
  -H "Content-Type: application/json" `
  -d "{\"email\":\"foo@example.com\",\"displayName\":\"Foo\"}"
```

Using PowerShell native cmdlets:

```powershell
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/v1/users `
  -ContentType "application/json" `
  -Body '{"email":"foo@example.com","displayName":"Foo"}'
```

### Run as a container

Docker Desktop on Windows supports `host.docker.internal` for reaching services on the host:

```powershell
docker build -t spring-boot-template:local .
docker run --rm -p 8080:8080 `
  -e JWT_ISSUER_URI=https://<tenant>.auth0.com/ `
  -e DB_URL=jdbc:postgresql://host.docker.internal:5432/app `
  -e DB_USER=app -e DB_PASSWORD=secret `
  -e REDIS_HOST=host.docker.internal -e REDIS_PASSWORD=localdev `
  spring-boot-template:local
```

The image defaults to `prod` (fail-closed without `JWT_ISSUER_URI`).

---

## WSL2 (Ubuntu)

Use this path when you prefer a Linux shell inside Windows. Commands match the main [README](../README.md).

### Install WSL2 and Ubuntu

From an elevated PowerShell prompt:

```powershell
wsl --install -d Ubuntu
```

Restart if prompted, then open **Ubuntu** from the Start menu.

### Clone under the Linux filesystem

**Prefer `~/...` over `/mnt/c/...`.** Cloning on the Windows drive (`/mnt/c/Users/...`) is much slower for Maven and Testcontainers because of cross-filesystem I/O.

Clone your fork or the template repository under the Linux filesystem, then `cd` into it:

```bash
cd ~
git clone <repo-url> spring-boot-template
cd spring-boot-template
```

### Docker in WSL2

Choose one:

- **Docker Desktop (recommended):** Install Docker Desktop on Windows, enable **Settings → Resources → WSL integration** for your Ubuntu distro, then use `docker compose` inside WSL.
- **Docker Engine in WSL:** Install Docker Engine directly in Ubuntu (`sudo apt install docker.io docker-compose-v2`). Add your user to the `docker` group and re-login: `sudo usermod -aG docker $USER`.

If you see permission denied on `/var/run/docker.sock`, run `newgrp docker` or re-login after joining the `docker` group.

### Start and stop local-stack

```bash
docker compose -f local-stack/docker-compose.yml up -d

docker compose -f local-stack/docker-compose.yml down

docker compose -f local-stack/docker-compose.yml down -v
```

### Build and run

```bash
./mvnw verify

./mvnw -pl core/core-api -am spring-boot:run
```

Before you push or open a PR, run `./mvnw verify`.

### Environment variables

```bash
export SPRING_PROFILES_ACTIVE=dev
export JWT_ISSUER_URI=https://<tenant>.auth0.com/
export REDIS_PASSWORD=localdev
```

### Sample API checks

```bash
curl localhost:8080/actuator/health/liveness

curl -X POST localhost:8080/api/v1/users \
  -H 'Content-Type: application/json' \
  -d '{"email":"foo@example.com","displayName":"Foo"}'
```

URLs and ports are the same as in the native Windows table above.

### Run as a container

Docker Desktop on Windows supports `host.docker.internal` from WSL for reaching services on the host:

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

---

## Pre-commit hook

The repository ships a bash pre-commit hook (`.githooks/pre-commit`) that runs Spotless. Enable it from **Git Bash or WSL**, not native PowerShell:

```bash
git config core.hookspath .githooks
```

If the hook reports formatting violations, fix and re-commit:

| Shell | Command |
|-------|---------|
| Git Bash / WSL | `./mvnw spotless:apply` |
| Native PowerShell | `.\mvnw.cmd spotless:apply` |

Native PowerShell cannot run the hook directly because it is a bash script. Use Git Bash or WSL to enable hooks; use PowerShell only for manual format fixes.

---

## Line endings

The repository includes `.gitattributes` that enforce **LF** for source files (`*.java`, `*.xml`, `*.yml`, `*.md`, etc.) and **CRLF** for Windows scripts (`*.cmd`, `*.bat`, `mvnw.cmd`). Fresh clones should get correct line endings automatically.

If Spotless fails immediately after clone with unexpected CRLF violations (common on older Git configs or repos cloned before `.gitattributes` was added):

```bash
git add --renormalize .
git commit -m "Normalize line endings per .gitattributes"
```

Then run `./mvnw spotless:apply` (WSL/Git Bash) or `.\mvnw.cmd spotless:apply` (PowerShell) if needed.

Configure Git for Windows to avoid surprises:

```powershell
git config core.autocrlf input
```

---

## Troubleshooting

| Problem | What to do |
|---------|------------|
| Mixed Windows IDE + WSL build (or vice versa) | Pick one filesystem — see [IDE and filesystem: pick one side](#ide-and-filesystem-pick-one-side); clone under `~/...` and open via WSL remote, or stay fully on native Windows |
| `/actuator/health` DOWN / Redis connection refused | Start local-stack first: `docker compose -f local-stack/docker-compose.yml up -d` |
| `error during connect` / Docker commands fail | Start **Docker Desktop** and wait until it reports running; on WSL, confirm WSL integration is enabled for your distro |
| Spotless / format failures after clone | Line endings — see [Line endings](#line-endings); run `.\mvnw.cmd spotless:apply` or `./mvnw spotless:apply` |
| App fails to start on `dev` / `stg` / `prod` | Set `JWT_ISSUER_URI` (`$env:JWT_ISSUER_URI` in PowerShell, `export JWT_ISSUER_URI=...` in WSL) |
| Pre-commit hook never runs from PowerShell | Hooks are bash-only — enable with `git config core.hookspath .githooks` from **Git Bash or WSL** |
| Slow Maven builds or Testcontainers timeouts in WSL | Clone and build under `~/...`, not `/mnt/c/...`; keep the repo on the Linux filesystem |
| `spring-boot:run` terminal looks "stuck" | Normal — Maven stays attached while the JVM runs; press Ctrl+C to stop |

---

## Further reading

| Document | Contents |
|----------|----------|
| [README.md](../README.md) | Main project guide (Unix commands) |
| [local-stack/README.md](../local-stack/README.md) | Redis and observability stack |
| [AGENTS.md](../AGENTS.md) | Project rules and recipes |
