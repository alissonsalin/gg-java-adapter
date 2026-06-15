# GG Message Flow Explained

This document summarizes the questions raised during this work and explains, in plain language, how a GoldenGate message is read, converted, transformed, and delivered by this adapter.

For full installation and operational setup (build, Docker, GoldenGate configuration, JAR installation, and cross-schema delivery), see [INSTALLATION_GUIDE_COMPLETE_FLOW.md](INSTALLATION_GUIDE_COMPLETE_FLOW.md).

## What You Asked For

You asked for:

1. A simple explanation of how a trail message is converted.
2. How the code understands the column names using metadata.
3. How GoldenGate delivers the message end to end.
4. How metadata is fetched.
5. The complete flow, including timing metrics.

## The Short Version

GoldenGate does not deliver the row as plain text with column names inside it, and the jar does not receive JSON as input.

It works like this:

1. GoldenGate writes raw trail bytes.
2. GoldenGate parses those bytes into a structured operation object.
3. The jar receives that operation object plus metadata.
4. The jar reads column names from metadata, applies transformations, and then writes JSON.

Important correction:

- The jar does not receive JSON as input.
- The jar receives a GoldenGate operation object that already contains the parsed row data and metadata.
- The JSON is produced later by the formatter after transformations are applied.

## Deep Detail

The important idea is that the message is handled in layers.

### Layer 1: Raw trail bytes

The trail contains encoded bytes, not readable column names.

In the sample hex dump, the bytes include values such as:

- `emp-cdc-test-004`
- `admin_user`
- `reviewer_user`
- `2026-06-13 10:00:00`
- `2026-06-13 15:30:00`
- `CLIENT_123`

### Layer 2: GoldenGate metadata

GoldenGate already knows the table definition.

That means it knows:

- which table the record belongs to
- how many columns there are
- which index belongs to which column name
- which column is a date, number, string, or binary field

### Layer 3: Java operation object

The jar does not work directly on raw hex text.

It receives a GoldenGate operation object that already contains:

- table name
- schema name
- operation type
- column values
- column metadata

So the input to the jar is not JSON. The input is the parsed GoldenGate operation.

### Layer 4: Transformation result

The adapter then:

- prefixes the table name with `gh_`
- truncates long table and column names
- truncates long string values to 4000 characters
- preserves null values
- keeps before/after images depending on the operation type

### Layer 5: JSON delivery

After transformation, the formatter writes JSON and GoldenGate can deliver that output downstream.

## Real Message Received By The Jar

The jar receives a parsed GoldenGate operation object, not the raw hex bytes and not JSON.

So the input format is:

- a `DsOperation`-style object from GoldenGate
- with table metadata attached
- with the row values already parsed into column order

That means the jar sees a structured record object, not a text blob.

The real input to the jar looks conceptually like this:

```text
DsOperation
    tableName = mysql10.employeeAccumulatorAllDetails_72bb02466cd542efbe2f20383273b1af
    schemaName = mysql10
    operationType = INSERT
    tableMetaData =
        0: _id (T_Character)
        1: systemData.CreatedBy (T_Character)
        2: systemData.LastModifiedBy (T_Character)
        3: systemData.DateCreated (T_DateTime)
        4: systemData.LastModified (T_DateTime)
        5: systemData.ClientID (T_Character)
        ...
    record =
        after[0] = emp-cdc-test-004
        after[1] = admin_user
        after[2] = reviewer_user
        after[3] = 2026-06-13 10:00:00
        after[4] = 2026-06-13 15:30:00
        after[5] = CLIENT_123
        ...
```

The important part is that the operation already has the row values and metadata attached when your Java code receives it.

In plain words: the jar receives an object, not a hex dump and not JSON.

## Raw Hex Dump Example

This is the raw trail-style hex input before decoding:

```text
0000 1400 0000 1000 656d 702d 6364 632d 7465 7374 | ........emp-cdc-test
2d30 3034 0100 0e00 0000 0a00 6164 6d69 6e5f 7573 | -004........admin_us
6572 0200 1100 0000 0d00 7265 7669 6577 6572 5f75 | er........reviewer_u
7365 7203 0015 0000 0032 3032 362d 3036 2d31 3320 | ser......2026-06-13
3130 3a30 303a 3030 0400 1500 0000 3230 3236 2d30 | 10:00:00......2026-0
362d 3133 2031 353a 3330 3a30 3005 000e 0000 000a | 6-13 15:30:00.......
0043 4c49 454e 545f 3132 3306 000e 0000 000a 0050 | .CLIENT_123........P
```

What it means in plain words:

- `656d 702d 6364 632d 7465 7374` is part of `emp-cdc-test`
- `2d30 3034` completes `emp-cdc-test-004`
- later byte groups carry `admin_user`, `reviewer_user`, the dates, and `CLIENT_123`
- the code reads these values in column order, then metadata gives the real column names

So this hex block is the raw trail input. The jar does not receive this text directly; GoldenGate parses it before your Java code runs.

The JSON below is the transformed output the jar produces after it understands the metadata and applies the rules.

