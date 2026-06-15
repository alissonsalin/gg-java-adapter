package com.gg.adapter.transform;

import java.sql.Types;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Unit tests for DefaultTransformer covering INSERT, UPDATE, DELETE operations
 * and truncation of column names and values.
 */
public class DefaultTransformerTest {
    private DefaultTransformer transformer;

    @Before
    public void setUp() {
        transformer = new DefaultTransformer();
    }

    // === INSERT Operation Tests ===

    @Test
    public void testTransformInsertSimple() throws Exception {
        Map<String, ColumnValue> afterImage = new HashMap<>();
        afterImage.put("id", new ColumnValue("uuid-123", Types.VARCHAR));
        afterImage.put("name", new ColumnValue("John", Types.VARCHAR));
        afterImage.put("amount", new ColumnValue(100.50, Types.DECIMAL));

        DefaultTransformer.DsOperationMock op = new DefaultTransformer.DsOperationMock(
            "customers",
            "mysql10",
            TransformedRecord.OperationType.INSERT,
            null,
            afterImage
        );

        TransformedRecord result = transformer.transform(op);

        assertEquals(TransformedRecord.OperationType.INSERT, result.getOperationType());
        assertEquals("gh_customers", result.getTransformedTableName());
        assertEquals("customers", result.getOriginalTableName());
        assertEquals("mysql10", result.getSchemaName());
        
        assertTrue(result.getAfterImage().size() > 0);
        assertTrue(result.getBeforeImage().isEmpty());
    }

    @Test
    public void testTransformInsertWithLongTableName() throws Exception {
        Map<String, ColumnValue> afterImage = new HashMap<>();
        afterImage.put("id", new ColumnValue("123", Types.VARCHAR));

        String longTableName = "employeeAccumulatorAllDetails_72bb02466cd542efbe2f20383273b1af";
        DefaultTransformer.DsOperationMock op = new DefaultTransformer.DsOperationMock(
            longTableName,
            "mysql10",
            TransformedRecord.OperationType.INSERT,
            null,
            afterImage
        );

        TransformedRecord result = transformer.transform(op);

        assertEquals("gh_employeeAccumulatorAllDeta", result.getTransformedTableName());
        assertEquals(34, result.getTransformedTableName().length());
    }

    @Test
    public void testTransformInsertWithLongColumnNames() throws Exception {
        Map<String, ColumnValue> afterImage = new HashMap<>();
        String longCol = "systemData.CreatedByUserAdministratorWithVeryLongName";
        afterImage.put(longCol, new ColumnValue("admin", Types.VARCHAR));
        afterImage.put("amount5a01", new ColumnValue(1500.50, Types.DECIMAL));

        DefaultTransformer.DsOperationMock op = new DefaultTransformer.DsOperationMock(
            "employees",
            "mysql10",
            TransformedRecord.OperationType.INSERT,
            null,
            afterImage
        );

        TransformedRecord result = transformer.transform(op);

        // Check that all column names are truncated
        for (String colName : result.getAfterImage().keySet()) {
            assertTrue(colName.length() <= 30);
        }
    }

    @Test
    public void testTransformInsertWithLongStringValues() throws Exception {
        Map<String, ColumnValue> afterImage = new HashMap<>();
        String longString = "x".repeat(5000);
        afterImage.put("description", new ColumnValue(longString, Types.VARCHAR));
        afterImage.put("title", new ColumnValue("Short Title", Types.VARCHAR));

        DefaultTransformer.DsOperationMock op = new DefaultTransformer.DsOperationMock(
            "products",
            "mysql10",
            TransformedRecord.OperationType.INSERT,
            null,
            afterImage
        );

        TransformedRecord result = transformer.transform(op);

        for (ColumnValue cv : result.getAfterImage().values()) {
            if (cv.getValue() instanceof String) {
                assertTrue(((String) cv.getValue()).length() <= 4000);
            }
        }
    }

    // === UPDATE Operation Tests ===

    @Test
    public void testTransformUpdateSimple() throws Exception {
        Map<String, ColumnValue> beforeImage = new HashMap<>();
        beforeImage.put("id", new ColumnValue("uuid-123", Types.VARCHAR));
        beforeImage.put("amount", new ColumnValue(100.50, Types.DECIMAL));

        Map<String, ColumnValue> afterImage = new HashMap<>();
        afterImage.put("id", new ColumnValue("uuid-123", Types.VARCHAR));
        afterImage.put("amount", new ColumnValue(200.75, Types.DECIMAL));

        DefaultTransformer.DsOperationMock op = new DefaultTransformer.DsOperationMock(
            "transactions",
            "mysql10",
            TransformedRecord.OperationType.UPDATE,
            beforeImage,
            afterImage
        );

        TransformedRecord result = transformer.transform(op);

        assertEquals(TransformedRecord.OperationType.UPDATE, result.getOperationType());
        assertTrue(result.getBeforeImage().size() > 0);
        assertTrue(result.getAfterImage().size() > 0);
    }

    @Test
    public void testTransformUpdatePreservesNullInBeforeImage() throws Exception {
        Map<String, ColumnValue> beforeImage = new HashMap<>();
        beforeImage.put("id", new ColumnValue("uuid-123", Types.VARCHAR));
        beforeImage.put("notes", new ColumnValue(null, Types.VARCHAR)); // null value

        Map<String, ColumnValue> afterImage = new HashMap<>();
        afterImage.put("id", new ColumnValue("uuid-123", Types.VARCHAR));
        afterImage.put("notes", new ColumnValue("New notes", Types.VARCHAR));

        DefaultTransformer.DsOperationMock op = new DefaultTransformer.DsOperationMock(
            "orders",
            "mysql10",
            TransformedRecord.OperationType.UPDATE,
            beforeImage,
            afterImage
        );

        TransformedRecord result = transformer.transform(op);

        // Verify before image contains null and after image has value
        boolean foundNullBefore = result.getBeforeImage().values().stream()
            .anyMatch(cv -> cv.getValue() == null);
        boolean foundValueAfter = result.getAfterImage().values().stream()
            .anyMatch(cv -> cv.getValue() != null);

        assertTrue(foundNullBefore);
        assertTrue(foundValueAfter);
    }

