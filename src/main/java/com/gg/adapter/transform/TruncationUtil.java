package com.gg.adapter.transform;

import java.sql.Types;
import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Utility class for truncating table names, column names, and values
 * according to transformation rules.
 */
public class TruncationUtil {
    private static final Logger logger = LoggerFactory.getLogger(TruncationUtil.class);

    private static final String TABLE_PREFIX = "gh_";
    private static final int TABLE_NAME_MAX_LENGTH = 34;
    private static final int COLUMN_NAME_MAX_LENGTH = 30;
    private static final int STRING_VALUE_MAX_LENGTH = 4000;

    /**
     * Transform table name: prepend gh_ prefix and truncate to 34 characters.
     * 
     * @param originalTableName the original MySQL table name
     * @return the transformed table name (gh_ prefix + truncated to 34 chars)
     */
    public static String transformTableName(String originalTableName) {
        if (originalTableName == null || originalTableName.isEmpty()) {
            return TABLE_PREFIX;
        }

        String prefixed = TABLE_PREFIX + originalTableName;
        if (prefixed.length() <= TABLE_NAME_MAX_LENGTH) {
            return prefixed;
        }

        String truncated = prefixed.substring(0, TABLE_NAME_MAX_LENGTH);
        logger.debug(
            "Truncated table name from '{}' (length {}) to '{}' (length {})",
            prefixed, prefixed.length(), truncated, TABLE_NAME_MAX_LENGTH
        );
        return truncated;
    }

    /**
     * Truncate column names to 30 characters and resolve duplicates with numeric suffixes.
     * 
     * @param columnNames map of original column names to be truncated
     * @return map of truncated column names with duplicates resolved
     */
    public static Map<String, String> truncateColumnNames(Map<String, ColumnValue> columnNames) {
        Map<String, String> result = new HashMap<>();
        Map<String, Integer> truncatedNameCounts = new HashMap<>();

        for (String originalName : columnNames.keySet()) {
            String truncated = truncateColumnName(originalName);

            // Check if this truncated name already exists
            int count = truncatedNameCounts.getOrDefault(truncated, 0) + 1;
            truncatedNameCounts.put(truncated, count);

            String finalName;
            if (count == 1) {
                finalName = truncated;
            } else {
                // Append numeric suffix for duplicates
                finalName = truncated + "_" + count;
                if (finalName.length() > COLUMN_NAME_MAX_LENGTH) {
                    // If suffix causes overflow, trim the base name further
                    int suffixLen = ("_" + count).length();
                    String trimmedBase = truncated.substring(0, Math.max(1, COLUMN_NAME_MAX_LENGTH - suffixLen));
                    finalName = trimmedBase + "_" + count;
                }
            }

            result.put(originalName, finalName);
            
            if (!originalName.equals(finalName)) {
                logger.debug("Truncated column '{}' to '{}'", originalName, finalName);
            }
        }

        return result;
    }

    /**
     * Truncate a single column name to 30 characters.
     * 
     * @param columnName the original column name
     * @return the truncated column name
     */
    private static String truncateColumnName(String columnName) {
        if (columnName == null || columnName.isEmpty()) {
            return columnName;
        }

        if (columnName.length() <= COLUMN_NAME_MAX_LENGTH) {
            return columnName;
        }

        return columnName.substring(0, COLUMN_NAME_MAX_LENGTH);
    }

    /**
     * Truncate a column value if it's a string; leave other types unchanged.
     * 
     * @param columnValue the ColumnValue wrapper with value and JDBC type
     * @return the truncated ColumnValue (or original if not a string)
     */
    public static ColumnValue truncateColumnValue(ColumnValue columnValue) {
        if (columnValue == null || columnValue.isNull()) {
            return columnValue;
        }

        Object value = columnValue.getValue();
        int jdbcType = columnValue.getJdbcType();

        // Only truncate string types
        if (isStringType(jdbcType) && value instanceof String) {
            String strValue = (String) value;
            if (strValue.length() > STRING_VALUE_MAX_LENGTH) {
                String truncated = strValue.substring(0, STRING_VALUE_MAX_LENGTH);
                logger.debug(
                    "Truncated string value from {} chars to {}",
                    strValue.length(), STRING_VALUE_MAX_LENGTH
                );
                return new ColumnValue(truncated, jdbcType);
            }
        }

        // Non-string values: numeric, date, boolean, etc. - no truncation
        return columnValue;
    }

    /**
     * Check if a JDBC type is a string type.
     */
    private static boolean isStringType(int jdbcType) {
        return jdbcType == Types.VARCHAR ||
            jdbcType == Types.CHAR ||
            jdbcType == Types.LONGVARCHAR ||
            jdbcType == Types.NVARCHAR ||
            jdbcType == Types.NCHAR ||
            jdbcType == Types.LONGNVARCHAR ||
            jdbcType == Types.CLOB ||
            jdbcType == Types.NCLOB;
    }

    /**
     * Test utility: Check if JDBC type is numeric.
     */
    public static boolean isNumericType(int jdbcType) {
        return jdbcType == Types.INTEGER ||
            jdbcType == Types.BIGINT ||
            jdbcType == Types.SMALLINT ||
            jdbcType == Types.TINYINT ||
            jdbcType == Types.DECIMAL ||
            jdbcType == Types.NUMERIC ||
            jdbcType == Types.FLOAT ||
            jdbcType == Types.DOUBLE ||
            jdbcType == Types.REAL;
    }
}
