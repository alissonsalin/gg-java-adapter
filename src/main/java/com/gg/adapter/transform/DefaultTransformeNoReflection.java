package com.gg.adapter.transform;

import java.sql.Types;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import oracle.goldengate.datasource.DsOperation;
import oracle.goldengate.datasource.DsRecord;
import oracle.goldengate.datasource.meta.ColumnMetaData;
import oracle.goldengate.datasource.meta.DataTypes;
import oracle.goldengate.datasource.meta.TableMetaData;

/**
 * Default transformer variant that keeps the same transformation rules but avoids reflection.
 *
 * This implementation expects a real GoldenGate DsOperation and uses direct API calls.
 */
public class DefaultTransformeNoReflection implements TableTransformer {

    @Override
    public TransformedRecord transform(Object operation) throws Exception {
        if (operation instanceof DefaultTransformer.DsOperationMock) {
            return transformMock((DefaultTransformer.DsOperationMock) operation);
        }

        return transform((DsOperation) operation);
    }

    public TransformedRecord transform(DsOperation operation) throws Exception {
        String originalTableName = getShortName(operation);
        String transformedTableName = TruncationUtil.transformTableName(originalTableName);

        TransformedRecord.OperationType opType = mapOperationType(operation.getOperationType());

        TransformedRecord.Builder builder = new TransformedRecord.Builder()
            .operationType(opType)
            .originalTableName(originalTableName)
            .transformedTableName(transformedTableName)
            .schemaName(getSchemaName(operation))
            .timestamp(Instant.now());

        switch (opType) {
            case INSERT:
                builder.afterImage(truncateColumns(getImage(operation, false)));
                break;
            case UPDATE:
                builder.afterImage(truncateColumns(getImage(operation, false)));
                break;
            case DELETE:
                builder.beforeImage(truncateColumns(getImage(operation, true)));
                break;
        }

        return builder.build();
    }

    private TransformedRecord transformMock(DefaultTransformer.DsOperationMock operation) {
        String originalTableName = operation.getTableName();
        String transformedTableName = TruncationUtil.transformTableName(originalTableName);

        TransformedRecord.Builder builder = new TransformedRecord.Builder()
            .operationType(operation.getOperationType())
            .originalTableName(originalTableName)
            .transformedTableName(transformedTableName)
            .schemaName(operation.getSchemaName())
            .timestamp(Instant.now());

        switch (operation.getOperationType()) {
            case INSERT:
                builder.afterImage(truncateColumns(operation.getAfterImage()));
                break;
            case UPDATE:
                builder.afterImage(truncateColumns(operation.getAfterImage()));
                break;
            case DELETE:
                builder.beforeImage(truncateColumns(operation.getBeforeImage()));
                break;
        }

        return builder.build();
    }

    private Map<String, ColumnValue> truncateColumns(Map<String, ColumnValue> columns) {
        Map<String, String> truncatedNames = TruncationUtil.truncateColumnNames(columns);
        Map<String, ColumnValue> result = new HashMap<>();

        for (Map.Entry<String, ColumnValue> entry : columns.entrySet()) {
            String originalName = entry.getKey();
            ColumnValue truncatedValue = TruncationUtil.truncateColumnValue(entry.getValue());
            result.put(truncatedNames.get(originalName), truncatedValue);
        }

        return result;
    }

    private String getShortName(DsOperation operation) {
        return operation.getTableName().getShortName();
    }

    private String getSchemaName(DsOperation operation) {
        String schemaName = operation.getTableName().getSchemaName();
        return schemaName != null && !schemaName.isEmpty() ? schemaName : "mysql10";
    }

    private TransformedRecord.OperationType mapOperationType(DsOperation.OpType opType) {
        if (opType == null) {
            return TransformedRecord.OperationType.UPDATE;
        }

        if (opType.isInsert()) {
            return TransformedRecord.OperationType.INSERT;
        }
        if (opType.isDelete()) {
            return TransformedRecord.OperationType.DELETE;
        }
        return TransformedRecord.OperationType.UPDATE;
    }

    private Map<String, ColumnValue> getImage(DsOperation operation, boolean before) {
        Map<String, ColumnValue> image = new HashMap<>();
        DsRecord record = operation.getRecord();
        TableMetaData tableMetaData = operation.getTableMetaData();
        int numColumns = operation.getNumColumns();

        for (int i = 0; i < numColumns; i++) {
            String columnName = tableMetaData.getColumnName(i);
            String raw = before ? record.getBeforeValue(i) : record.getAfterValue(i);

            if (raw == null) {
                continue;
            }

            ColumnMetaData columnMeta = tableMetaData.getColumnMetaData(i);
            int jdbcType = mapJdbcType(columnMeta);
            image.put(columnName, new ColumnValue(raw, jdbcType));
        }

        return image;
    }

    private int mapJdbcType(ColumnMetaData columnMeta) {
        try {
            DataTypes dataType = columnMeta.getColumnDataType().getDataTypeEnum();
            String type = dataType != null ? dataType.toString() : "T_Character";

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
}