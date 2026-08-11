# local-stack

Docker Compose setup for local Redis and observability tools. Start this before you run the Spring Boot app on your machine.

```
Spring Boot (localhost:8080)
  ├── Redis ──────────▶ redis:6379
  └── OTLP ───────────▶ otel-collector ─┬─▶ Tempo      (traces)
                                         ├─▶ Loki       (logs)
                                         └─▶ Prometheus (metrics)
                                                              │
                                                         Grafana
                                                    (localhost:3000)
```

## Start and stop

From the repository root:

```bash
# Start all services in the background
docker compose -f local-stack/docker-compose.yml up -d

# Run the application (uses Redis + OTLP from this stack)
./mvnw -pl core/core-api -am spring-boot:run

# Stop services, keep data volumes
docker compose -f local-stack/docker-compose.yml down

# Stop services and delete volumes (also clears Redis data)
docker compose -f local-stack/docker-compose.yml down -v
```

If `docker compose` is missing on Ubuntu, install `docker-compose-v2`.

Windows / WSL2: full setup is in [docs/WINDOWS.md](../docs/WINDOWS.md). Compose commands below work the same in PowerShell, Git Bash, and WSL once Docker Desktop is running. On native Windows, start the app with `.\mvnw.cmd` instead of `./mvnw`.

## Service URLs

| Service | URL | Notes |
|---------|-----|-------|
| Redis | localhost:6379 | Password `localdev` (see `application-local.yml`) |
| Grafana | http://localhost:3000 | No login (anonymous admin) |
| Prometheus | http://localhost:9090 | Alerts at `/alerts` |
| Tempo | http://localhost:3200 | Trace query API |
| Loki | http://localhost:3100 | Log store |
| Alertmanager | http://localhost:9093 | Active alerts at `/#/alerts` |
| OTel Collector | localhost:4317 (gRPC), 4318 (HTTP) | App sends OTLP here |

## How the app connects

With the `local` profile you do not need extra config:

- Redis → `localhost:6379` (`application-local.yml`)
- OTLP → `http://localhost:4318` (`application.yml`)

Start local-stack, then start the app.

To override the OTLP endpoint:

```bash
OTEL_EXPORTER_OTLP_ENDPOINT=http://localhost:4318 \
  ./mvnw -pl core/core-api -am spring-boot:run
```

## Quick smoke test

Generate traffic, then check Grafana:

```bash
for i in {1..10}; do
  curl -s -X POST localhost:8080/api/v1/users \
    -H 'Content-Type: application/json' \
    -d "{\"email\":\"user$i@example.com\",\"displayName\":\"User $i\"}" > /dev/null
done
```

PowerShell:

```powershell
1..10 | ForEach-Object {
  Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/v1/users `
    -ContentType 'application/json' `
    -Body (@{ email = "user$_@example.com"; displayName = "User $_" } | ConvertTo-Json)
}
```

In Grafana → **Explore**:

| Datasource | What to try |
|------------|-------------|
| Tempo | Search by `service.name=spring-boot-template` |
| Loki | `{service_name="spring-boot-template"}` |
| Prometheus | `http_server_requests_seconds_count` |

## Dashboards

Open http://localhost:3000 → **Dashboards**. These four load automatically:

| Dashboard | Shows | Data from |
|-----------|-------|-----------|
| 01 · API RED | Request rate, error %, p50/p95/p99, per-route | Tempo span metrics |
| 02 · JVM Health | Heap, GC, threads, CPU | Spring Boot OTLP metrics |
| 03 · Database (HikariCP) | Active/idle/pending connections, acquire time | HikariCP via OTLP |
| 04 · Logs (Loki) | Log rate, errors by severity, recent error lines | Loki (OTel logback appender) |

Each dashboard has `$service` / `$job` variables so you can filter when more than one service sends data here.

To add a dashboard: put a JSON file in `local-stack/grafana/dashboards/`. Grafana reloads it within about 10 seconds (no restart).

## Trace / log / metric links in Grafana

Datasources are already linked:

| From | To | How |
|------|----|-----|
| Trace (Tempo) | Logs | “Logs for this span” on the span detail |
| Log (Loki) | Trace | Click `trace_id=...` on a log line |
| Trace (Tempo) | Metrics | Service map uses Prometheus |
| Metric (Prometheus) | Trace | Exemplars with span IDs open Tempo |

## Alerts

There are 10 alert rules (9 in Prometheus, 1 in Loki). All go through Alertmanager to webhook receivers.

### Connect Slack or a custom webhook

```bash
cp local-stack/.env.example local-stack/.env
# Edit local-stack/.env and set one or both URLs
docker compose -f local-stack/docker-compose.yml up -d alertmanager
```

