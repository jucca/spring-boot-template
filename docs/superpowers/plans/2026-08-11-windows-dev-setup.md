# Windows Development Setup Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make Windows developers first-class for setup/run/dev via equal native PowerShell + WSL2 docs and light tooling (`.gitattributes`, pre-commit guidance).

**Architecture:** Keep Unix examples as the default in `README.md` / `local-stack/README.md`; add `docs/WINDOWS.md` as the equal-weight Windows guide; point from README, AGENTS, CLAUDE, and local-stack. Add `.gitattributes` for LF text / CRLF Windows scripts; update `.githooks/pre-commit` messaging only (keep bash).

**Tech Stack:** Markdown docs, Git attributes, bash pre-commit hook, existing `mvnw` / `mvnw.cmd`, Docker Compose.

## Global Constraints

- Document **both** native Windows (PowerShell) and WSL2 equally (spec choice C / Approach 2).
- Docs + light tooling only — no app code, no Maven module changes, no PowerShell rewrite of the hook, no new `*.ps1` helpers.
- Do not clutter every README command with dual OS blocks; link to `docs/WINDOWS.md` instead.
- Keep Linux/macOS DX intact; Unix snippets remain the default in the main README.
- Spec: `docs/superpowers/specs/2026-08-11-windows-dev-setup-design.md`.
- If the workspace has no `.git`, skip commit steps and note that in the task report.

---

## File map

| File | Responsibility |
|------|----------------|
| `docs/WINDOWS.md` | Full native PowerShell + WSL2 setup, run, verify, smoke, troubleshooting |
| `.gitattributes` | Enforce LF for source text; CRLF for Windows wrapper scripts |
| `.githooks/pre-commit` | Spotless check; Windows-aware comments + failure message |
| `README.md` | Prerequisites + Windows pointer + Further reading |
| `local-stack/README.md` | Windows/WSL pointer + PowerShell smoke/webhook equivalents |
| `AGENTS.md` | One-liner Windows pointer in verify / lint section |
| `CLAUDE.md` | One-liner Windows pointer near quick verify loop |

---

### Task 1: Line endings + pre-commit messaging

**Files:**
- Create: `.gitattributes`
- Modify: `.githooks/pre-commit`

**Interfaces:**
- Consumes: existing bash hook invoking `./mvnw -q spotless:check`
- Produces: LF policy for text; failure text that mentions both `./mvnw spotless:apply` and `.\mvnw.cmd spotless:apply`

- [ ] **Step 1: Create `.gitattributes`**

```gitattributes
# Default: LF for text (Spotless / CI on Linux)
* text=auto eol=lf

# Explicit text types
*.java text eol=lf
*.kt text eol=lf
*.xml text eol=lf
*.yml text eol=lf
*.yaml text eol=lf
*.md text eol=lf
*.properties text eol=lf
*.json text eol=lf
*.sql text eol=lf
*.sh text eol=lf
*.imports text eol=lf
mvnw text eol=lf

# Windows scripts keep CRLF
*.cmd text eol=crlf
*.bat text eol=crlf
mvnw.cmd text eol=crlf

# Binaries
*.jar binary
*.png binary
*.jpg binary
*.jpeg binary
*.gif binary
*.webp binary
*.ico binary
```

- [ ] **Step 2: Update `.githooks/pre-commit` comments and failure message**

Replace the file with:

```bash
#!/usr/bin/env bash
# Pre-commit: fast formatting check only.
#
# Enable with:  git config core.hookspath .githooks
#
# Windows:
#   - Run the enable command from Git Bash or WSL (this hook is bash).
#   - Native PowerShell can still format with:  .\mvnw.cmd spotless:apply
#
# Philosophy:
#   - This hook must finish in <3s. Anything slower gets disabled by devs.
#   - Full test suite + Modulith verification runs in CI, not here.
#   - `spotless:check` is roughly 1s once the Maven daemon/JVM is warm.
#
# If you see a format violation, fix then re-commit:
#   Unix / WSL / Git Bash:  ./mvnw spotless:apply
#   Native PowerShell:      .\mvnw.cmd spotless:apply

set -e

./mvnw -q spotless:check || {
    echo
    echo "Formatting violations. Fix with:"
    echo "     ./mvnw spotless:apply"
    echo "  or .\\mvnw.cmd spotless:apply   (native Windows PowerShell)"
    echo
    exit 1
}
```

- [ ] **Step 3: Verify attributes syntax and hook still references `./mvnw`**

Run: `grep -E 'eol=|mvnw' .gitattributes .githooks/pre-commit`

Expected: LF rules present; `mvnw.cmd` / `*.cmd` CRLF; hook still calls `./mvnw -q spotless:check` and mentions both fix commands.

- [ ] **Step 4: Commit (if git available)**

```bash
git add .gitattributes .githooks/pre-commit
git commit -m "$(cat <<'EOF'
chore: add LF gitattributes and Windows-aware pre-commit hints

EOF
)"
```

If no `.git`: skip and continue.

---

### Task 2: Write `docs/WINDOWS.md`

**Files:**
- Create: `docs/WINDOWS.md`

**Interfaces:**
- Consumes: run loop and ports from `README.md` / `local-stack/README.md`
- Produces: the canonical Windows guide linked by later tasks

- [ ] **Step 1: Create `docs/WINDOWS.md` with both paths**

Write the full file (no placeholders). Required sections:

1. Title + short intro (equal native PowerShell + WSL2)
2. Prerequisites table (JDK 17, Docker Desktop / Engine, Git)
3. **Native Windows (PowerShell)** — clone, local-stack up/down, `.\mvnw.cmd verify`, `.\mvnw.cmd -pl core/core-api -am spring-boot:run`, env vars with `$env:...`, URLs table (8080, swagger, grafana, redis), sample API with `curl.exe` and one `Invoke-RestMethod` create-user example, container run note with `host.docker.internal`
4. **WSL2 (Ubuntu)** — install notes, clone under `~/...` not `/mnt/c/...`, Docker Desktop WSL integration, then the same Linux commands as README (`./mvnw`, `export`, compose)
5. **Pre-commit hook** — `git config core.hookspath .githooks` from Git Bash or WSL; PowerShell format command
6. **Line endings** — `.gitattributes` LF; if Spotless fails after clone: `git add --renormalize .` then commit
7. **Troubleshooting** table covering: Redis/health, Docker Desktop not running, CRLF/Spotless, JWT on non-local, hook not running on PowerShell-only, slow builds on `/mnt/c`

Use concrete commands matching the current README ports and Redis password `localdev`.

- [ ] **Step 2: Sanity-check command parity**

Run: `rg -n 'mvnw\.cmd|\\\\\$env:|WSL|/mnt/c|spotless' docs/WINDOWS.md`

Expected: both `mvnw.cmd` and WSL/`./mvnw` paths present; `$env:` usage; `/mnt/c` warning; spotless / renormalize mentioned.

- [ ] **Step 3: Commit (if git available)**

```bash
git add docs/WINDOWS.md
git commit -m "$(cat <<'EOF'
docs: add Windows native and WSL2 setup guide

EOF
)"
```

---

### Task 3: Point existing docs at the Windows guide

**Files:**
- Modify: `README.md`
- Modify: `local-stack/README.md`
- Modify: `AGENTS.md`
- Modify: `CLAUDE.md`

**Interfaces:**
- Consumes: `docs/WINDOWS.md` from Task 2
- Produces: discoverable entry points from all primary runbooks

- [ ] **Step 1: Update `README.md` Prerequisites**

After the existing prerequisites bullets, add:

```markdown
Windows (PowerShell or WSL2): see [docs/WINDOWS.md](./docs/WINDOWS.md) for an equal-weight setup guide. On native Windows use `.\mvnw.cmd` instead of `./mvnw`.
```

Keep the Ubuntu `docker compose` install note. In **Versions**, change the Maven row to mention both wrappers, e.g. `Maven | 3.9.9 (wrapper — use \`./mvnw\` or \`.\mvnw.cmd\` on Windows)`.

In **Further reading**, add a row for `[docs/WINDOWS.md](./docs/WINDOWS.md)` → Windows PowerShell + WSL2 setup.

In **Troubleshooting**, add a row: `Spotless fails on Windows after clone | See docs/WINDOWS.md (line endings); run \`git add --renormalize .\` if needed`.

- [ ] **Step 2: Update `local-stack/README.md`**

After “Start and stop”, add:

```markdown
Windows / WSL2: full setup is in [docs/WINDOWS.md](../docs/WINDOWS.md). Compose commands below work the same in PowerShell, Git Bash, and WSL once Docker Desktop is running. On native Windows, start the app with `.\mvnw.cmd` instead of `./mvnw`.
```

In **Quick smoke test**, after the bash loop, add a PowerShell equivalent:

```powershell
1..10 | ForEach-Object {
  Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/v1/users `
    -ContentType 'application/json' `
    -Body (@{ email = "user$_@example.com"; displayName = "User $_" } | ConvertTo-Json)
}
```

In **Test a webhook**, after the bash example, add a short PowerShell `Invoke-RestMethod` POST to `http://localhost:9093/api/v2/alerts` with an equivalent JSON body (ISO timestamp via `[DateTime]::UtcNow.ToString("yyyy-MM-ddTHH:mm:ssZ")`).

- [ ] **Step 3: Update `AGENTS.md`**

In **Verify before claiming done**, after the bash block, add:

```markdown
On native Windows PowerShell, use `.\mvnw.cmd` in place of `./mvnw`. Full Windows / WSL2 setup: [docs/WINDOWS.md](./docs/WINDOWS.md).
```

In **Lint / format / hooks**, after the pre-commit bullet, add that the hook is bash (Git Bash or WSL) and PowerShell can run `.\mvnw.cmd spotless:check` / `spotless:apply` manually.

- [ ] **Step 4: Update `CLAUDE.md`**

After the quick verify loop bash block, add:

```markdown
Windows: use `.\mvnw.cmd` instead of `./mvnw`, or follow [docs/WINDOWS.md](./docs/WINDOWS.md) (PowerShell + WSL2).
```

- [ ] **Step 5: Verify all links resolve**

Run:

```bash
test -f docs/WINDOWS.md && \
  rg -n 'WINDOWS\.md|mvnw\.cmd' README.md local-stack/README.md AGENTS.md CLAUDE.md
```

Expected: `docs/WINDOWS.md` exists; each of the four files references it (local-stack may use `../docs/WINDOWS.md`).

- [ ] **Step 6: Commit (if git available)**

```bash
git add README.md local-stack/README.md AGENTS.md CLAUDE.md
git commit -m "$(cat <<'EOF'
docs: link Windows setup guide from main runbooks

EOF
)"
```

---

## Spec coverage checklist

| Spec requirement | Task |
|------------------|------|
| `docs/WINDOWS.md` native + WSL2 | Task 2 |
| README / local-stack / AGENTS / CLAUDE pointers | Task 3 |
| `.gitattributes` LF + Windows CRLF scripts | Task 1 |
| Pre-commit Windows guidance / dual fix commands | Task 1 |
| No app/module/ps1 rewrite | All tasks (non-goals) |

## Plan self-review

- Spec coverage: all design change rows mapped to Task 1–3.
- No TBD/placeholder steps; command snippets are concrete.
- Link path from `local-stack/README.md` is `../docs/WINDOWS.md` (correct relative path).
