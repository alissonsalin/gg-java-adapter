package com.gg.adapter.transform;

import java.io.Serializable;
import java.util.Objects;

/**
 * Represents a single column value with its JDBC type information.
 * Used to preserve type information for correct Oracle SQL generation.
 */
public class ColumnValue implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Object value;
    private final int jdbcType; // java.sql.Types constant

    /**
     * Constructor.
     * @param value the column value (may be null)
     * @param jdbcType the JDBC type constant from java.sql.Types
     */
    public ColumnValue(Object value, int jdbcType) {
        this.value = value;
        this.jdbcType = jdbcType;
    }

    public Object getValue() {
        return value;
    }

    public int getJdbcType() {
        return jdbcType;
    }

    public boolean isNull() {
        return value == null;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ColumnValue that = (ColumnValue) o;
        return jdbcType == that.jdbcType && Objects.equals(value, that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value, jdbcType);
    }

    @Override
    public String toString() {
        return "ColumnValue{" +
            "value=" + (isNull() ? "null" : "'" + value.toString() + "'") +
            ", jdbcType=" + jdbcType +
            '}';
    }
}