| Env var | Use |
|---------|-----|
| `SLACK_WEBHOOK_URL` | Slack incoming webhook (`https://hooks.slack.com/services/...`) |
| `ALERT_WEBHOOK_URL` | Any HTTP endpoint that accepts a JSON POST (Discord, Teams, custom relay, etc.) |

You can leave either empty. An unset URL posts to a local dead-end and does no harm.

### Alert list

| Group | Alert | Severity | Fires when |
|-------|-------|----------|------------|
| api | HighErrorRate | warning | 5xx rate > 1% for 5m |
| api | CriticalErrorRate | critical | 5xx rate > 5% for 2m |
| api | HighLatencyP99 | warning | p99 > 1s for 10m |
| jvm | HeapNearLimit | warning | heap used/max > 85% for 10m |
| jvm | HeapCritical | critical | heap used/max > 95% for 3m |
| jvm | HighProcessCpu | warning | process CPU > 85% for 10m |
| database | HikariCpPendingHigh | warning | pending connections > 0 for 5m |
| database | HikariCpExhausted | critical | active/max ≥ 95% for 2m |
| availability | AppMetricsAbsent | critical | no metrics for 5m (treat as app down) |
| logs (Loki) | ErrorLogSpike | warning | error log rate > 0.5/s for 5m |

Edit thresholds in:

- `prometheus/alerts.yml`
- `loki/rules/fake/spring-boot-template.yml`

Reload Prometheus rules:

```bash
docker compose -f local-stack/docker-compose.yml restart prometheus
```

Loki reloads its rules automatically (checks about every 1 minute).

### Inhibition

If `AppMetricsAbsent` fires for a service, other warning/critical alerts for that same service are muted. That avoids many duplicate alerts when the app is simply down.

### Test a webhook without waiting for a real alert

```bash
TS=$(date -u +%Y-%m-%dT%H:%M:%SZ)
curl -X POST http://localhost:9093/api/v2/alerts \
  -H 'Content-Type: application/json' \
  -d "[{
    \"labels\": {\"alertname\":\"Test\",\"severity\":\"warning\",\"service_name\":\"manual\"},
    \"annotations\": {\"summary\":\"webhook smoke test\"},
    \"startsAt\": \"$TS\"
  }]"
```

PowerShell:

```powershell
$ts = [DateTime]::UtcNow.ToString("yyyy-MM-ddTHH:mm:ssZ")
Invoke-RestMethod -Method Post -Uri http://localhost:9093/api/v2/alerts `
  -ContentType 'application/json' `
  -Body (@(
    @{
      labels = @{ alertname = 'Test'; severity = 'warning'; service_name = 'manual' }
      annotations = @{ summary = 'webhook smoke test' }
      startsAt = $ts
    }
  ) | ConvertTo-Json -Depth 5)
```

This goes through Alertmanager the same way as a real alert.

## Useful queries

Run these in Grafana → **Explore** (choose the matching datasource).

### Prometheus

```promql
# Throughput
sum(rate(traces_spanmetrics_calls_total[5m]))

# Error rate
sum(rate(traces_spanmetrics_calls_total{status_code="STATUS_CODE_ERROR"}[5m]))

# p99 latency
histogram_quantile(0.99, sum by (le) (rate(traces_spanmetrics_latency_bucket[5m])))

# JVM heap
sum(jvm_memory_used_bytes{job="spring-boot-template",area="heap"})

# HikariCP
hikaricp_connections_pending
hikaricp_connections_active / hikaricp_connections_max

# Modulith events
sum by (module_name, event_type) (rate(modulith_events_processed_total[5m]))
```

### Tempo (TraceQL)

```traceql
# Traces for the User module
{ name =~ "\\[.*\\] User.*" }

# Traces for the Notification module
{ name =~ "\\[.*\\] Notification.*" }

# Specific business method
{ .module.method = "register" }

# Error traces only
{ status = error }
```

### Loki (LogQL)

```logql
# All app logs
{service_name="spring-boot-template"}

# Filter by Modulith module (structured metadata)
{service_name="spring-boot-template"} | module="user"
{service_name="spring-boot-template"} | module="notification"

# Error logs only
{service_name="spring-boot-template"} | severity_text="ERROR"

# Jump from a Tempo trace id to logs
{service_name="spring-boot-template"} | trace_id="<paste-trace-id-from-tempo>"
```

## Notes and limits

- Data is stored in local Docker volumes. Use `docker compose down -v` to wipe it.
- Prometheus needs OTLP receiver support (2.47+). This stack pins Prometheus 3.0.1.
- Loki 3.x receives OTLP on `/otlp`. Promtail is not required.
- Sentry is separate from this stack. Set `SENTRY_DSN` only when you want errors sent to Sentry.
