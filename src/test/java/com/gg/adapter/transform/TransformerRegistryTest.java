package com.gg.adapter.transform;

import java.sql.Types;
import java.util.HashMap;
import java.util.Map;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Unit tests for TransformerRegistry covering case-insensitive lookup,
 * custom transformers, and default fallback behavior.
 */
public class TransformerRegistryTest {
    private TransformerRegistry registry;
    private TableTransformer defaultTransformer;
    private TableTransformer customTransformer;

    @Before
    public void setUp() {
        registry = new TransformerRegistry();
        defaultTransformer = registry.get("any_table"); // Get the default
        
        // Create a custom transformer for testing
        customTransformer = operation -> {
            Map<String, ColumnValue> custom = new HashMap<>();
            custom.put("custom_col", new ColumnValue("custom_value", Types.VARCHAR));
            return new TransformedRecord.Builder()
                .operationType(TransformedRecord.OperationType.INSERT)
                .originalTableName("custom_table")
                .transformedTableName("gh_custom_table")
                .schemaName("test_schema")
                .timestamp(java.time.Instant.now())
                .afterImage(custom)
                .build();
        };
    }

    // === Registration and Retrieval Tests ===

    @Test
    public void testRegisterCustomTransformer() {
        registry.register("employees", customTransformer);

        TableTransformer retrieved = registry.get("employees");
        assertNotNull(retrieved);
        assertSame(customTransformer, retrieved);
    }

    @Test
    public void testGetUnknownTableReturnDefault() {
        TableTransformer retrieved = registry.get("unknown_table");

        assertNotNull(retrieved);
        assertTrue(retrieved instanceof DefaultTransformeNoReflection);
    }

    @Test
    public void testCaseInsensitiveLookupLowercase() {
        registry.register("EMPLOYEES", customTransformer);

        TableTransformer retrieved = registry.get("employees"); // lowercase
        assertSame(customTransformer, retrieved);
    }

    @Test
    public void testCaseInsensitiveLookupMixedcase() {
        registry.register("employees", customTransformer);

        TableTransformer retrieved = registry.get("EMPLOYEES"); // UPPERCASE
        assertSame(customTransformer, retrieved);
    }

    @Test
    public void testCaseInsensitiveLookupMixed() {
        registry.register("Employees", customTransformer);

        TableTransformer retrieved = registry.get("eMpLoYeEs"); // Mixed case
        assertSame(customTransformer, retrieved);
    }

    @Test
    public void testRegisterNullTransformerThrows() {
        assertThrows(IllegalArgumentException.class, () -> {
            registry.register("table", null);
        });
    }

    @Test
    public void testRegisterNullTableNameThrows() {
        assertThrows(IllegalArgumentException.class, () -> {
            registry.register(null, customTransformer);
        });
    }

    @Test
    public void testRegisterEmptyTableNameThrows() {
        assertThrows(IllegalArgumentException.class, () -> {
            registry.register("", customTransformer);
        });
    }

    @Test
    public void testGetNullTableNameReturnsDefault() {
        TableTransformer retrieved = registry.get(null);
        assertNotNull(retrieved);
        assertTrue(retrieved instanceof DefaultTransformeNoReflection);
    }

    @Test
    public void testGetEmptyTableNameReturnsDefault() {
        TableTransformer retrieved = registry.get("");
        assertNotNull(retrieved);
        assertTrue(retrieved instanceof DefaultTransformeNoReflection);
    }

    // === Multiple Registration Tests ===

    @Test
    public void testMultipleTransformersRegistered() {
        TableTransformer custom1 = operation -> null;
        TableTransformer custom2 = operation -> null;

        registry.register("table1", custom1);
        registry.register("table2", custom2);

        assertEquals(custom1, registry.get("table1"));
        assertEquals(custom2, registry.get("table2"));
    }

    @Test
    public void testOverrideTransformer() {
        TableTransformer original = operation -> null;
        TableTransformer replacement = operation -> null;

        registry.register("events", original);
        assertEquals(original, registry.get("events"));

        registry.register("events", replacement);
        assertEquals(replacement, registry.get("events"));
        assertNotSame(original, registry.get("events"));
    }

