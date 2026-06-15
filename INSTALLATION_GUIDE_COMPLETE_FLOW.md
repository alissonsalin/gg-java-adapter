# Complete Installation Guide: Java Adapter + MySQL + GoldenGate

This guide documents the complete setup flow from Java source code to running CDC delivery, including:

1. Java code build and JAR generation
2. Docker installation and startup for MySQL + GoldenGate
3. GoldenGate configuration for capture and delivery
4. Installing the adapter JAR in GoldenGate
5. Configuring delivery from one schema to another schema

The examples in this guide are aligned with this repository structure and container setup.

## 1. Architecture and End-to-End Flow

High-level runtime path:

1. MySQL source schema receives DML (INSERT/UPDATE/DELETE)
2. GoldenGate Extract captures source changes from binlog
3. GoldenGate calls Java adapter classes from this repo
4. Adapter transforms records (table/column/value rules)
5. GoldenGate delivers to target schema/table mapping

Conceptually:

```mermaid
flowchart LR
    A[Source MySQL Schema] --> B[GoldenGate Extract]
    B --> C[Java Adapter JAR]
    C --> D[Transformed Operation]
    D --> E[GoldenGate Delivery]
    E --> F[Target Schema]
```

## 2. Prerequisites

Host prerequisites:

- Docker Engine and Docker Compose
- Java JDK (use a version compatible with your GoldenGate runtime)
- Gradle (if Gradle wrapper is not available)
- Access to Oracle GoldenGate container image

Repository prerequisites:

- Project cloned locally
- You can run commands from repo root
- Required files exist:
  - `build.gradle`
  - `docker-compose.yml`
  - `docker/mysql/init.sql`
  - `docker/goldengate/dirprm/extract.prm`
  - `docker/goldengate/dirprm/java-bigdata.properties`
  - `docker/goldengate/gg-adapter.docker.properties`

## 3. Build Java Code and Generate the Adapter JAR

From repository root:

```powershell
gradle clean test shadowJar
```

Expected output:

- Shaded adapter JAR at:
  - `build/libs/gg-adapter-1.0.0-all.jar`

Optional verification:

```powershell
Get-ChildItem .\build\libs\gg-adapter-1.0.0-all.jar
jar tf .\build\libs\gg-adapter-1.0.0-all.jar | Select-String "GGAdapterHandler|DefaultTransformeNoReflection"
```

## 4. Install and Start Docker Services (MySQL + GoldenGate)

### 4.1 Configure environment values (optional)

By default, `docker-compose.yml` already provides sensible defaults for local testing:

- MySQL:
  - host: `mysql` (inside Docker network)
  - db: `mysql10`
  - root password: `admin`
- GoldenGate:
  - admin user: `oggadmin`
  - deployment: `Local`

If needed, create a `.env` beside `docker-compose.yml` and override:

```text
ORACLE_GOLDENGATE_IMAGE=container-registry.oracle.com/goldengate/goldengate-distributed-apps-and-analytics:latest
OGG_ADMIN=oggadmin
OGG_ADMIN_PWD=OggAdmin_1
OGG_DEPLOYMENT=Local
```

### 4.2 Start services

```powershell
docker compose up -d
```

Check health:

```powershell
docker ps --format "table {{.Names}}\t{{.Status}}\t{{.Image}}"
```

You should see healthy containers including:

- `gg-mysql`
- `gg-goldengate`

## 5. How the Adapter JAR Is Installed in GoldenGate

This repository uses a direct bind mount in `docker-compose.yml`:

- Host JAR:
  - `./build/libs/gg-adapter-1.0.0-all.jar`
- Container path:
  - `/u02/adapter/gg-adapter-1.0.0-all.jar`

That means the JAR is installed for runtime simply by:

1. Building a new JAR on host
2. Restarting `gg-goldengate` container (or process) so GoldenGate reloads classes

Restart command:

```powershell
docker compose restart goldengate
```

Proof commands:

