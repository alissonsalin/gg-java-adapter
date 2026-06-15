package com.gg.adapter.transform;

import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Registry for managing TableTransformer implementations.
 * Provides case-insensitive table name lookup and falls back to DefaultTransformeNoReflection.
 */
public class TransformerRegistry {
    private static final Logger logger = LoggerFactory.getLogger(TransformerRegistry.class);

    private final Map<String, TableTransformer> transformers = new HashMap<>();
    private final TableTransformer defaultTransformer;

    /**
     * Create a new registry with DefaultTransformeNoReflection as fallback.
     */
    public TransformerRegistry() {
        this.defaultTransformer = new DefaultTransformeNoReflection();
    }

    /**
     * Create a new registry with custom default transformer.
     * 
     * @param defaultTransformer the transformer to use for unknown tables
     */
    public TransformerRegistry(TableTransformer defaultTransformer) {
        this.defaultTransformer = defaultTransformer != null ? defaultTransformer : new DefaultTransformeNoReflection();
    }

    /**
     * Register a transformer for a specific table name.
     * 
     * @param tableName the table name (case-insensitive)
     * @param transformer the transformer implementation
     */
    public void register(String tableName, TableTransformer transformer) {
        if (tableName == null || tableName.isEmpty()) {
            throw new IllegalArgumentException("Table name must not be null or empty");
        }
        if (transformer == null) {
            throw new IllegalArgumentException("Transformer must not be null");
        }

        String key = tableName.toLowerCase();
        transformers.put(key, transformer);
        logger.debug("Registered transformer for table: {}", tableName);
    }

    /**
     * Get a transformer for a specific table name.
    * If a custom transformer is registered, returns that.
    * Otherwise returns the configured default transformer.
     * 
     * @param tableName the table name (case-insensitive)
     * @return the appropriate TableTransformer
     */
    public TableTransformer get(String tableName) {
        if (tableName == null || tableName.isEmpty()) {
            logger.warn("Table name is null or empty, using default transformer");
            return defaultTransformer;
        }

        String key = tableName.toLowerCase();
        TableTransformer transformer = transformers.get(key);

        if (transformer != null) {
            logger.debug("Found registered transformer for table: {}", tableName);
            return transformer;
        }

        logger.debug("No registered transformer for table: {}, using default", tableName);
        return defaultTransformer;
    }

    /**
     * Clear all registered transformers (useful for testing).
     */
    public void clear() {
        transformers.clear();
        logger.debug("Cleared all registered transformers");
    }

    /**
     * Check if a custom transformer is registered for a table.
     * 
     * @param tableName the table name
     * @return true if custom transformer registered, false if would use default
     */
    public boolean hasCustomTransformer(String tableName) {
        if (tableName == null || tableName.isEmpty()) {
            return false;
        }
        return transformers.containsKey(tableName.toLowerCase());
    }

    /**
     * Get the number of registered transformers (excluding default).
     */
    public int getRegisteredCount() {
        return transformers.size();
    }
}
