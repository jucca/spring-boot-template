# Nexus (Maven repository)

This template publishes Maven artifacts to Nexus via `distributionManagement` in the root [`pom.xml`](../pom.xml).

## Placeholders

| Property | Default | Purpose |
|----------|---------|---------|
| `nexus.base.url` | `https://nexus.example.com` | Nexus host |
| `nexus.repo.url` | `${nexus.base.url}/repository/maven-public/` | Resolve (group/proxy) |
| `nexus.snapshots.url` | `${nexus.base.url}/repository/maven-snapshots/` | Snapshot deploy |
| `nexus.releases.url` | `${nexus.base.url}/repository/maven-releases/` | Release deploy |

Server ids (must match `settings.xml`): `nexus-public`, `nexus-snapshots`, `nexus-releases`.

## Local setup

1. Copy [`settings.xml.example`](../settings.xml.example) to `~/.m2/settings.xml` (or keep a project-local copy).
2. Export credentials:

```bash
export NEXUS_USERNAME=...
export NEXUS_PASSWORD=...
```

3. Deploy snapshots (skips tests if already verified):

```bash
./mvnw -B deploy -DskipTests -Pnexus \
  -Dnexus.base.url=https://your-nexus.example.com \
  -s settings.xml
```

Without `-Pnexus`, dependency resolution uses Maven Central (default for local/CI). `distributionManagement` remains configured so `deploy` always targets Nexus URLs.

## Jenkins

The root [`Jenkinsfile`](../Jenkinsfile) stage **Deploy to Nexus** writes a short-lived `.ci/settings.xml` from the `nexus-creds` username/password credential and runs:

```bash
./mvnw -B deploy -DskipTests -Pnexus -Dnexus.base.url=${NEXUS_BASE_URL} -s .ci/settings.xml
```

Required Jenkins credentials:

| Id | Type | Use |
|----|------|-----|
| `nexus-creds` | Username/password | Maven deploy |
| `nexus-base-url` | Secret text | e.g. `https://nexus.company.com` |

SonarQube uses the Jenkins **SonarQube** installation (`withSonarQubeEnv`); configure the server URL and token there rather than as separate credentials.
