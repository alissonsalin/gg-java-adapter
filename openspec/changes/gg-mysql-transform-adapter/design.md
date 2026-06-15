## Context

Oracle GoldenGate captures change-data-capture (CDC) events from a MySQL source database and needs to route those events through a transformation layer before persisting them as files on the local filesystem. GoldenGate's Java User Exit / Java Compute Engine (JCE) interface provides a well-defined JVM callback hook that allows a Java process to intercept every captured operation (INSERT, UPDATE, DELETE) and perform arbitrary logic before GoldenGate continues its pipeline.

This project implements that Java adapter from scratch. There is no existing adapter code. The GoldenGate installation and MySQL source database are assumed to be pre-configured; this design covers only the adapter library.

## Goals / Non-Goals

**Goals:**
- Implement a GoldenGate Java adapter (JAR) that plugs into GoldenGate's JVM callback interface.
- Apply a configurable, table-aware transformation to every captured operation record.
- Write transformed messages to a configurable output folder.
- Support any table in the connected MySQL database without hard-coded table logic.
- Be buildable with Maven and deployable by dropping the JAR into GoldenGate's `dirprm`/`dirgcs` classpath.

**Non-Goals:**
- Writing transformed data to a target database (JDBC target, Kafka, etc.).
- Schema migration or DDL propagation.
- Custom GoldenGate Extract configuration — Extract configuration is out of scope.
- High-availability clustering or distributed file output.
- GUI or REST management API.

## Decisions

### D1: GoldenGate Integration Interface — Java User Exit (JUE) over JMS/Kafka adapter

**Decision**: Use the GoldenGate Java User Exit (`com.goldengate.atg.datasource`) callback API rather than a Kafka Connect or JMS bridge.

**Rationale**: JUE runs in-process with GoldenGate's JVM, giving direct access to `DsEvent`, `DsTransaction`, and `DsColumn` objects with no additional middleware. It is the lightest-weight integration point and avoids introducing a message broker dependency.

**Alternatives considered**:
- *Kafka Connect source connector*: Adds Kafka broker dependency; overkill for file-only output.
- *GoldenGate Microservices REST API*: Pull-based; introduces polling complexity and latency.

---

### D2: Transformation Model — Table-Name-Dispatched Transformer Registry

**Decision**: Use a `TransformerRegistry` that maps table names (case-insensitive) to `TableTransformer` strategy objects. A `DefaultTransformer` handles tables with no explicit mapping.

**Rationale**: Allows per-table logic to be added by registering new `TableTransformer` implementations without modifying the dispatch loop. The `DefaultTransformer` ensures all tables are handled without configuration overhead.

**Alternatives considered**:
- *Single monolithic transformer with `if/else` per table*: Not extensible; violates open/closed principle.
- *Reflection-based discovery from config file*: Adds complexity; the registry pattern is sufficient for current scope.

---

### D3: Output Format — Oracle SQL DML Statements

**Decision**: Serialize each transformed operation as a single Oracle SQL DML statement (INSERT, UPDATE, or DELETE) matching the operation type, and append it to a `.sql` file per table. Files are named `<table>_<yyyyMMdd_HHmmss>.sql` and rotated by configurable record count.

**Rationale**: Oracle SQL statement files are directly replayable against a target Oracle database, human-readable, and unambiguously map each CDC event to its DML equivalent. String values are single-quote escaped per Oracle standards; numeric values are unquoted; NULL is rendered as the unquoted keyword `NULL`.

**Alternatives considered**:
- *NDJSON*: Requires a separate import step to replay against a database; loses SQL semantics.
- *CSV*: Loses type information and cannot represent NULL vs. empty string cleanly.
- *Avro/Protobuf*: Binary format; adds schema-registry dependency; not human-readable.

---

### D4: Configuration — Properties File Loaded at Adapter Init

**Decision**: Adapter reads a `gg-adapter.properties` file from the GoldenGate process working directory (or a path set via JVM system property `gg.adapter.config`).

