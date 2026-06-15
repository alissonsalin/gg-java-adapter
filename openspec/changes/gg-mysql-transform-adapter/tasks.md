## 1. Project Scaffolding

- [x] 1.1 Create Gradle project structure: `src/main/java`, `src/test/java`, `src/main/resources`
- [x] 1.2 Add `build.gradle` (or `build.gradle.kts`) with GoldenGate Java SDK, MySQL Connector/J, and `com.github.johnrengelman.shadow` plugin dependencies
- [x] 1.3 Configure Shadow plugin to produce a fat JAR and relocate `com.mysql` package to avoid classpath conflicts
- [x] 1.4 Add `.gitignore`, `README.md` with build and deployment instructions

## 2. Configuration Loading

- [x] 2.1 Implement `AdapterConfig` class that reads `gg-adapter.properties` from working directory or `gg.adapter.config` JVM system property
- [x] 2.2 Validate required properties (`mysql.host`, `mysql.database`, `mysql.user`, `mysql.password`, `output.dir`) and throw descriptive `IllegalStateException` for any missing property
- [x] 2.3 Implement `rotation.maxRecords` property with default value of 10 000
- [x] 2.4 Ensure `mysql.password` is never written to logs (redact in any `toString` or log output)
- [x] 2.5 Write unit tests for `AdapterConfig` covering missing properties and defaults

## 3. Transformation Model

- [x] 3.1 Define `TransformedRecord` value object (operation type, table name, schema name, ISO-8601 timestamp, after-image `Map<String, ColumnValue>`, before-image `Map<String, ColumnValue>`, column JDBC type metadata)
- [x] 3.2 Define `TableTransformer` interface with `transform(DsOperation op) : TransformedRecord` method
- [x] 3.3 Implement `DefaultTransformer` that maps all column names to their values without modification, preserving null vs. empty string distinction
- [x] 3.4 Implement table-name transformation: prepend `gh_` prefix then truncate the result to 34 characters; store transformed name in `TransformedRecord`
- [x] 3.5 Implement column-name truncation: truncate to 30 characters and append numeric suffix (`_2`, `_3`, …) to resolve duplicates introduced by truncation
- [x] 3.6 Implement column-value truncation: truncate string values to 4000 characters; leave numeric, boolean, date, and null values unchanged
- [x] 3.7 Implement `TransformerRegistry` with case-insensitive table-name lookup and `DefaultTransformer` fallback
- [x] 3.8 Write unit tests for `TransformerRegistry` dispatch (known table, unknown table)
- [x] 3.9 Write unit tests for `DefaultTransformer` covering INSERT, UPDATE, DELETE, null columns, empty string columns, and correct before/after image population
- [x] 3.10 Write unit tests for table-name transformation: short name → `gh_<name>` unchanged; long name → truncated to 34 chars; test table `employeeAccumulatorAllDetails_72bb02466cd542efbe2f20383273b1af` → `gh_employeeAccumulatorAllDeta`
- [x] 3.11 Write unit tests for column-name truncation: name ≤30 chars unchanged, name >30 chars truncated, duplicate names after truncation resolved with suffix
- [x] 3.12 Write unit tests for column-value truncation: string ≤4000 unchanged, string >4000 truncated, numeric/date/boolean not truncated, null not affected

## 4. File Output Writer

- [x] 4.1 Implement `FileOutputWriter` that accepts a configured output directory and `maxRecords` rotation threshold
- [x] 4.2 Implement per-table file management: open new file on first record, reuse open file for subsequent records of the same table
- [x] 4.3 Implement file naming: `<tableName>_<yyyyMMdd_HHmmss>.sql`
- [x] 4.4 Implement `OracleSqlSerializer` that renders `TransformedRecord` as an Oracle SQL DML statement: `INSERT INTO` for INSERT, `UPDATE ... SET ... WHERE` for UPDATE, `DELETE FROM ... WHERE` for DELETE
- [x] 4.5 Implement Oracle SQL value quoting: single-quote strings/dates (escaping internal `'` as `''`), write numerics unquoted, render null as unquoted `NULL`
- [x] 4.6 Implement record-count-based file rotation: close current file and open a new one when `maxRecords` is reached
- [x] 4.7 Ensure output directory is created at init time if it does not exist; throw init exception if creation fails
- [x] 4.8 Implement clean shutdown: flush and close all open file handles in the `close()` method
- [ ] 4.9 Implement error handling: catch `IOException`, log via GoldenGate logger, and re-throw as `DataSourceException`
- [x] 4.10 Write unit tests for file creation, Oracle SQL statement format (INSERT/UPDATE/DELETE), value quoting/escaping, rotation after N records, and IOException propagation

## 5. GoldenGate Adapter Core

- [x] 5.1 Implement `GGAdapterHandler` extending `AbstractDataSourceListener` (or equivalent GoldenGate JUE base class)
- [x] 5.2 Implement `init` callback: load `AdapterConfig`, build `TransformerRegistry`, initialize `FileOutputWriter`, log startup message
- [x] 5.3 Implement `operationAdded` (or equivalent) callback: look up transformer, transform operation, write to file
- [x] 5.4 Implement `destroy` callback: invoke `FileOutputWriter.close()` to flush and close all open files
- [x] 5.5 Wire `AdapterConfig` MySQL JDBC URL construction and verify it matches the expected pattern `jdbc:mysql://<host>:<port>/<database>`
- [x] 5.6 Write integration test (using a mock GoldenGate event) exercising the full path: event → transformer → file output

