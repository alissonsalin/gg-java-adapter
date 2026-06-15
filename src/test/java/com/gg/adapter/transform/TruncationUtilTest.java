package com.gg.adapter.transform;

import java.sql.Types;
import java.util.HashMap;
import java.util.Map;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Unit tests for TruncationUtil covering table name, column name, and value truncation.
 */
public class TruncationUtilTest {

    @Before
    public void setUp() {
        // No setup needed for utility class
    }

    // === Table Name Transformation Tests ===

    @Test
    public void testTransformTableNameShort() {
        String result = TruncationUtil.transformTableName("orders");
        assertEquals("gh_orders", result);
    }

    @Test
    public void testTransformTableNameEmpty() {
        String result = TruncationUtil.transformTableName("");
        assertEquals("gh_", result);
    }

    @Test
    public void testTransformTableNameNull() {
        String result = TruncationUtil.transformTableName(null);
        assertEquals("gh_", result);
    }

    @Test
    public void testTransformTableNameLongTruncated() {
        // Test the exact table name from spec: employeeAccumulatorAllDetails_72bb02466cd542efbe2f20383273b1af
        String original = "employeeAccumulatorAllDetails_72bb02466cd542efbe2f20383273b1af";
        String result = TruncationUtil.transformTableName(original);
        
        // Expected: gh_employeeAccumulatorAllDeta (34 chars total)
        assertEquals("gh_employeeAccumulatorAllDeta", result);
        assertEquals(34, result.length());
    }

    @Test
    public void testTransformTableNameExactLimit() {
        // Create name that with prefix is exactly 34 chars
        String original = "thisIs30CharsExactlyWithoutGh"; // 30 chars
        String result = TruncationUtil.transformTableName(original);
        
        assertEquals("gh_thisIs30CharsExactlyWithoutGh", result);
        assertEquals(34, result.length());
    }

    @Test
    public void testTransformTableNameOneLongTruncated() {
        // Create name that with prefix is 35 chars (needs truncation)
        String original = "thisIs31CharsExactlyWithoutGhAAA"; // 32 chars
        String result = TruncationUtil.transformTableName(original);
        
        assertEquals(34, result.length());
        assertTrue(result.startsWith("gh_"));
    }

    // === Column Name Truncation Tests ===

    @Test
    public void testTruncateColumnNamesShort() {
        Map<String, ColumnValue> columns = new HashMap<>();
        columns.put("id", new ColumnValue("123", Types.VARCHAR));
        columns.put("name", new ColumnValue("John", Types.VARCHAR));

        Map<String, String> result = TruncationUtil.truncateColumnNames(columns);

        assertEquals(2, result.size());
        assertEquals("id", result.get("id"));
        assertEquals("name", result.get("name"));
    }

    @Test
    public void testTruncateColumnNamesExactLimit() {
        Map<String, ColumnValue> columns = new HashMap<>();
        String col30 = "thisIs30CharsExactlyNoTruncate"; // 30 chars
        columns.put(col30, new ColumnValue("value", Types.VARCHAR));

        Map<String, String> result = TruncationUtil.truncateColumnNames(columns);

        assertEquals(col30, result.get(col30));
        assertEquals(30, result.get(col30).length());
    }

    @Test
    public void testTruncateColumnNamesOneOverLimit() {
        Map<String, ColumnValue> columns = new HashMap<>();
        String col31 = "thisIs31CharsExactlyNeedsTruncat"; // 31 chars
        columns.put(col31, new ColumnValue("value", Types.VARCHAR));

        Map<String, String> result = TruncationUtil.truncateColumnNames(columns);

        String truncated = result.get(col31);
        assertEquals(30, truncated.length());
        assertEquals("thisIs31CharsExactlyNeedsT", truncated);
    }

    @Test
    public void testTruncateColumnNamesDuplicateResolution() {
        Map<String, ColumnValue> columns = new HashMap<>();
        // These two different names truncate to the same 30-char prefix
        String col1 = "systemData.CreatedByUserAdminAAA"; // Will truncate to "systemData.CreatedByUserAdmin"
        String col2 = "systemData.CreatedByUserAdminBBB"; // Will also truncate to "systemData.CreatedByUserAdmin"
        
        columns.put(col1, new ColumnValue("val1", Types.VARCHAR));
        columns.put(col2, new ColumnValue("val2", Types.VARCHAR));

        Map<String, String> result = TruncationUtil.truncateColumnNames(columns);

        assertEquals(2, result.size());
        String result1 = result.get(col1);
        String result2 = result.get(col2);

        // First should be base name, second should have suffix
        assertNotEquals(result1, result2);
        assertTrue(result2.contains("_")); // Should have suffix
    }

