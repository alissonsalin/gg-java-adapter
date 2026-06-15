## ADDED Requirements

### Requirement: Adapter initializes via GoldenGate JVM callback
The adapter SHALL implement the GoldenGate Java User Exit callback interface (`com.goldengate.atg.datasource.AbstractDataSourceListener` or equivalent) and register itself so GoldenGate invokes it for every captured operation.

#### Scenario: Successful adapter initialization
- **WHEN** the GoldenGate Replicat process starts with the adapter JAR on its classpath and the adapter class referenced in the parameter file
- **THEN** the adapter's `init` method SHALL be called once before any records are processed, and the adapter SHALL log a startup message to GoldenGate's native logger

#### Scenario: Adapter shuts down cleanly
- **WHEN** the GoldenGate Replicat process stops or abends
- **THEN** the adapter's `destroy` (or equivalent shutdown) callback SHALL be invoked, all open file handles SHALL be flushed and closed, and no data loss SHALL occur for records already processed

### Requirement: Adapter loads configuration at startup
The adapter SHALL read a properties file (default name `gg-adapter.properties`) from the GoldenGate working directory, or from a path specified by the JVM system property `gg.adapter.config`.

#### Scenario: Configuration file found
- **WHEN** `gg-adapter.properties` exists in the working directory at init time
- **THEN** the adapter SHALL load all properties from that file without error

#### Scenario: Configuration file missing
- **WHEN** no properties file is found at the resolved path
- **THEN** the adapter SHALL throw an initialization exception and prevent the Replicat process from starting, logging the missing path

### Requirement: Adapter handles every captured operation
The adapter SHALL receive and process every INSERT, UPDATE, and DELETE operation delivered by GoldenGate for all tables in the configured MySQL source schema.

#### Scenario: Operation received for a known table
- **WHEN** GoldenGate delivers a DsOperation for a table that has a registered transformer
- **THEN** the adapter SHALL invoke that table's transformer and pass the result to the file output writer

#### Scenario: Operation received for an unknown table
- **WHEN** GoldenGate delivers a DsOperation for a table with no registered transformer
- **THEN** the adapter SHALL invoke the DefaultTransformer and pass the result to the file output writer without error
