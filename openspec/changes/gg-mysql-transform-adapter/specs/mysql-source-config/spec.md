## ADDED Requirements

### Requirement: MySQL source connection configured via properties file
The adapter configuration SHALL support the following MySQL connection properties in `gg-adapter.properties`: `mysql.host`, `mysql.port` (default `3306`), `mysql.database` (default `mysql10`), `mysql.user`, `mysql.password`, and `mysql.jdbcParams` (optional extra JDBC URL parameters).

#### Scenario: All required MySQL properties present
- **WHEN** `gg-adapter.properties` contains `mysql.host`, `mysql.database`, `mysql.user`, and `mysql.password`
- **THEN** the adapter SHALL construct a valid JDBC URL of the form `jdbc:mysql://<host>:<port>/<database>?<jdbcParams>` and attempt connection at init time

#### Scenario: Default database name used
- **WHEN** `mysql.database` is absent from the configuration
- **THEN** the adapter SHALL use `mysql10` as the database name

#### Scenario: Required MySQL property missing
- **WHEN** any of `mysql.host`, `mysql.user`, or `mysql.password` is absent from the configuration
- **THEN** the adapter SHALL throw an initialization exception identifying the missing property and prevent the Replicat process from starting

### Requirement: MySQL binary logging enabled for GoldenGate CDC capture
The MySQL server SHALL have binary logging configured with `log_bin=ON`, `binlog_format=ROW`, and `binlog_row_image=FULL` so that GoldenGate Extract can read full before- and after-images of every row change from the binary log.

#### Scenario: MySQL binary log available
- **WHEN** GoldenGate Extract starts and connects to the MySQL instance
- **THEN** it SHALL locate and read from the active binary log file, capturing INSERT, UPDATE, and DELETE operations for all tables in `mysql10`

#### Scenario: Binary logging not enabled
- **WHEN** the MySQL server does not have `log_bin=ON`
- **THEN** GoldenGate Extract SHALL fail to start and log an error indicating binary logging is required

#### Scenario: binlog_format is not ROW
- **WHEN** the MySQL server has `binlog_format` set to `STATEMENT` or `MIXED`
- **THEN** GoldenGate Extract SHALL fail to capture full row images and SHALL log an error; the required format is `ROW` with `binlog_row_image=FULL`

### Requirement: Local development environment provided via Docker
A `docker-compose.yml` SHALL be provided that starts two services: `mysql` (MySQL 8, database `mysql10`, binary logging enabled) and `goldengate` (Oracle GoldenGate container pre-configured to connect to the `mysql` service). The adapter JAR, `gg-adapter.properties`, and the output folder SHALL be mounted into the GoldenGate container via volumes. The output folder volume SHALL be mounted from `./output` in the project root to a location in the GoldenGate container, so that all generated `.sql` files appear in the project's `./output` directory. The MySQL root user password SHALL be `admin` and the default connection user SHALL be `root`.

#### Scenario: Docker Compose environment starts successfully
- **WHEN** `docker compose up` is executed from the project root
- **THEN** both the MySQL and GoldenGate containers SHALL start, MySQL SHALL be accessible on port `3306` with database `mysql10`, user `root`, password `admin`, GoldenGate SHALL connect to MySQL and begin reading the binary log, and the `./output` folder SHALL be mounted for GoldenGate to write transformed SQL files

#### Scenario: Output files written to project output folder
- **WHEN** GoldenGate captures a transaction and the adapter generates a `.sql` file
- **THEN** the file SHALL appear in the project's `./output` directory on the host machine (via the volume mount)

### Requirement: Test table `employeeAccumulatorAllDetails` provisioned in `mysql10` for integration testing
The Docker `init.sql` SHALL create the table `employeeAccumulatorAllDetails_72bb02466cd542efbe2f20383273b1af` in the `mysql10` database. This table is the reference table for all integration and end-to-end tests. It exercises datetime, double, tinyint(1), and varchar column types as well as dot-notation column names (e.g. `` `systemData.CreatedBy` ``) that GoldenGate captures with backtick quoting.

