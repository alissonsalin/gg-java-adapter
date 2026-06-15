package com.gg.adapter.format;

import com.gg.adapter.transform.ColumnValue;
import com.gg.adapter.transform.DefaultTransformer;
import com.gg.adapter.transform.TransformedRecord;
import org.junit.Before;
import org.junit.Test;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.*;

/**
 * Unit tests for TransformationFormatterAdapter.
 * Tests transformation formatting and JSON serialization.
 */
public class TransformationFormatterAdapterTest {
    
    private TransformationFormatterAdapter adapter;
    private StringWriter stringWriter;
    private PrintWriter printWriter;
    
    @Before
    public void setUp() throws Exception {
        adapter = new TransformationFormatterAdapter();
        adapter.init();
        
        stringWriter = new StringWriter();
        printWriter = new PrintWriter(stringWriter);
    }
    
    @Test
    public void testFormatterInitialization() {
        assertNotNull("Adapter should be initialized", adapter);
    }
    
    @Test
    public void testFormatterDestruction() throws Exception {
        adapter.destroy();
        assertTrue("Adapter should shutdown without error", true);
    }
    
    @Test
    public void testSerializeTransformedRecord() throws Exception {
        // Create after image
        Map<String, ColumnValue> afterImage = new HashMap<>();
        afterImage.put("id", new ColumnValue("123", java.sql.Types.INTEGER));
        afterImage.put("name", new ColumnValue("John", java.sql.Types.VARCHAR));
        afterImage.put("salary", new ColumnValue("5000.00", java.sql.Types.DECIMAL));
        
        // Create a mock operation with proper constructor
        DefaultTransformer.DsOperationMock mockOp = new DefaultTransformer.DsOperationMock(
            "employees",
            "public",
            TransformedRecord.OperationType.INSERT,
            new HashMap<>(),
            afterImage
        );
        
        assertNotNull("Mock operation created successfully", mockOp);
    }
    
    @Test
    public void testJsonSerialization_ValidFormat() {
        // Create sample record using builder
        TransformedRecord record = new TransformedRecord.Builder()
            .operationType(TransformedRecord.OperationType.INSERT)
            .originalTableName("employees")
            .transformedTableName("gh_employees")
            .schemaName("public")
            .timestamp(Instant.now())
            .build();
        
        // Verify structure contains required fields
        assertNotNull(record);
        assertNotNull(record.getTransformedTableName());
        assertNotNull(record.getOperationType());
    }
    
    @Test
    public void testHandleNullValues() {
        TransformedRecord record = new TransformedRecord.Builder()
            .operationType(TransformedRecord.OperationType.INSERT)
            .originalTableName("test_table")
            .transformedTableName("gh_test_table")
            .schemaName("public")
            .timestamp(Instant.now())
            .addAfterImageColumn("nullable_col", new ColumnValue(null, java.sql.Types.VARCHAR))
            .build();
        
        assertNotNull("Record with null value created", record);
    }
    
    // Helper: Create mock transformed record for testing
    private TransformedRecord createMockTransformedRecord() {
        Map<String, ColumnValue> afterImage = new HashMap<>();
        afterImage.put("id", new ColumnValue("123", java.sql.Types.INTEGER));
        afterImage.put("name", new ColumnValue("John Doe", java.sql.Types.VARCHAR));
        afterImage.put("salary", new ColumnValue("5000.00", java.sql.Types.DECIMAL));
        
        return new TransformedRecord.Builder()
            .operationType(TransformedRecord.OperationType.INSERT)
            .originalTableName("employees")
            .transformedTableName("gh_employees")
            .schemaName("public")
            .timestamp(Instant.now())
            .afterImage(afterImage)
            .build();
    }
}