```json
{
    "type": "OPERATION",
    "operationType": "INSERT",
    "transformedTableName": "gh_employeeAccumulatorAllDetails_7",
    "transformedSchemaName": "mysql10",
    "after": {
        "systemData.CreatedBy": "admin_user",
        "systemData.ClientID": "CLIENT_123",
        "_id": "emp-cdc-test-004",
        "systemData.DateCreated": "26-06-13 10:00:00",
        "systemData.LastModified": "26-06-13 15:30:00",
        "systemData.LastModifiedBy": "reviewer_user"
    }
}
```

## What The Jar Sees Before Conversion

Before conversion, the jar sees the operation as a structured record, not as a hex string.

It effectively sees:

- table: `employeeAccumulatorAllDetails_72bb02466cd542efbe2f20383273b1af`
- schema: `mysql10`
- operation: `INSERT`
- values in column order
- metadata for each column index

Not JSON.

JSON only appears after `TransformationFormatterAdapter` serializes the transformed record.

That is why the code can say “column 0 is `_id`” and “column 1 is `systemData.CreatedBy`”.

## Complete Flow

```mermaid
flowchart LR
    A[MySQL row change] --> B[GoldenGate Extract]
    B --> C[Trail record bytes]
    C --> D[GoldenGate reads table metadata]
    D --> E[Operation object with table + columns]
    E --> F[Java adapter reads values]
    F --> G[DefaultTransformer applies rules]
    G --> H[TransformationFormatterAdapter writes JSON]
    H --> I[GoldenGate delivers to target]
```

## How The Message Is Converted

Using the sample hex dump, GoldenGate reads the data in column order.

The raw bytes are not the final values yet. They are decoded into values like:

- `_id = emp-cdc-test-004`
- `systemData.CreatedBy = admin_user`
- `systemData.LastModifiedBy = reviewer_user`
- `systemData.DateCreated = 2026-06-13 10:00:00`
- `systemData.LastModified = 2026-06-13 15:30:00`
- `systemData.ClientID = CLIENT_123`

The example flow in this repo does this in two steps:

1. Decode the raw hex dump into column values.
2. Build a real GoldenGate `DsOperation` object from those values.

## How Column Names Are Understood

Column names do not come from the bytes alone.

They come from metadata.

The metadata path is:

1. GoldenGate knows the table name.
2. GoldenGate knows the table definition and column order.
3. Your code asks for the table metadata.
4. Your code reads each column name by index.

In this repo, that happens in [DefaultTransformer.java](src/main/java/com/gg/adapter/transform/DefaultTransformer.java) when it calls:

- `getTableMetaData()`
- `getColumnName(i)`
- `getColumnMetaData(i)`
- `getAfterValue(i)` or `getBeforeValue(i)`

That is the point where the code maps:

- column index 0 to `_id`
- column index 1 to `systemData.CreatedBy`
- column index 2 to `systemData.LastModifiedBy`
- and so on

## How The Adapter Applies Transformations

Once the message is decoded and the column names are known:

1. `GGAdapterHandler` receives the operation.
2. `DefaultTransformer` turns it into a transformed record.
3. Table names are prefixed with `gh_` and truncated when needed.
4. Column names are truncated to the configured maximum length.
5. String values are truncated to 4000 characters.
6. `TransformationFormatterAdapter` serializes the transformed record to JSON.

That JSON is what GoldenGate can pass onward in the Java delivery flow.

## How GoldenGate Delivers The Message

The delivery path is:

1. Extract captures source changes.
2. Extract writes trail data.
3. Java Delivery Replicat or formatter reads the trail.
4. Java adapter converts and transforms the record.
5. The formatted output is delivered to the downstream target.

So GoldenGate is not delivering raw bytes directly to the target. It is delivering a parsed operation that your Java code has already transformed.

## Where Metadata Is Fetched

Metadata is fetched from the GoldenGate operation object.

In practice, the adapter uses reflection on the operation to get:

- the table name
- the table metadata
- the column metadata
- the operation type

That is how the code knows the right column names even when the trail message itself only contains ordered values.

## Timing Metrics

The performance numbers and derived capacity estimates are kept in [GG_MESSAGE_FLOW_METRICS.md](GG_MESSAGE_FLOW_METRICS.md).

That file contains the measured warmup and post-warmup timings, the per-message estimates, and the 500M-message capacity scenarios discussed during this work.

This means the heavy work is not the Java mapping itself. Most of the cost comes from the very first cold run and the environment around GoldenGate, not the actual field conversion logic.

## Important Note

The runnable test harness in this repo is a local simulation of the real flow.

It proves the conversion and transformation logic, but the exact runtime in GoldenGate can be higher because of:

- trail I/O
- replication overhead
- logging
- target delivery work

## Relevant Files

- [DefaultTransformer.java](src/main/java/com/gg/adapter/transform/DefaultTransformer.java)
- [TransformationFormatterAdapter.java](src/main/java/com/gg/adapter/format/TransformationFormatterAdapter.java)
- [GGAdapterHandler.java](src/main/java/com/gg/adapter/GGAdapterHandler.java)

## In Plain English

If you want the shortest explanation possible:

GoldenGate reads the row bytes, matches them to the table definition, gives your jar a real operation object, your code finds the column names from metadata, then your transformer changes the values and writes JSON for delivery.
