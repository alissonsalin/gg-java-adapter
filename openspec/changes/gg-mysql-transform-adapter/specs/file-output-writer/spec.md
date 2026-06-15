## ADDED Requirements

### Requirement: Writer serializes TransformedRecord as an Oracle SQL statement and appends to output file
The `FileOutputWriter` SHALL serialize each `TransformedRecord` as a single Oracle SQL DML statement corresponding to the operation type (INSERT, UPDATE, or DELETE) and append it to a file in the configured output directory. Each statement SHALL end with a semicolon (`;`) and a newline character (`\n`). All SQL statements SHALL conform to Oracle SQL syntax standards.

#### Scenario: INSERT record written successfully
- **WHEN** the writer receives a `TransformedRecord` with operation type INSERT
- **THEN** it SHALL append a valid Oracle `INSERT INTO <schema>.<table> (<col1>, <col2>, ...) VALUES (<val1>, <val2>, ...);` statement to the current output file and return without error

#### Scenario: UPDATE record written successfully
- **WHEN** the writer receives a `TransformedRecord` with operation type UPDATE
- **THEN** it SHALL append a valid Oracle `UPDATE <schema>.<table> SET <col1>=<val1>, <col2>=<val2>, ... WHERE <pkCol>=<pkVal>;` statement to the output file; if no primary key is identifiable the WHERE clause SHALL use all before-image column values

#### Scenario: DELETE record written successfully
- **WHEN** the writer receives a `TransformedRecord` with operation type DELETE
- **THEN** it SHALL append a valid Oracle `DELETE FROM <schema>.<table> WHERE <pkCol>=<pkVal>;` statement to the output file; if no primary key is identifiable the WHERE clause SHALL use all before-image column values

#### Scenario: Output directory does not exist at startup
- **WHEN** the configured output directory does not exist when the writer is initialized
- **THEN** the writer SHALL create all necessary parent directories or throw an initialization exception if creation fails

### Requirement: String and date values are properly escaped and quoted in SQL output
The writer SHALL quote character, date, and timestamp column values with single quotes in generated SQL statements, escape any single-quote characters inside values as `''` (two single quotes) per Oracle SQL standards, and write numeric values unquoted.

#### Scenario: String value containing a single quote
- **WHEN** a column value contains a single-quote character (e.g., `O'Brien`)
- **THEN** the generated SQL SHALL escape it as `O''Brien` inside the quoted literal

#### Scenario: NULL column value
- **WHEN** a column value is null
- **THEN** the generated SQL SHALL use the unquoted keyword `NULL` for that column

#### Scenario: Numeric column value
- **WHEN** a column value is numeric (INTEGER, NUMBER, FLOAT, etc.)
- **THEN** the generated SQL SHALL write the value without surrounding single quotes

### Requirement: Output files are named per table with a timestamp
Output files SHALL be named using the pattern `<tableName>_<yyyyMMdd_HHmmss>.sql`, where the timestamp is set when the file is first created.

#### Scenario: First record for a table
- **WHEN** the writer receives a `TransformedRecord` for a table that has no open output file
- **THEN** it SHALL create a new file named `<tableName>_<timestamp>.sql` in the output directory

#### Scenario: Subsequent records for the same table
- **WHEN** the writer receives additional `TransformedRecord` objects for the same table within the same rotation window
- **THEN** it SHALL append all SQL statements to the existing open file without creating a new one

### Requirement: Files are rotated by configurable record count
The writer SHALL rotate (close and open a new file) for a given table's output file when the number of records written to that file reaches the configurable `rotation.maxRecords` property (default: 10 000).

#### Scenario: Record count reaches rotation threshold
- **WHEN** the number of records written to the current file for a table equals `rotation.maxRecords`
- **THEN** the writer SHALL close that file and open a new file with a new timestamp in its name for subsequent records

#### Scenario: Custom rotation threshold configured
- **WHEN** `rotation.maxRecords` is set to a value N in the properties file
- **THEN** files SHALL be rotated after exactly N records

### Requirement: Write failures cause adapter to abend cleanly
If a file write operation fails (e.g., disk full, permission denied), the writer SHALL log the error using GoldenGate's native logger and re-throw the exception so the GoldenGate Replicat process can abend rather than silently dropping records.

#### Scenario: IOException during record write
- **WHEN** an `IOException` occurs while appending a statement to the output file
- **THEN** the writer SHALL log the full exception detail to GoldenGate's logger and propagate the exception to the adapter's event handler