## 6. MySQL Source Configuration & Docker Environment

- [x] 6.1 Document required GoldenGate Extract parameter file snippet (`TABLE mysql10.*;`, `SOURCEDB mysql10@mysql:3306`, `CUSUREXIT` / `JAVAWRITER` block) in `README.md`
- [x] 6.2 Provide a sample `gg-adapter.properties` file with all supported properties and their descriptions (include `mysql.database=mysql10` and `output.dir=./output`)
- [x] 6.3 Document how to add a custom `TableTransformer` for a specific table and register it in `TransformerRegistry`
- [x] 6.4 Create `docker-compose.yml` with three volume mounts: adapter JAR, `gg-adapter.properties`, and the project's `./output` directory (mounted as `/app/output` in the container)
- [x] 6.5 Create `docker/mysql/my.cnf` (or Docker environment variables) setting `log_bin=ON`, `binlog_format=ROW`, `binlog_row_image=FULL`, `server-id=1`
- [x] 6.6 Create `docker/mysql/init.sql` that creates the `mysql10` database, grants all privileges to `root`@`%` identified by `admin`, grants `REPLICATION SLAVE` and `REPLICATION CLIENT` to `root`, and creates the test table
  ```sql
  CREATE TABLE employeeAccumulatorAllDetails_72bb02466cd542efbe2f20383273b1af (
    `_id`                              varchar(36)  NOT NULL,
    `systemData.CreatedBy`             varchar(255) DEFAULT NULL,
    `systemData.LastModifiedBy`        varchar(255) DEFAULT NULL,
    `systemData.DateCreated`           datetime     DEFAULT NULL,
    `systemData.LastModified`          datetime     DEFAULT NULL,
    `systemData.ClientID`              varchar(255) DEFAULT NULL,
    `systemData.Context`               varchar(255) DEFAULT NULL,
    `systemData.ActorAuditld`          varchar(255) DEFAULT NULL,
    `systerData.Transactionld`         varchar(36)  DEFAULT NULL,
    `systemData.DeletedBy`             varchar(255) DEFAULT NULL,
    `record_effective_start_date`      datetime     DEFAULT NULL,
    `record_effective_end_date`        datetime     DEFAULT NULL,
    `codeKey6d11`                      varchar(36)  DEFAULT NULL,
    `codeName0736`                     varchar(255) DEFAULT NULL,
    `categorybc07`                     varchar(36)  DEFAULT NULL,
    `accumulatorTypec92b`              varchar(36)  DEFAULT NULL,
    `amount5a01`                       double       DEFAULT NULL,
    `calculatedFromAmount6584`         double       DEFAULT NULL,
    `accumulatorBalance7d75`           double       DEFAULT NULL,
    `employerPaid19cb`                 tinyint(1)   DEFAULT NULL,
    `unitecb8`                         varchar(255) DEFAULT NULL,
    `clientFactorKey69ce`              varchar(36)  DEFAULT NULL,
    `asOfDate74e9`                     datetime     DEFAULT NULL,
    `payrollProfileKey75f7`            varchar(36)  DEFAULT NULL,
    `periodkey7dd5`                    varchar(36)  DEFAULT NULL,
    `subjectWageAmount5ce1`            double       DEFAULT NULL,
    `sequence009f`                     double       DEFAULT NULL,
    `isLatest0558`                     tinyint(1)   DEFAULT NULL,
    PRIMARY KEY (`_id`)
  );
  ```
- [ ] 6.7 Create `Dockerfile` (or use official GoldenGate image) for the GoldenGate service; mount the adapter fat JAR and `gg-adapter.properties` via volume
- [ ] 6.8 Add GoldenGate Extract parameter file (`dirprm/extract.prm`) to the Docker image: configure `SOURCEDB mysql10@mysql:3306`, `TABLE mysql10.*;`
- [ ] 6.9 Verify `docker compose up` starts both containers cleanly and GoldenGate Extract begins reading the MySQL binary log
- [ ] 6.10 Write integration test: INSERT a row into `employeeAccumulatorAllDetails_72bb02466cd542efbe2f20383273b1af`, verify output `.sql` file contains a correct Oracle `INSERT INTO` statement with all 28 columns
- [ ] 6.11 Write integration test: UPDATE a row, verify output `.sql` file contains a correct Oracle `UPDATE ... SET ... WHERE` statement
- [ ] 6.12 Write integration test: DELETE a row, verify output `.sql` file contains a correct Oracle `DELETE FROM ... WHERE _id='<value>'` statement
- [ ] 6.13 Write integration test: verify dot-notation column names (e.g. `systemData.CreatedBy`) appear in generated SQL without errors

## 7. Build & Deployment Verification

- [x] 7.1 Run `./gradlew shadowJar` and verify the fat JAR is produced without classpath conflicts
- [x] 7.2 Verify all unit tests pass (`./gradlew test`)
- [x] 7.3 Create the `./output` directory in the project root; verify it is included in `.gitignore`
- [ ] 7.4 Perform a manual end-to-end smoke test: start `docker compose up`, replicate sample records from MySQL, confirm `.sql` files appear in the project's `./output` directory containing valid Oracle INSERT/UPDATE/DELETE statements
