# GoldenGate Configuration for Java Transformation Adapter

## Overview

The GoldenGate adapter is now configured to:
1. **Capture** CDC events from source MySQL
2. **Transform** records using Java transformation logic
3. **Apply** to target MySQL database (different schema)

All transformation happens in Java. GoldenGate handles replication coordination and apply.

---

## Configuration Files

### 1. **extract.prm** 
`docker/goldengate/dirprm/extract.prm`

**Purpose**: Captures changes from source database and invokes Java transformation

**Key directives**:
- `SOURCEDB mysql10@mysql:3306` - Source database connection
- `TABLE mysql10.*` - Capture all tables from source
- `JAVAUE CLASSPATH /u02/adapter/gg-adapter-1.0.0-all.jar` - Java formatter JAR
- `JAVAUE PROPERTIES /u02/adapter/javaue.properties` - Formatter configuration
- `EXTTRAIL /u02/adapter/output/extract.trail` - Output trail with transformed records

---

### 2. **replicat.prm**
`docker/goldengate/dirprm/replicat.prm`

**Purpose**: Applies transformed records from trail to target database

**Key directives**:
- `EXTTRAIL /u02/adapter/output/extract.trail` - Source trail (from Extract)
- `TARGETDB mysql10, USERID ggadmin, PASSWORD ggadmin` - Target database
- `MAP mysql10.* TO mysql10.*;` - Source → Target schema mapping
- `HANDLECOLLISIONS` - Handle duplicate key errors gracefully
- `BATCHSQL` - Batch SQL statements for performance

**Notes**:
- Currently maps to same schema (`mysql10 → mysql10`)
- Modify the `MAP` directive to change target schema
- Example: `MAP mysql10.* TO target_schema.*;`

---

### 3. **javaue.properties**
`docker/goldengate/u02/adapter/javaue.properties`

**Purpose**: Registers and configures the Java formatter adapter

**Key properties**:
- `gg.handler.transformer.type=formatter` - Register as formatter (not exit)
- `gg.handler.transformer.format=com.gg.adapter.format.TransformationFormatterAdapter` - Formatter class
- `gg.handler.transformer.logLevel=INFO` - Logging level
- `gg.handler.transformer.threads=4` - Parallel transformation threads

---

### 4. **gg-adapter.properties**
`docker/goldengate/u02/adapter/gg-adapter.properties`

**Purpose**: Transformation rules and adapter settings

**Key settings**:
```properties
# Table/Column/String truncation rules
transform.table.prefix=gh_
transform.table.maxLength=34
transform.column.maxLength=30
transform.string.maxLength=4000

# Null handling
transform.null.handling=true
```

These map to `DefaultTransformer` rules applied during CDC capture.

---

## Architecture

```
┌─────────────────────────┐
│  Source MySQL (mysql10) │  ← Changes happen here
└────────────┬────────────┘
             ↓
┌─────────────────────────────────────┐
│  GoldenGate Extract (extract.prm)   │
│  • Reads MySQL binlog               │
│  • Invokes Java formatter           │
└────────────┬────────────────────────┘
             ↓
┌─────────────────────────────────────┐
│  TransformationFormatterAdapter     │  ← Java transformation
│  • Calls GGAdapterHandler           │
│  • Applies DefaultTransformer rules │
│  • Outputs JSON TransformedRecord   │
└────────────┬────────────────────────┘
             ↓
┌─────────────────────────────────────┐
│  Trail Files (extract.trail)        │  ← Serialized transformed records
│  • JSON format                      │
│  • GoldenGate managed               │
└────────────┬────────────────────────┘
             ↓
┌─────────────────────────────────────┐
│  GoldenGate Replicat (replicat.prm) │  ← Native apply
│  • Reads trail                      │
│  • Applies to target MySQL          │
└────────────┬────────────────────────┘
             ↓
┌─────────────────────────────────────┐
│  Target MySQL (different schema)    │  ← Transformed data here
└─────────────────────────────────────┘
```

---

## Transformation Rules

### DefaultTransformer Behavior

**Table Names**:
- Prefix: `gh_`
- Max length: 34 characters
- Example: `employees` → `gh_employees`

**Column Names**:
- Max length: 30 characters
- Example: `employee_id` → `employee_id` (unchanged if ≤30 chars)

**String Values**:
- Max length: 4000 characters
- Null handling: Preserves null vs. empty string distinction

**Modify rules** in: `docker/goldengate/u02/adapter/gg-adapter.properties`

---

## Configuration Checklist

- [ ] `extract.prm` in `docker/goldengate/dirprm/`
- [ ] `replicat.prm` in `docker/goldengate/dirprm/`
- [ ] `javaue.properties` in `docker/goldengate/u02/adapter/`
- [ ] `gg-adapter.properties` in `docker/goldengate/u02/adapter/`
- [ ] `gg-adapter-1.0.0-all.jar` copied to `docker/goldengate/u02/adapter/`
- [ ] Output directory exists: `docker/goldengate/u02/adapter/output/`
- [ ] MySQL source database credentials verified
- [ ] MySQL target database accessible
- [ ] GoldenGate Extract/Replicat services running

---

## What Changed from Previous Version

**Removed**:
- FileOutputWriter (no file output)
- MysqlTargetWriter (no direct DB writes)
- OracleSqlSerializer (no SQL generation)
- OracleSqlDsFormatter (no formatter logic needed)
- TransformedJdbcHandler (replication handled by GG)

**Added**:
- TransformationFormatterAdapter (pure transformation)
- GGAdapterHandler with reflection-based table name extraction
- JSON serialization of transformed records
- javaue.properties for formatter registration
- Updated extract.prm and replicat.prm configuration

**Result**: 
- Cleaner separation: Java = transform, GoldenGate = replicate
- No Java DB connections needed
- GoldenGate handles all apply logic, error handling, reliability
- Trail files are human-readable JSON

---

## Next Steps

1. **Build JAR**:
   ```powershell
   cd f:\workspace\gg-java-adapter
   gradle shadowJar
   ```

2. **Deploy JAR to container**:
   ```powershell
   docker cp build/libs/gg-adapter-1.0.0-all.jar gg-goldengate:/u02/adapter/
   ```

3. **Create Extract/Replicat in GoldenGate** (via adminclient):
   ```
   ADD EXTRACT ext1, INTEGRATED TRANLOG
   ADD EXTTRAIL /u02/adapter/output/extract.trail, EXTRACT ext1
   ADD REPLICAT rep1, INTEGRATED TRANLOG
   ```

4. **Start processes**:
   ```
   START EXTRACT ext1
   START REPLICAT rep1
   ```

5. **Monitor**:
   ```
   INFO ALL
   STATS EXTRACT ext1, DETAIL
   ```

For detailed deployment steps, see `GOLDENGATE_SETUP.sh`.