The DDL is:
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

#### Scenario: Test table created at Docker startup
- **WHEN** the MySQL container starts and executes `init.sql`
- **THEN** `SHOW TABLES IN mysql10` SHALL include `employeeAccumulatorAllDetails_72bb02466cd542efbe2f20383273b1af`

#### Scenario: INSERT captured and written as Oracle SQL
- **WHEN** a row is inserted into `employeeAccumulatorAllDetails_72bb02466cd542efbe2f20383273b1af` in the `mysql10` database
- **THEN** GoldenGate Extract SHALL capture the event, the adapter SHALL transform it, and the output `.sql` file SHALL contain a valid Oracle `INSERT INTO mysql10.employeeAccumulatorAllDetails_72bb02466cd542efbe2f20383273b1af (...) VALUES (...);` statement with correctly typed and quoted column values

#### Scenario: UPDATE captured and written as Oracle SQL
- **WHEN** a row in `employeeAccumulatorAllDetails_72bb02466cd542efbe2f20383273b1af` is updated
- **THEN** the output `.sql` file SHALL contain a valid Oracle `UPDATE ... SET ... WHERE ...;` statement using after-image values in SET and before-image values in WHERE

#### Scenario: DELETE captured and written as Oracle SQL
- **WHEN** a row in `employeeAccumulatorAllDetails_72bb02466cd542efbe2f20383273b1af` is deleted
- **THEN** the output `.sql` file SHALL contain a valid Oracle `DELETE FROM mysql10.employeeAccumulatorAllDetails_72bb02466cd542efbe2f20383273b1af WHERE _id='<value>';` statement

#### Scenario: dot-notation column names handled correctly
- **WHEN** GoldenGate delivers an operation for this table containing columns like `systemData.CreatedBy`
- **THEN** the adapter SHALL use the column name as returned by GoldenGate (with the dot preserved) and truncation rules SHALL apply; no error SHALL be thrown due to the dot character in the name

### Requirement: GoldenGate Extract captures all tables from the MySQL source schema
The GoldenGate Extract parameter file SHALL be configured with `TABLE <schema>.*;` to capture all tables in the MySQL source database schema. The adapter SHALL not require table names to be enumerated in `gg-adapter.properties`.

#### Scenario: New table added to MySQL source schema
- **WHEN** a new table is added to the MySQL source schema and GoldenGate begins capturing its operations
- **THEN** the adapter SHALL process that table's operations using the `DefaultTransformer` without any configuration change

#### Scenario: Specific table excluded from capture
- **WHEN** a table is listed in the GoldenGate Extract `TABLEEXCLUDE` directive
- **THEN** the adapter SHALL never receive operations for that table and no output file SHALL be created for it

### Requirement: MySQL password is not logged
The adapter SHALL never write the MySQL password to any log file, GoldenGate trace, or standard output.

#### Scenario: Adapter logs connection details
- **WHEN** the adapter logs MySQL connection details at startup
- **THEN** the log entry SHALL include host, port, and database name but SHALL redact (mask) the password field

### Requirement: Output directory configured via properties file pointing to project folder
The adapter SHALL read the output folder path from the `output.dir` property in `gg-adapter.properties`. The path SHALL resolve to a directory within the project workspace (e.g., `./output` for local development or an absolute path on the GoldenGate container). In Docker, the output folder SHALL be volume-mounted from `./output` in the project root so that generated `.sql` files are accessible on the host machine.

#### Scenario: output.dir property set to project-relative path
- **WHEN** `output.dir` is set to `./output` or `/app/output` (in Docker) in `gg-adapter.properties`
- **THEN** the `FileOutputWriter` SHALL write all transformed records to files within that directory, and the files SHALL be accessible in the project's `./output` directory on the host

#### Scenario: output.dir property missing
- **WHEN** `output.dir` is absent from the properties file
- **THEN** the adapter SHALL throw an initialization exception identifying the missing property