**Rationale**: GoldenGate's JUE `init` callback fires once before any records are processed — the ideal time to load configuration. A properties file requires no extra dependencies and is consistent with GoldenGate's own configuration conventions.

---

### D5: Build Tool — Gradle

**Decision**: Use Gradle with a single-module project producing a fat (shadow) JAR via the `com.github.johnrengelman.shadow` plugin.

**Rationale**: Gradle's incremental build and dependency-locking capabilities make it well-suited to a project that bundles third-party JARs (MySQL driver, etc.). The Shadow plugin provides class-relocation support equivalent to Maven Shade, avoiding classpath conflicts with GoldenGate's own classpath.

**Alternatives considered**:
- *Maven*: Heavier XML configuration; incremental builds less efficient.

---

### D6: Local Development Environment — Docker Compose with GoldenGate + MySQL

**Decision**: Provide a `docker-compose.yml` (and supporting `Dockerfile`) that starts a MySQL 8 container (database `mysql10`) with binary logging enabled, and an Oracle GoldenGate container pre-configured to connect to that MySQL instance via the GoldenGate MySQL ODBC/JDBC driver.

**Rationale**: A reproducible local environment eliminates version drift between developers and CI. MySQL binary logging (`binlog_format=ROW`, `log_bin=ON`) is a prerequisite for GoldenGate CDC capture; baking this into the Docker setup ensures it is never accidentally omitted.

**Key configuration**:
- MySQL: `MYSQL_DATABASE=mysql10`, `binlog_format=ROW`, `binlog_row_image=FULL`, `log_bin=ON`, `server-id=1`
- GoldenGate Extract: `SOURCEDB mysql10@mysql:3306`, reads from the MySQL binary log
- Shared volume mounts the adapter fat JAR and `gg-adapter.properties` into the GoldenGate container

**Alternatives considered**:
- *Manual install guide only*: Error-prone; not reproducible across machines.

## Risks / Trade-offs

| Risk | Mitigation |
|------|-----------|
| GoldenGate JUE API version mismatch between SDK used at build time and installed GoldenGate version | Pin GoldenGate SDK version in `build.gradle`; document minimum supported GoldenGate version in README |
| Large transactions cause memory pressure (all column values buffered per operation) | Process and flush each `DsOperation` immediately rather than buffering the full transaction; document max recommended record size |
| File write failure (disk full, permission error) blocks the GoldenGate Replicat process | Catch `IOException` in writer, log to GoldenGate's native logger, and re-throw as `DataSourceException` so GoldenGate can abend cleanly rather than silently dropping records |
| MySQL JDBC driver version conflict with GoldenGate classpath | Shade (relocate) `com.mysql` package in fat JAR to avoid classpath collision |
| Output folder accumulates unbounded files | Document and provide configurable `maxFiles` rotation; file cleanup is operator responsibility |

## Migration Plan

1. Build the adapter JAR: `./gradlew shadowJar`
2. Copy `build/libs/gg-adapter-<version>-all.jar` to `$GG_HOME/dirprm/` (or configured classpath).
   — *For local development*: `docker compose up` will start MySQL (`mysql10`) and GoldenGate, mounting the JAR automatically.
3. Create `gg-adapter.properties` in the GoldenGate working directory with `output.dir`, `rotation.maxRecords`, and any table-specific transformer class names.
4. Add `CUSEREXIT <jar-path> com.gg.adapter.GGAdapterHandler ...` (or equivalent `JAVAWRITER` block) to the Replicat parameter file.
5. Start/restart the Replicat process.
6. **Rollback**: Remove the `CUSEREXIT`/`JAVAWRITER` line from the parameter file and restart Replicat.

## Open Questions

- Which GoldenGate version (Classic vs. Microservices) is the target deployment? The JUE API differs slightly between them.
- Should the output folder path support environment variable expansion (e.g., `${GG_HOME}/dirout`)?
- Is a dead-letter folder needed for records that fail transformation, or is abend-on-error acceptable?