```powershell
docker exec gg-goldengate sh -lc "ls -l /u02/adapter/gg-adapter-1.0.0-all.jar"
docker exec gg-goldengate sh -lc "jar tf /u02/adapter/gg-adapter-1.0.0-all.jar | grep -E 'GGAdapterHandler|DefaultTransformeNoReflection'"
```

## 6. GoldenGate Configuration: Capture + Java Transformation

Main runtime files in this setup:

- Extract parameter file:
  - `/u02/adapter/extract.prm` (mounted from `docker/goldengate/dirprm/extract.prm`)
- Java adapter properties:
  - `/u02/adapter/java-bigdata.properties` (mounted from `docker/goldengate/dirprm/java-bigdata.properties`)
- Adapter config:
  - `/u02/adapter/gg-adapter.properties` (mounted from `docker/goldengate/gg-adapter.docker.properties`)

### 6.1 Java adapter properties example

In `java-bigdata.properties`, ensure your adapter class registration points to your formatter/handler classes used by this project.

Keep classpath and class names aligned with what is packaged in the JAR.

### 6.2 Adapter transformation rules

In `gg-adapter.properties` (docker variant), configure rules such as:

- table prefix and max length
- column max length
- max string length

These are consumed by adapter transformation logic from this project.

### 6.3 GoldenGate File Inventory: What Must Be Configured and Why

Use this section as the authoritative checklist of GoldenGate-side files you must configure for this flow.

| Host File | Container Runtime Path | Must Configure | Purpose |
|---|---|---|---|
| `docker/goldengate/dirprm/extract.prm` | `/u02/adapter/extract.prm` | Yes | Defines Extract behavior: source capture scope, trail path, and Java invocation path for transformation runtime. |
| `docker/goldengate/dirprm/java-bigdata.properties` | `/u02/adapter/java-bigdata.properties` | Yes | Registers Java handler/formatter classes, classpath, and runtime properties used by GoldenGate Java delivery components. |
| `docker/goldengate/gg-adapter.docker.properties` | `/u02/adapter/gg-adapter.properties` | Yes | Adapter-specific transformation settings (table/column/value rules, limits, behavior flags). |
| `build/libs/gg-adapter-1.0.0-all.jar` | `/u02/adapter/gg-adapter-1.0.0-all.jar` | Yes | The compiled Java transformation implementation loaded by GoldenGate at runtime. |
| `docker/goldengate/dirprm/replicat-java-delivery.template.prm` | `/u02/adapter/replicat-java-delivery.template.prm` | Usually | Baseline template for Replicat delivery parameterization; copy or adapt into active Replicat parameter file for real deployment. |
| `docker/goldengate/dirprm/extract-bigdata.template.prm` | `/u02/adapter/extract-bigdata.template.prm` | Usually | Baseline template for Extract + Java Adapter topology in Big Data style deployments. |
| `docker/goldengate/adminclient-start.obey` | `/u02/adapter/adminclient-start.obey` | Optional | Automation script for bootstrapping adminclient commands to create/start processes consistently. |
| `docker/goldengate/watchdog-replicat.sh` | `/u02/adapter/watchdog-replicat.sh` | Optional | Operational helper script to monitor/restart Replicat process in containerized environments. |

Notes:

1. The first four entries are the minimum required for this repository's Java transformation flow to run.
2. Template files are strongly recommended for controlled promotion across environments (dev, test, prod).
3. Keep host files as source of truth and let Docker mounts project them into `/u02/adapter`.
4. Any change to the JAR or Java properties normally requires GoldenGate process restart (or container restart) to guarantee classpath reload.

## 7. Configure Delivery to a Different Target Schema

This is the most important part for cross-schema delivery.

Source schema example:

- `mysql10`

Target schema example:

- `GHCM`

### 7.1 Create target schema and target table

In MySQL, create target schema/table before starting delivery (or use DDL replication strategy if you manage DDL separately).

This repo already includes examples in `docker/mysql/init.sql`, including a `GHCM` schema and sample target table.

### 7.2 Delivery mapping in GoldenGate

In your Replicat parameter file, use explicit `MAP` directives:

```text
MAP mysql10.employeeAccumulatorAllDetails_72bb02466cd542efbe2f20383273b1af,
    TARGET GHCM.gh_employeeAccumulatorAllDetails_7;
```

General schema-level mapping pattern:

```text
MAP mysql10.*, TARGET GHCM.*;
```

Important:

- Use explicit table-level mapping when table names are transformed by Java logic
- Ensure transformed target table names exist and match exactly
- Validate column compatibility (types, nullability, widths)

### 7.3 Credential and target database settings

For Replicat, verify `TARGETDB` and credentials point to the server/schema where `GHCM` exists.

Example shape:

```text
TARGETDB <dsn-or-connection>, USERID <user>, PASSWORD <password>
```

## 8. Create and Start GoldenGate Processes

Use GGSCI or adminclient, depending on your runtime mode.

Typical lifecycle:

1. Add Extract group
2. Add Extract trail
3. Add Replicat group
4. Start Extract
5. Start Replicat
6. Validate status and lag

Useful commands:

```text
INFO ALL
INFO EXTRACT <extract_name>, DETAIL
INFO REPLICAT <replicat_name>, DETAIL
LAG EXTRACT <extract_name>
LAG REPLICAT <replicat_name>
STATS EXTRACT <extract_name>, TOTAL
STATS REPLICAT <replicat_name>, TOTAL
```

## 9. Validation Checklist (Functional + Deployment)

### 9.1 Functional check

1. Insert/update/delete one row in source schema (`mysql10`)
2. Confirm Extract captures operation
3. Confirm Java transformation is applied
4. Confirm row lands in target schema (`GHCM`) with expected transformed table name

### 9.2 Deployment proof check

1. Compute host JAR hash
2. Compute container JAR hash
3. Ensure hashes match
4. Verify expected classes exist in container JAR

Hash example:

```powershell
Get-FileHash .\build\libs\gg-adapter-1.0.0-all.jar -Algorithm SHA256
docker exec gg-goldengate sh -lc "sha256sum /u02/adapter/gg-adapter-1.0.0-all.jar"
```

## 10. Common Failure Modes and Fixes

1. JAR not loaded after rebuild
   - Cause: GoldenGate process still using old classloader
   - Fix: Restart golden gate container/process after JAR update

2. No data delivered to target schema
   - Cause: MAP rules do not match transformed table name
   - Fix: Use explicit source-table to target-table mapping

3. Source captured but no Java transform output
   - Cause: wrong properties/classpath/class names
   - Fix: verify `java-bigdata.properties` and JAR class entries

4. Delivery abends on SQL apply
   - Cause: column/type mismatch between transformed payload and target table
   - Fix: align target DDL to transformed schema

5. MySQL connection works locally but not in container
   - Cause: host name mismatch (`localhost` vs Docker service name)
   - Fix: use Docker service host (`mysql`) in containerized paths

## 11. Recommended Day-2 Operations

1. Keep all adapter config in source control (except secrets)
2. Use environment-specific property files per environment
3. Add smoke-test SQL scripts for insert/update/delete verification
4. Archive GoldenGate process reports and adapter logs
5. Track throughput/latency metrics per release

## 12. Quick End-to-End Runbook

```powershell
# 1) Build
gradle clean test shadowJar

# 2) Start or restart stack
docker compose up -d
docker compose restart goldengate

# 3) Verify services
docker ps --format "table {{.Names}}\t{{.Status}}"

# 4) Execute source DML test
docker exec gg-mysql sh -lc 'mysql -uroot -padmin -D mysql10 -e "INSERT INTO employeeAccumulatorAllDetails_72bb02466cd542efbe2f20383273b1af (_id) VALUES (\"emp-cdc-test-install-001\");"'

# 5) Validate target schema
docker exec gg-mysql sh -lc 'mysql -uroot -padmin -D GHCM -e "SELECT _id FROM gh_employeeAccumulatorAllDetails_7 WHERE _id=\"emp-cdc-test-install-001\";"'
```

If the row exists in target schema, your complete flow is operational.
