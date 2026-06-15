# GoldenGate Java Adapter for MySQL CDC

This project contains Java transformation logic for Oracle GoldenGate CDC pipelines, with a target deployment model based on Oracle GoldenGate for Big Data Java Adapter (Java Delivery).

## What This Repo Does

- Receives CDC operations (INSERT, UPDATE, DELETE)
- Applies transformation rules in Java
- Produces transformed records for downstream delivery

## Documentation

- [GG Message Flow Explained](GG_MESSAGE_FLOW_EXPLAINED.md)

Core rule set currently implemented:
- Table name: prefix with `gh_`, then truncate to 34 chars
- Column names: truncate to 30 chars
- String values: truncate to 4000 chars
- Preserve `NULL` vs empty string distinction
- Preserve before/after images by operation type

## Recommended Runtime Model

Use GoldenGate for Big Data Java Adapter mode (Replicat-side Java Delivery), not the previous microservices-only user-exit approach.

High-level flow:
1. Extract captures MySQL binlog changes to trail
2. Java Delivery Replicat reads trail
3. Java adapter classes apply transformations
4. Delivery handler sends transformed output to target integration

## Included Templates

The repository includes starter templates for Big Data Java Adapter configuration:
- `docker/goldengate/dirprm/extract-bigdata.template.prm`
- `docker/goldengate/dirprm/replicat-java-delivery.template.prm`
- `docker/goldengate/dirprm/java-bigdata.properties`

These are templates and must be adjusted to your GoldenGate installation paths and library names.

## Build

Prerequisites:
- Java 8+ compatibility target for adapter runtime
- Gradle 7+

Commands:

```bash
./gradlew shadowJar
./gradlew test
```

Output JAR:

```text
build/libs/gg-adapter-1.0.0-all.jar
```

## Local Docker Environment

```bash
./gradlew shadowJar
docker compose up -d
```

Notes:
- The container image used by `docker-compose.yml` is runtime-specific.
- For Java Adapter delivery, use an Oracle GoldenGate for Big Data compatible image/distribution.

## Deploying the Java Adapter

1. Build the shaded JAR.
2. Place the JAR where GoldenGate can load it.
3. Copy and customize the template PRM/properties files.
4. Configure classpath and transform class IDs in `java-bigdata.properties`.
5. Start Extract and Replicat groups.
6. Validate transformed output on a small test table first.

If RJAVA abends during startup with `DBUTIL-00032` for `gg.handler.jdbc.maxActiveStatementsSpecified`, remove that property from the runtime `docker/goldengate/u02/adapter/java-bigdata.properties` file. The JDBC handler supports `gg.handler.jdbc.maxActiveStatements`, but not the `...Specified` flag.

## Legacy Files

Existing files such as `docker/goldengate/dirprm/extract.prm` and `docker/goldengate/dirprm/replicat.prm` are retained for historical reference and troubleshooting only.

## License

Specify your project license here.
