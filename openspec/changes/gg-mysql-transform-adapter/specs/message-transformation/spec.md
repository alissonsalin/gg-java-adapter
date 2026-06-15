## ADDED Requirements

### Requirement: Table name is transformed with a "gh_" prefix and truncated to 34 characters
Every transformer SHALL derive the output table name used in the `TransformedRecord` by applying these two steps **in order**:
1. **Prepend** the fixed prefix `gh_` to the original table name.
2. **Truncate** the result to a maximum of 34 characters.

The transformed table name is stored in `TransformedRecord` and used in every generated Oracle SQL DML statement. The original (untransformed) table name is used only for `TransformerRegistry` lookup and output file naming.

#### Scenario: Table name after prefix fits within 34 characters
- **WHEN** the original table name is short enough that `gh_` + name is 34 characters or fewer
- **THEN** the `TransformedRecord` SHALL store `gh_<originalName>` unchanged as the output table name

#### Scenario: Table name after prefix exceeds 34 characters
- **WHEN** prefixing produces a string longer than 34 characters
- **THEN** the `TransformedRecord` SHALL store only the first 34 characters of `gh_<originalName>`

#### Scenario: Test table name transformation
- **WHEN** the original table name is `employeeAccumulatorAllDetails_72bb02466cd542efbe2f20383273b1af`
- **THEN** the output table name SHALL be `gh_employeeAccumulatorAllDeta` (first 34 characters of `gh_employeeAccumulatorAllDetails_72bb02466cd542efbe2f20383273b1af`)

#### Scenario: Transformed table name used in Oracle SQL output
- **WHEN** the `OracleSqlSerializer` generates a DML statement for any operation
- **THEN** the `<schema>.<table>` token in the statement SHALL use the transformed table name (with `gh_` prefix, truncated to 34 chars), not the original MySQL table name

### Requirement: TransformerRegistry dispatches by table name
The system SHALL maintain a `TransformerRegistry` that maps table names (case-insensitive) to `TableTransformer` implementations. The registry SHALL include a `DefaultTransformer` that handles all tables with no explicit mapping.

#### Scenario: Table has a registered transformer
- **WHEN** the registry receives a table name that matches a registered `TableTransformer`
- **THEN** it SHALL return that specific transformer instance

#### Scenario: Table has no registered transformer
- **WHEN** the registry receives a table name with no matching entry
- **THEN** it SHALL return the `DefaultTransformer` instance

### Requirement: Transformation produces a structured output record for Oracle SQL generation
Every `TableTransformer` SHALL convert a GoldenGate `DsOperation` (containing operation type, table name, before-image and after-image column values) into a `TransformedRecord` value object containing: operation type (INSERT/UPDATE/DELETE), table name, source schema name, ISO-8601 timestamp, after-image column map, before-image column map (for UPDATE/DELETE WHERE clauses), and column metadata (name, JDBC type) needed to produce correctly typed Oracle SQL literals.

#### Scenario: INSERT operation transformation
- **WHEN** a `TableTransformer` receives a DsOperation of type INSERT
- **THEN** the resulting `TransformedRecord` SHALL contain operation type `INSERT`, the after-image column values with their JDBC types, and a valid ISO-8601 timestamp; the before-image map SHALL be empty

#### Scenario: UPDATE operation transformation
- **WHEN** a `TableTransformer` receives a DsOperation of type UPDATE
- **THEN** the resulting `TransformedRecord` SHALL contain operation type `UPDATE`, the after-image column values (new values) with their JDBC types, the before-image column values (for WHERE clause generation), and a valid ISO-8601 timestamp

#### Scenario: DELETE operation transformation
- **WHEN** a `TableTransformer` receives a DsOperation of type DELETE
- **THEN** the resulting `TransformedRecord` SHALL contain operation type `DELETE`, the before-image column values with their JDBC types (used in the WHERE clause), and a valid ISO-8601 timestamp; the after-image map SHALL be empty

### Requirement: DefaultTransformer handles any table without configuration
The `DefaultTransformer` SHALL process any `DsOperation` regardless of table name by passing all column values through without modification.

#### Scenario: Unknown table processed by DefaultTransformer
- **WHEN** a DsOperation arrives for a table not registered in the registry
- **THEN** the `DefaultTransformer` SHALL produce a `TransformedRecord` with all column values mapped by their column names as returned by GoldenGate, with no data loss

### Requirement: Null and empty column values are handled safely
Transformers SHALL treat null column values and empty strings as distinct states and preserve them in the output record.

#### Scenario: Column with null value
- **WHEN** a DsOperation contains a column with a null value
- **THEN** the `TransformedRecord` SHALL include that column with a null value (not omitted, not empty string)

#### Scenario: Column with empty string value
- **WHEN** a DsOperation contains a column with an empty string value
- **THEN** the `TransformedRecord` SHALL include that column with an empty string value (not null)

### Requirement: Column names are truncated to 30 characters
Every transformer SHALL truncate each column name to a maximum of 30 characters before storing it in the `TransformedRecord`. If two column names become identical after truncation, the transformer SHALL append a numeric suffix (`_2`, `_3`, etc.) to the later duplicates to ensure uniqueness within the record.

#### Scenario: Column name within the 30-character limit
- **WHEN** a column name has 30 characters or fewer
- **THEN** the `TransformedRecord` SHALL store the column name unchanged

#### Scenario: Column name exceeds 30 characters
- **WHEN** a column name has more than 30 characters
- **THEN** the `TransformedRecord` SHALL store only the first 30 characters of that column name

#### Scenario: Truncation produces duplicate column names
- **WHEN** two or more column names truncate to the same 30-character prefix
- **THEN** the first occurrence SHALL keep the truncated name and each subsequent duplicate SHALL have a numeric suffix appended (e.g., `VERY_LONG_COLUMN_NAME_TRUNCA_2`) such that all column names in the record are unique

### Requirement: Column values are truncated to 4000 characters
Every transformer SHALL truncate each string column value to a maximum of 4000 characters before storing it in the `TransformedRecord`. Non-string values (numeric, date, boolean) SHALL not be truncated. Null values SHALL remain null and SHALL not be truncated.

#### Scenario: String value within the 4000-character limit
- **WHEN** a string column value has 4000 characters or fewer
- **THEN** the `TransformedRecord` SHALL store the value unchanged

#### Scenario: String value exceeds 4000 characters
- **WHEN** a string column value has more than 4000 characters
- **THEN** the `TransformedRecord` SHALL store only the first 4000 characters of that value

#### Scenario: Non-string value is not truncated
- **WHEN** a column value is numeric, boolean, or a date/timestamp type
- **THEN** the `TransformedRecord` SHALL store the full value without any truncation

#### Scenario: Null value is not affected by truncation
- **WHEN** a column value is null
- **THEN** the `TransformedRecord` SHALL store null regardless of the truncation rules
