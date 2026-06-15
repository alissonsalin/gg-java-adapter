package com.gg.adapter.transform;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.sql.Types;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Default transformer that processes any table by applying standard transformations:
 * - Table name: gh_ prefix + truncate to 34 chars
 * - Column names: truncate to 30 chars
 * - String values: truncate to 4000 chars
 * Preserves null vs. empty string distinction.
 */
public class DefaultTransformer implements TableTransformer {
    private static final Logger logger = LoggerFactory.getLogger(DefaultTransformer.class);

    private static final DateTimeFormatter ISO_FORMATTER =
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneId.of("UTC"));

    /**
     * Transform a DsOperation into a TransformedRecord with standard truncation rules.
     * 
     * @param operation the DsOperation from GoldenGate (mock object for testing)
     * @return the transformed record
     */
    @Override
    public TransformedRecord transform(Object operation) throws Exception {
        // For actual implementation, operation would be com.goldengate.atg.datasource.DsOperation
        // For now, we use a mock/adapter pattern that tests can work with
        
        DsOperationAdapter adapter = new DsOperationAdapter(operation);
        
        String originalTableName = adapter.getTableName();
        String transformedTableName = TruncationUtil.transformTableName(originalTableName);
        
        // Get before and after images
        Map<String, ColumnValue> beforeImage = adapter.getBeforeImage();
        Map<String, ColumnValue> afterImage = adapter.getAfterImage();

        // Truncate column names and apply value truncation
        Map<String, ColumnValue> truncatedBefore = truncateColumns(beforeImage);
        Map<String, ColumnValue> truncatedAfter = truncateColumns(afterImage);

        TransformedRecord.OperationType opType = adapter.getOperationType();

        // Build TransformedRecord with appropriate images based on operation type
        TransformedRecord.Builder builder = new TransformedRecord.Builder()
            .operationType(opType)
            .originalTableName(originalTableName)
            .transformedTableName(transformedTableName)
            .schemaName(adapter.getSchemaName())
            .timestamp(Instant.now());

        switch (opType) {
            case INSERT:
                builder.afterImage(truncatedAfter);
                break;
            case UPDATE:
                builder.afterImage(truncatedAfter)
                    .beforeImage(truncatedBefore);
                break;
            case DELETE:
                builder.beforeImage(truncatedBefore);
                break;
        }

        TransformedRecord record = builder.build();
        logger.debug("Transformed operation: table={}, op={}, columns={}", 
            originalTableName, opType, truncatedAfter.size());
        
        return record;
    }

    /**
     * Apply truncation to column names and values.
     */
    private Map<String, ColumnValue> truncateColumns(Map<String, ColumnValue> columns) {
        Map<String, String> truncatedNames = TruncationUtil.truncateColumnNames(columns);
        Map<String, ColumnValue> result = new HashMap<>();

        for (Map.Entry<String, ColumnValue> entry : columns.entrySet()) {
            String originalName = entry.getKey();
            ColumnValue originalValue = entry.getValue();

            // Truncate the value
            ColumnValue truncatedValue = TruncationUtil.truncateColumnValue(originalValue);

            // Use the truncated column name
            String truncatedName = truncatedNames.get(originalName);
            result.put(truncatedName, truncatedValue);
        }

        return result;
    }

    /**
     * Adapter class to work with mock/real DsOperation objects for testing and production.
     */
    static class DsOperationAdapter {
        private final Object operation;

        DsOperationAdapter(Object operation) {
            this.operation = operation;
        }

        String getTableName() throws Exception {
            // For mock objects or production DsOperation
            if (operation instanceof DsOperationMock) {
                return ((DsOperationMock) operation).getTableName();
            }

            Object tableName = invoke(operation, "getTableName");
            Object shortName = invoke(tableName, "getShortName");
            return shortName != null ? shortName.toString() : "unknown_table";
        }

        String getSchemaName() throws Exception {
            if (operation instanceof DsOperationMock) {
                return ((DsOperationMock) operation).getSchemaName();
            }

            Object tableName = invoke(operation, "getTableName");
            Object schemaName = invoke(tableName, "getSchemaName");
            return schemaName != null && !schemaName.toString().isEmpty()
                ? schemaName.toString()
                : "mysql10";
        }

        TransformedRecord.OperationType getOperationType() throws Exception {
            if (operation instanceof DsOperationMock) {
                return ((DsOperationMock) operation).getOperationType();
            }

            Object ggOpType = invoke(operation, "getOperationType");
            String typeName = ggOpType != null ? ggOpType.toString().toUpperCase() : "";

            if (typeName.contains("INSERT")) {
                return TransformedRecord.OperationType.INSERT;
            }
            if (typeName.contains("DELETE")) {
                return TransformedRecord.OperationType.DELETE;
            }
            return TransformedRecord.OperationType.UPDATE;
        }

        Map<String, ColumnValue> getBeforeImage() throws Exception {
            if (operation instanceof DsOperationMock) {
                return ((DsOperationMock) operation).getBeforeImage();
            }

            return extractImage(true);
        }

        Map<String, ColumnValue> getAfterImage() throws Exception {
            if (operation instanceof DsOperationMock) {
                return ((DsOperationMock) operation).getAfterImage();
            }

            return extractImage(false);
        }

        private Map<String, ColumnValue> extractImage(boolean before) throws Exception {
            Map<String, ColumnValue> image = new HashMap<>();

            Object record = invoke(operation, "getRecord");
            Object tableMetaData = invoke(operation, "getTableMetaData");
            int numColumns = ((Number) invoke(operation, "getNumColumns")).intValue();

            for (int i = 0; i < numColumns; i++) {
                String columnName = (String) invoke(tableMetaData, "getColumnName", Integer.TYPE, i);

                Object raw = before
                    ? invoke(record, "getBeforeValue", Integer.TYPE, i)
                    : invoke(record, "getAfterValue", Integer.TYPE, i);

                if (raw == null) {
                    continue;
                }

                Object columnMeta = invoke(tableMetaData, "getColumnMetaData", Integer.TYPE, i);
                int jdbcType = mapJdbcType(columnMeta);

                image.put(columnName, new ColumnValue(raw.toString(), jdbcType));
            }

            return image;
        }

        private int mapJdbcType(Object columnMeta) {
            try {
                Object columnDataType = invoke(columnMeta, "getColumnDataType");
                Object dataTypeEnum = invoke(columnDataType, "getDataTypeEnum");
                String type = dataTypeEnum != null ? dataTypeEnum.toString() : "T_Character";

                switch (type) {
                    case "T_Integer":
                        return Types.BIGINT;
                    case "T_FixedPoint":
                    case "T_FloatingPoint":
                        return Types.DECIMAL;
                    case "T_DateTime":
                    case "T_Interval":
                    case "T_Period":
                        return Types.TIMESTAMP;
                    case "T_Binary":
                        return Types.BINARY;
                    case "T_JSON":
                    case "T_XML":
                    case "T_Character":
                    case "T_GUID":
                    default:
                        return Types.VARCHAR;
                }
            } catch (Exception e) {
                return Types.VARCHAR;
            }
        }

        private Object invoke(Object target, String methodName) throws Exception {
            return target.getClass().getMethod(methodName).invoke(target);
        }

        private Object invoke(Object target, String methodName, Class<?> argType, Object arg) throws Exception {
            return target.getClass().getMethod(methodName, argType).invoke(target, arg);
        }
    }

    /**
     * Mock object for testing (can be replaced with real GoldenGate DsOperation).
     */
    public static class DsOperationMock {
        private final String tableName;
        private final String schemaName;
        private final TransformedRecord.OperationType operationType;
        private final Map<String, ColumnValue> beforeImage;
        private final Map<String, ColumnValue> afterImage;

        public DsOperationMock(
            String tableName,
            String schemaName,
            TransformedRecord.OperationType operationType,
            Map<String, ColumnValue> beforeImage,
            Map<String, ColumnValue> afterImage
        ) {
            this.tableName = tableName;
            this.schemaName = schemaName;
            this.operationType = operationType;
            this.beforeImage = beforeImage != null ? beforeImage : new HashMap<>();
            this.afterImage = afterImage != null ? afterImage : new HashMap<>();
        }

        public String getTableName() {
            return tableName;
        }

        public String getSchemaName() {
            return schemaName;
        }

        public TransformedRecord.OperationType getOperationType() {
            return operationType;
        }

        public Map<String, ColumnValue> getBeforeImage() {
            return beforeImage;
        }

        public Map<String, ColumnValue> getAfterImage() {
            return afterImage;
        }
    }
}