    @Test
    public void testGetRegisteredCount() {
        assertEquals(0, registry.getRegisteredCount());

        registry.register("table1", customTransformer);
        assertEquals(1, registry.getRegisteredCount());

        registry.register("table2", customTransformer);
        assertEquals(2, registry.getRegisteredCount());

        registry.register("table1", customTransformer); // Override
        assertEquals(2, registry.getRegisteredCount());
    }

    // === Clear Tests ===

    @Test
    public void testClearRegistry() {
        registry.register("table1", customTransformer);
        registry.register("table2", customTransformer);

        assertEquals(2, registry.getRegisteredCount());

        registry.clear();

        assertEquals(0, registry.getRegisteredCount());
        assertTrue(registry.get("table1") instanceof DefaultTransformeNoReflection);
    }

    @Test
    public void testClearThenReregister() {
        registry.register("table1", customTransformer);
        registry.clear();
        registry.register("table1", customTransformer);

        assertEquals(1, registry.getRegisteredCount());
        assertEquals(customTransformer, registry.get("table1"));
    }

    // === Custom Transformer Check Tests ===

    @Test
    public void testHasCustomTransformerTrue() {
        registry.register("employees", customTransformer);

        assertTrue(registry.hasCustomTransformer("employees"));
    }

    @Test
    public void testHasCustomTransformerFalse() {
        assertFalse(registry.hasCustomTransformer("employees"));
    }

    @Test
    public void testHasCustomTransformerCaseInsensitive() {
        registry.register("employees", customTransformer);

        assertTrue(registry.hasCustomTransformer("EMPLOYEES"));
        assertTrue(registry.hasCustomTransformer("Employees"));
        assertTrue(registry.hasCustomTransformer("eMpLoYeEs"));
    }

    @Test
    public void testHasCustomTransformerNull() {
        assertFalse(registry.hasCustomTransformer(null));
    }

    @Test
    public void testHasCustomTransformerEmpty() {
        assertFalse(registry.hasCustomTransformer(""));
    }

    // === Default Transformer Tests ===

    @Test
    public void testConstructorWithDefaultTransformer() {
        TableTransformer custom = operation -> null;
        TransformerRegistry customRegistry = new TransformerRegistry(custom);

        assertEquals(custom, customRegistry.get("unknown_table"));
    }

    @Test
    public void testConstructorWithNullDefaultTransformer() {
        TransformerRegistry customRegistry = new TransformerRegistry(null);

        // Should fall back to DefaultTransformeNoReflection
        assertTrue(customRegistry.get("unknown_table") instanceof DefaultTransformeNoReflection);
    }

    @Test
    public void testDefaultTransformerUsedForUnknownTables() {
        registry.register("table1", customTransformer);

        // All other tables should get default
        for (String tableName : new String[]{"table2", "table3", "unknown"}) {
            TableTransformer transformer = registry.get(tableName);
            assertTrue(
                "Expected DefaultTransformeNoReflection for " + tableName,
                transformer instanceof DefaultTransformeNoReflection
            );
        }
    }

    // === Integration Tests ===

    @Test
    public void testTransformerDispatchingWorkflow() {
        // Simulate real usage: register some custom transformers, rest use default
        registry.register("customers", customTransformer);
        registry.register("employees", customTransformer);

        // Verify dispatch
        assertTrue(registry.get("customers") instanceof TableTransformer);
        assertTrue(registry.get("employees") instanceof TableTransformer);
        assertTrue(registry.get("orders") instanceof DefaultTransformeNoReflection);
        assertTrue(registry.get("products") instanceof DefaultTransformeNoReflection);
    }

    @Test
    public void testRegistryIsolation() {
        TransformerRegistry registry2 = new TransformerRegistry();

        registry.register("table1", customTransformer);

        // registry2 should not have the registration
        assertTrue(registry2.get("table1") instanceof DefaultTransformeNoReflection);
        assertEquals(1, registry.getRegisteredCount());
        assertEquals(0, registry2.getRegisteredCount());
    }
}
