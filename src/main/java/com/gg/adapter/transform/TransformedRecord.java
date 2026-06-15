package com.gg.adapter.transform;

import java.io.Serializable;
import java.time.Instant;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Represents a transformed database operation record ready for SQL generation.
 * Contains the operation type, table/schema names, column values, and type metadata.
 */
public class TransformedRecord implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum OperationType {
        INSERT, UPDATE, DELETE
    }

    private final OperationType operationType;
    private final String originalTableName;
    private final String transformedTableName; // with gh_ prefix and truncated
    private final String schemaName;
    private final Instant timestamp;
    private final Map<String, ColumnValue> afterImage; // New values (for INSERT/UPDATE)
    private final Map<String, ColumnValue> beforeImage; // Old values (for UPDATE/DELETE WHERE)

    /**
     * Constructor.
     */
    private TransformedRecord(
        OperationType operationType,
        String originalTableName,
        String transformedTableName,
        String schemaName,
        Instant timestamp,
        Map<String, ColumnValue> afterImage,
        Map<String, ColumnValue> beforeImage
    ) {
        this.operationType = operationType;
        this.originalTableName = originalTableName;
        this.transformedTableName = transformedTableName;
        this.schemaName = schemaName;
        this.timestamp = timestamp;
        this.afterImage = Collections.unmodifiableMap(new HashMap<>(afterImage));
        this.beforeImage = Collections.unmodifiableMap(new HashMap<>(beforeImage));
    }

    // Getters
    public OperationType getOperationType() {
        return operationType;
    }

    public String getOriginalTableName() {
        return originalTableName;
    }

    public String getTransformedTableName() {
        return transformedTableName;
    }

    public String getSchemaName() {
        return schemaName;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public Map<String, ColumnValue> getAfterImage() {
        return afterImage;
    }

    public Map<String, ColumnValue> getBeforeImage() {
        return beforeImage;
    }

    // Builder pattern for construction
    public static class Builder {
        private OperationType operationType;
        private String originalTableName;
        private String transformedTableName;
        private String schemaName;
        private Instant timestamp;
        private final Map<String, ColumnValue> afterImage = new HashMap<>();
        private final Map<String, ColumnValue> beforeImage = new HashMap<>();

        public Builder operationType(OperationType operationType) {
            this.operationType = operationType;
            return this;
        }

        public Builder originalTableName(String tableName) {
            this.originalTableName = tableName;
            return this;
        }

        public Builder transformedTableName(String tableName) {
            this.transformedTableName = tableName;
            return this;
        }

        public Builder schemaName(String schemaName) {
            this.schemaName = schemaName;
            return this;
        }

        public Builder timestamp(Instant timestamp) {
            this.timestamp = timestamp;
            return this;
        }

        public Builder addAfterImageColumn(String columnName, ColumnValue value) {
            this.afterImage.put(columnName, value);
            return this;
        }

        public Builder addBeforeImageColumn(String columnName, ColumnValue value) {
            this.beforeImage.put(columnName, value);
            return this;
        }

        public Builder afterImage(Map<String, ColumnValue> afterImage) {
            this.afterImage.putAll(afterImage);
            return this;
        }

        public Builder beforeImage(Map<String, ColumnValue> beforeImage) {
            this.beforeImage.putAll(beforeImage);
            return this;
        }

        public TransformedRecord build() {
            Objects.requireNonNull(operationType, "operationType must not be null");
            Objects.requireNonNull(originalTableName, "originalTableName must not be null");
            Objects.requireNonNull(transformedTableName, "transformedTableName must not be null");
            Objects.requireNonNull(schemaName, "schemaName must not be null");
            Objects.requireNonNull(timestamp, "timestamp must not be null");

            return new TransformedRecord(
                operationType,
                originalTableName,
                transformedTableName,
                schemaName,
                timestamp,
                afterImage,
                beforeImage
            );
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        TransformedRecord that = (TransformedRecord) o;
        return operationType == that.operationType &&
            Objects.equals(originalTableName, that.originalTableName) &&
            Objects.equals(transformedTableName, that.transformedTableName) &&
            Objects.equals(schemaName, that.schemaName) &&
            Objects.equals(timestamp, that.timestamp) &&
            Objects.equals(afterImage, that.afterImage) &&
            Objects.equals(beforeImage, that.beforeImage);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
            operationType,
            originalTableName,
            transformedTableName,
            schemaName,
            timestamp,
            afterImage,
            beforeImage
        );
    }

    @Override
    public String toString() {
        return "TransformedRecord{" +
            "operationType=" + operationType +
            ", originalTableName='" + originalTableName + '\'' +
            ", transformedTableName='" + transformedTableName + '\'' +
            ", schemaName='" + schemaName + '\'' +
            ", timestamp=" + timestamp +
            ", afterImageColumns=" + afterImage.size() +
            ", beforeImageColumns=" + beforeImage.size() +
            '}';
    }
}
