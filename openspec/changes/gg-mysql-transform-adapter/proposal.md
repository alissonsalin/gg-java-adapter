## Why

Oracle GoldenGate does not natively support complex, table-aware message transformations before routing CDC events to downstream file-based targets. A dedicated Java adapter is needed to intercept GoldenGate operation records, apply per-table transformation logic against a MySQL source database, and write the transformed output to a local folder.

## What Changes

- Introduce a GoldenGate Java Compute (UserExit) adapter that hooks into the GoldenGate Replicat/Extract pipeline.
- The adapter applies configurable transformation logic for every table captured from a MySQL source database.
- Transformed messages are serialized and written to a configurable output folder.
- GoldenGate Extract/Replicat is configured to call the Java adapter for all replicated tables.
- No data is written to a target database — file output is the only sink.

## Capabilities

### New Capabilities

- `gg-adapter-core`: Java adapter bootstrap — GoldenGate UserExit/JVM integration, lifecycle hooks (init, process, shutdown), and configuration loading.
- `message-transformation`: Per-table transformation engine that maps GoldenGate operation records (INSERT/UPDATE/DELETE) into a structured output format for any table in the MySQL source database.
- `file-output-writer`: Component that receives transformed messages and writes them to a configured output folder, handling file naming, rotation, and error handling.
- `mysql-source-config`: Configuration and connectivity settings for GoldenGate to connect against a MySQL database (JDBC connection parameters, schema/table capture rules).

### Modified Capabilities

## Impact

- **New Java project**: GoldenGate Java adapter (`gg-java-adapter`) implementing the `com.goldengate.atg.datasource.UserExitDataSource` or equivalent JVM callback interface.
- **GoldenGate configuration**: Extract/Replicat parameter files must reference the Java adapter JAR and specify MySQL source connection details.
- **Dependencies**: Oracle GoldenGate Java SDK, MySQL JDBC driver (`mysql-connector-j`), build tool (Maven or Gradle).
- **Output**: Transformed records written as files to a folder path specified in adapter configuration; no database target required.
- **Scope**: Adapter handles all tables in the connected MySQL database dynamically — no per-table hard-coding.