    @Test
    public void testTransformUpdatePreservesEmptyString() throws Exception {
        Map<String, ColumnValue> beforeImage = new HashMap<>();
        beforeImage.put("id", new ColumnValue("uuid-123", Types.VARCHAR));
        beforeImage.put("notes", new ColumnValue("", Types.VARCHAR)); // empty string

        Map<String, ColumnValue> afterImage = new HashMap<>();
        afterImage.put("id", new ColumnValue("uuid-123", Types.VARCHAR));
        afterImage.put("notes", new ColumnValue("", Types.VARCHAR)); // still empty

        DefaultTransformer.DsOperationMock op = new DefaultTransformer.DsOperationMock(
            "orders",
            "mysql10",
            TransformedRecord.OperationType.UPDATE,
            beforeImage,
            afterImage
        );

        TransformedRecord result = transformer.transform(op);

        // Find the notes column in after image
        boolean foundEmptyString = result.getAfterImage().values().stream()
            .anyMatch(cv -> cv.getValue() != null && cv.getValue().equals(""));

        assertTrue(foundEmptyString);
    }

    // === DELETE Operation Tests ===

    @Test
    public void testTransformDeleteSimple() throws Exception {
        Map<String, ColumnValue> beforeImage = new HashMap<>();
        beforeImage.put("id", new ColumnValue("uuid-123", Types.VARCHAR));
        beforeImage.put("email", new ColumnValue("user@example.com", Types.VARCHAR));

        DefaultTransformer.DsOperationMock op = new DefaultTransformer.DsOperationMock(
            "users",
            "mysql10",
            TransformedRecord.OperationType.DELETE,
            beforeImage,
            null
        );

        TransformedRecord result = transformer.transform(op);

        assertEquals(TransformedRecord.OperationType.DELETE, result.getOperationType());
        assertTrue(result.getBeforeImage().size() > 0);
        assertTrue(result.getAfterImage().isEmpty());
    }

    @Test
    public void testTransformDeletePreservesAllColumns() throws Exception {
        Map<String, ColumnValue> beforeImage = new HashMap<>();
        beforeImage.put("id", new ColumnValue("uuid-123", Types.VARCHAR));
        beforeImage.put("status", new ColumnValue("active", Types.VARCHAR));
        beforeImage.put("created_at", new ColumnValue(1000L, Types.BIGINT));
        beforeImage.put("notes", new ColumnValue(null, Types.VARCHAR));

        DefaultTransformer.DsOperationMock op = new DefaultTransformer.DsOperationMock(
            "records",
            "mysql10",
            TransformedRecord.OperationType.DELETE,
            beforeImage,
            null
        );

        TransformedRecord result = transformer.transform(op);

        assertEquals(4, result.getBeforeImage().size());
    }

    // === Null/Empty Handling Tests ===

    @Test
    public void testTransformWithEmptyColumnsInsert() throws Exception {
        Map<String, ColumnValue> afterImage = new HashMap<>(); // Empty

        DefaultTransformer.DsOperationMock op = new DefaultTransformer.DsOperationMock(
            "empty_table",
            "mysql10",
            TransformedRecord.OperationType.INSERT,
            null,
            afterImage
        );

        TransformedRecord result = transformer.transform(op);

        assertEquals(0, result.getAfterImage().size());
        assertEquals("gh_empty_table", result.getTransformedTableName());
    }

    @Test
    public void testTransformPreservesJdbcTypes() throws Exception {
        Map<String, ColumnValue> afterImage = new HashMap<>();
        afterImage.put("int_col", new ColumnValue(42, Types.INTEGER));
        afterImage.put("decimal_col", new ColumnValue(3.14, Types.DECIMAL));
        afterImage.put("varchar_col", new ColumnValue("text", Types.VARCHAR));
        afterImage.put("bigint_col", new ColumnValue(9999999999L, Types.BIGINT));

        DefaultTransformer.DsOperationMock op = new DefaultTransformer.DsOperationMock(
            "data_types",
            "mysql10",
            TransformedRecord.OperationType.INSERT,
            null,
            afterImage
        );

        TransformedRecord result = transformer.transform(op);

        for (ColumnValue cv : result.getAfterImage().values()) {
            // Check that JDBC types are preserved
            assertTrue(cv.getJdbcType() > 0); // Valid JDBC type
        }
    }

    @Test
    public void testTransformTimestampSet() throws Exception {
        Map<String, ColumnValue> afterImage = new HashMap<>();
        afterImage.put("id", new ColumnValue("1", Types.VARCHAR));

        DefaultTransformer.DsOperationMock op = new DefaultTransformer.DsOperationMock(
            "events",
            "mysql10",
            TransformedRecord.OperationType.INSERT,
            null,
            afterImage
        );

        Instant beforeTransform = Instant.now();
        TransformedRecord result = transformer.transform(op);
        Instant afterTransform = Instant.now();

        // Timestamp should be set and be between before and after transform
        assertNotNull(result.getTimestamp());
        assertTrue(result.getTimestamp().isAfter(beforeTransform.minusSeconds(1)));
        assertTrue(result.getTimestamp().isBefore(afterTransform.plusSeconds(1)));
    }
}