    @Test
    public void testTruncateColumnNamesMultipleDuplicates() {
        Map<String, ColumnValue> columns = new HashMap<>();
        // Create multiple columns that truncate to same name
        for (int i = 0; i < 5; i++) {
            String colName = "prefix" + i + "verylongcolumnnamethatexceedsmaximum";
            columns.put(colName, new ColumnValue("val" + i, Types.VARCHAR));
        }

        Map<String, String> result = TruncationUtil.truncateColumnNames(columns);

        assertEquals(5, result.size());
        
        // Verify all are unique and within length limit
        long uniqueNames = result.values().stream().distinct().count();
        assertEquals(5, uniqueNames);
        
        for (String name : result.values()) {
            assertTrue(name.length() <= 30);
        }
    }

    // === Column Value Truncation Tests ===

    @Test
    public void testTruncateColumnValueStringShort() {
        ColumnValue cv = new ColumnValue("short", Types.VARCHAR);
        ColumnValue result = TruncationUtil.truncateColumnValue(cv);

        assertEquals("short", result.getValue());
        assertEquals(Types.VARCHAR, result.getJdbcType());
    }

    @Test
    public void testTruncateColumnValueStringNull() {
        ColumnValue cv = new ColumnValue(null, Types.VARCHAR);
        ColumnValue result = TruncationUtil.truncateColumnValue(cv);

        assertNull(result.getValue());
        assertTrue(result.isNull());
    }

    @Test
    public void testTruncateColumnValueStringExactLimit() {
        String str4000 = "x".repeat(4000);
        ColumnValue cv = new ColumnValue(str4000, Types.VARCHAR);
        ColumnValue result = TruncationUtil.truncateColumnValue(cv);

        assertEquals(4000, ((String) result.getValue()).length());
    }

    @Test
    public void testTruncateColumnValueStringOverLimit() {
        String str5000 = "x".repeat(5000);
        ColumnValue cv = new ColumnValue(str5000, Types.VARCHAR);
        ColumnValue result = TruncationUtil.truncateColumnValue(cv);

        assertEquals(4000, ((String) result.getValue()).length());
        assertEquals(Types.VARCHAR, result.getJdbcType());
    }

    @Test
    public void testTruncateColumnValueNumericNotTruncated() {
        ColumnValue cv = new ColumnValue(123456789, Types.BIGINT);
        ColumnValue result = TruncationUtil.truncateColumnValue(cv);

        assertEquals(123456789, result.getValue());
        assertEquals(cv, result); // Should be same object
    }

    @Test
    public void testTruncateColumnValueDecimalNotTruncated() {
        ColumnValue cv = new ColumnValue(123.456, Types.DECIMAL);
        ColumnValue result = TruncationUtil.truncateColumnValue(cv);

        assertEquals(123.456, result.getValue());
    }

    @Test
    public void testTruncateColumnValueDateNotTruncated() {
        long timestamp = System.currentTimeMillis();
        ColumnValue cv = new ColumnValue(timestamp, Types.TIMESTAMP);
        ColumnValue result = TruncationUtil.truncateColumnValue(cv);

        assertEquals(timestamp, result.getValue());
    }

    @Test
    public void testTruncateColumnValueCharType() {
        String str5000 = "y".repeat(5000);
        ColumnValue cv = new ColumnValue(str5000, Types.CHAR);
        ColumnValue result = TruncationUtil.truncateColumnValue(cv);

        assertEquals(4000, ((String) result.getValue()).length());
    }

    @Test
    public void testTruncateColumnValueNCharType() {
        String str5000 = "z".repeat(5000);
        ColumnValue cv = new ColumnValue(str5000, Types.NCHAR);
        ColumnValue result = TruncationUtil.truncateColumnValue(cv);

        assertEquals(4000, ((String) result.getValue()).length());
    }

    // === Utility Method Tests ===

    @Test
    public void testIsNumericTypeInteger() {
        assertTrue(TruncationUtil.isNumericType(Types.INTEGER));
    }

    @Test
    public void testIsNumericTypeBigInt() {
        assertTrue(TruncationUtil.isNumericType(Types.BIGINT));
    }

    @Test
    public void testIsNumericTypeDecimal() {
        assertTrue(TruncationUtil.isNumericType(Types.DECIMAL));
    }

    @Test
    public void testIsNumericTypeVarchar() {
        assertFalse(TruncationUtil.isNumericType(Types.VARCHAR));
    }

    @Test
    public void testIsNumericTypeTimestamp() {
        assertFalse(TruncationUtil.isNumericType(Types.TIMESTAMP));
    }
}
