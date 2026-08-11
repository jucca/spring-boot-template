# Design: Windows development setup for the template

**Date:** 2026-08-11  
**Status:** Approved (awaiting implementation plan)  
**Scope:** Documentation + light tooling (line endings, pre-commit guidance). No application or Maven module changes.

## Goal

Developers on **Windows** can set up, run, verify, and develop against this template as first-class citizens — via **native Windows (PowerShell)** and **WSL2 (Ubuntu)** equally.

## Context

- Human/agent docs (`README.md`, `local-stack/README.md`, `AGENTS.md`, `CLAUDE.md`) are Unix-centric: `./mvnw`, `export`, bash loops, Ubuntu Docker notes.
- The repo already ships `mvnw.cmd` (Maven Wrapper for Windows).
- `.githooks/pre-commit` is a bash script that invokes `./mvnw spotless:check`.
- There is no `.gitattributes`; CRLF checkouts on Windows commonly trip Spotless / CI.
- Mac-specific Netty note exists; Windows has no equivalent guidance.

## Non-goals

- Rewriting the pre-commit hook in PowerShell
- Adding OS-specific helper scripts beyond documenting existing wrappers
- Changing application code, Docker Compose services, or Maven modules
- Making Linux/macOS docs worse or removing Unix command examples from the main README

## Approach (chosen)

**Dedicated Windows guide + pointers from existing docs + light tooling.**

| Option | Verdict |
|--------|---------|
| Inline dual commands everywhere | Rejected — README noise; drift risk |
| Dedicated `docs/WINDOWS.md` + links (chosen) | Equal coverage; one maintenance surface for Windows quirks |
| Full script parity (PowerShell hooks/helpers) | Rejected — extra surface; overlaps Maven wrapper / Compose |

User choices locked in: document **both** native PowerShell and WSL2 equally; include **docs + light tooling** (`.gitattributes` + pre-commit guidance).

## Changes

### New: `docs/WINDOWS.md`

Equal-weight sections that reach the same outcomes (local-stack up → verify → run → Swagger / Grafana):

1. **Native Windows (PowerShell)**
   - Prerequisites: JDK 17, Docker Desktop, Git for Windows
   - Compose: `docker compose -f local-stack/docker-compose.yml up -d`
   - Build/run: `.\mvnw.cmd verify`, `.\mvnw.cmd -pl core/core-api -am spring-boot:run`
   - Env vars: `$env:SPRING_PROFILES_ACTIVE`, `$env:JWT_ISSUER_URI` (not `export`)
   - Sample API checks via `curl.exe` and/or `Invoke-RestMethod`
   - Note that `host.docker.internal` works with Docker Desktop on Windows

2. **WSL2 (Ubuntu)**
   - Same Linux flow as the main README inside the distro
   - Prefer clone under the Linux filesystem (`~/...`), not `/mnt/c/...`, for Maven / Testcontainers performance
   - Docker via Docker Desktop WSL integration or Docker Engine in WSL
   - Use `./mvnw` as on Linux

3. **Shared troubleshooting**
   - Redis / health down → start local-stack first
   - Spotless / CRLF → `.gitattributes` + optional `git add --renormalize .`
   - Pre-commit requires a bash-capable environment (Git Bash or WSL)
   - Mixing IDE-on-Windows with build-in-WSL path / line-ending pitfalls

### Update existing docs

| File | Change |
|------|--------|
| `README.md` | OS-neutral prerequisites; link to `docs/WINDOWS.md`; note `mvnw` / `mvnw.cmd`; keep Unix snippets as default; add Windows guide to Further reading |
| `local-stack/README.md` | Short Windows/WSL pointer; PowerShell equivalents for bash-only smoke / webhook snippets where useful |
| `AGENTS.md` / `CLAUDE.md` | One-liner: Windows → `docs/WINDOWS.md`; verify with `mvnw.cmd` outside a Unix shell |
| Further reading tables | Include Windows guide |

### Light tooling

| Change | Detail |
|--------|--------|
| Add `.gitattributes` | Text for text / `*.java` / `*.xml` / `*.yml` / `*.md` / `*.sh` / etc.; CRLF for `mvnw.cmd`, `*.bat`, `*.cmd`; leave binaries alone |
| `.githooks/pre-commit` | Keep bash implementation; update comments + failure message to mention Git Bash / WSL enablement and both `./mvnw spotless:apply` and `.\mvnw.cmd spotless:apply` |

## Success criteria

1. A Windows developer following `docs/WINDOWS.md` (either path) can start local-stack, run verify, boot the app on `local`, and hit Swagger / Grafana without guessing Unix commands.
2. Main README remains usable for Linux/macOS without dual-command clutter.
3. Fresh Windows clones use LF for source via `.gitattributes`, reducing Spotless false failures.
4. Pre-commit enablement and format-fix commands are clear on native Windows and WSL.

## Out of scope (explicit)

- PowerShell rewrite of `.githooks/pre-commit`
- New `*.ps1` helper scripts
- Changes under `reference/`
- CI matrix jobs for Windows runners (optional later; not part of this design)
