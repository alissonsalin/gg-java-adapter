package com.gg.adapter.format;

import com.gg.adapter.GGAdapterHandler;
import com.gg.adapter.transform.ColumnValue;
import com.gg.adapter.transform.TransformedRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.PrintWriter;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/**
 * GoldenGate Formatter Adapter that applies Java transformations to CDC events.
 * 
 * Uses reflection to interact with GoldenGate API to avoid strict compile-time dependencies.
 * This allows the adapter to work with different versions of GoldenGate.
 * 
 * This adapter integrates with GoldenGate's Extract process:
 * 1. Extract captures CDC events from source database
 * 2. This formatter transforms each operation using GGAdapterHandler
 * 3. Transformed records are written to trail files
 * 4. Native JDBC Replicat reads trail and applies to target schema
 * 
 * Configuration (in GoldenGate properties):
 * gg.handler.<name>.format=com.gg.adapter.format.TransformationFormatterAdapter
 */
public class TransformationFormatterAdapter {
    private static final Logger logger = LoggerFactory.getLogger(TransformationFormatterAdapter.class);
    
    private GGAdapterHandler handler;
    
    /**
     * Initialize the formatter adapter.
     * Called once when the handler is loaded.
     */
    public void init() {
        try {
            logger.info("Initializing TransformationFormatterAdapter");
            
            handler = new GGAdapterHandler();
            handler.init();
            
            logger.info("TransformationFormatterAdapter initialized successfully");
        } catch (Exception e) {
            logger.error("Failed to initialize TransformationFormatterAdapter", e);
            throw new RuntimeException("Formatter initialization failed", e);
        }
    }
    
    /**
     * Format a DML operation using reflection to interact with GoldenGate API.
     * This method is called by GoldenGate's formatter pipeline.
     * 
     * Method signature varies by GoldenGate version, so we use reflection:
     * - formatOp(DsTransaction, DsOperation, TableMetaData, PrintWriter)
     * - formatOp(DsOperation, DsMetaData, PrintWriter)
     * - or other variants
     */
    public void formatOp(Object... args) {
        try {
            if (args.length == 0) {
                logger.warn("formatOp called with no arguments");
                return;
            }
            
            // Locate the PrintWriter argument (usually last)
            PrintWriter out = null;
            Object operation = null;
            
            for (Object arg : args) {
                if (arg instanceof PrintWriter) {
                    out = (PrintWriter) arg;
                } else if (operation == null && !isPrimitiveOrCommon(arg)) {
                    operation = arg;
                }
            }
            
            if (out == null) {
                logger.error("No PrintWriter found in formatOp arguments");
                return;
            }
            
            if (operation == null) {
                logger.error("No operation object found in formatOp arguments");
                return;
            }
            
            // Transform the operation using our transformation logic
            TransformedRecord record = handler.operationAdded(operation);
            
            // Serialize to JSON for trail
            String jsonLine = serializeTransformedRecord(record);
            out.println(jsonLine);
            
            logger.debug(
                "Formatted operation: table={}, type={}, columns={}",
                record.getTransformedTableName(),
                record.getOperationType(),
                record.getAfterImage().size()
            );
            
        } catch (Exception e) {
            logger.error("Error formatting operation", e);
            throw new RuntimeException("Operation formatting failed", e);
        }
    }
    
    /**
     * Format transaction metadata.
     * This method is called by GoldenGate for transaction markers.
     */
    public void formatTx(Object... args) {
        try {
            PrintWriter out = null;
            Object transaction = null;
            
            for (Object arg : args) {
                if (arg instanceof PrintWriter) {
                    out = (PrintWriter) arg;
                } else if (transaction == null && !isPrimitiveOrCommon(arg)) {
                    transaction = arg;
                }
            }
            
            if (out == null || transaction == null) {
                return;
            }
            
            // Extract transaction ID and timestamp using reflection
            Long txId = extractLongField(transaction, "txId", "getTxId");
            Long timestamp = extractLongField(transaction, "timestamp", "getTimestamp");
            
            StringBuilder json = new StringBuilder();
            json.append("{");
            json.append("\"type\":\"TRANSACTION\"");
            if (txId != null) {
                json.append(",\"txId\":").append(txId);
            }
            if (timestamp != null) {
                json.append(",\"timestamp\":").append(timestamp);
            }
            json.append("}");
            
            out.println(json.toString());
            
            logger.debug("Formatted transaction");
            
        } catch (Exception e) {
            logger.error("Error formatting transaction", e);
        }
    }
    
    /**
     * Serialize a TransformedRecord to JSON.
     * Format includes transformed table/schema names and column values for target apply.
     * Uses manual JSON building to avoid external dependencies.
     */
    private String serializeTransformedRecord(TransformedRecord record) throws Exception {
        StringBuilder json = new StringBuilder();
        json.append("{");
        
        // Operation metadata
        json.append("\"type\":\"OPERATION\",");
        json.append("\"operationType\":\"").append(record.getOperationType().toString()).append("\",");
        json.append("\"transformedTableName\":\"").append(escapeJson(record.getTransformedTableName())).append("\",");
        json.append("\"transformedSchemaName\":\"").append(escapeJson(record.getSchemaName())).append("\",");
        json.append("\"timestamp\":\"").append(record.getTimestamp().toString()).append("\"");
        
        // Before image (for UPDATE/DELETE)
        if (!record.getBeforeImage().isEmpty()) {
            json.append(",\"before\":{");
            appendImageJson(json, record.getBeforeImage());
            json.append("}");
        }
        
        // After image (for INSERT/UPDATE)
        if (!record.getAfterImage().isEmpty()) {
            json.append(",\"after\":{");
            appendImageJson(json, record.getAfterImage());
            json.append("}");
        }
        
        json.append("}");
        return json.toString();
    }
    
    /**
     * Append column values as JSON object properties.
     */
    private void appendImageJson(StringBuilder json, Map<String, ColumnValue> image) {
        boolean first = true;
        for (Map.Entry<String, ColumnValue> entry : image.entrySet()) {
            if (!first) {
                json.append(",");
            }
            json.append("\"").append(escapeJson(entry.getKey())).append("\":");
            
            ColumnValue val = entry.getValue();
            if (val == null || val.isNull()) {
                json.append("null");
            } else {
                Object rawValue = val.getValue();
                if (rawValue instanceof String) {
                    json.append("\"").append(escapeJson((String) rawValue)).append("\"");
                } else if (rawValue instanceof Number) {
                    json.append(rawValue);
                } else if (rawValue instanceof Boolean) {
                    json.append(rawValue);
                } else {
                    json.append("\"").append(escapeJson(rawValue.toString())).append("\"");
                }
            }
            first = false;
        }
    }
    
    /**
     * Escape string values for JSON.
     */
    private String escapeJson(String str) {
        if (str == null) {
            return "";
        }
        return str.replace("\\", "\\\\")
                  .replace("\"", "\\\"")
                  .replace("\n", "\\n")
                  .replace("\r", "\\r")
                  .replace("\t", "\\t");
    }
    
    /**
     * Extract a long field from an object using reflection.
     * Tries both direct field access and getter methods.
     */
    private Long extractLongField(Object obj, String fieldName, String methodName) {
        try {
            // Try getter method first
            try {
                Method method = obj.getClass().getMethod(methodName);
                Object result = method.invoke(obj);
                if (result instanceof Long) {
                    return (Long) result;
                } else if (result instanceof Number) {
                    return ((Number) result).longValue();
                }
            } catch (NoSuchMethodException e) {
                // Fall through to field access
            }
            
            // Try direct field access
            try {
                java.lang.reflect.Field field = obj.getClass().getDeclaredField(fieldName);
                field.setAccessible(true);
                Object result = field.get(obj);
                if (result instanceof Long) {
                    return (Long) result;
                } else if (result instanceof Number) {
                    return ((Number) result).longValue();
                }
            } catch (NoSuchFieldException e) {
                // Field doesn't exist
            }
        } catch (Exception e) {
            logger.debug("Could not extract field {}/{}: {}", fieldName, methodName, e.getMessage());
        }
        return null;
    }
    
    /**
     * Check if an object is a primitive wrapper or common class.
     */
    private boolean isPrimitiveOrCommon(Object obj) {
        return obj instanceof String || obj instanceof Number || 
               obj instanceof Boolean || obj instanceof Character ||
               obj instanceof java.io.PrintWriter;
    }
    
    /**
     * Cleanup when formatter is destroyed.
     */
    public void destroy() {
        try {
            logger.info("Destroying TransformationFormatterAdapter");
            
            if (handler != null) {
                handler.destroy();
            }
            
            logger.info("TransformationFormatterAdapter destroyed");
        } catch (Exception e) {
            logger.error("Error during formatter shutdown", e);
            throw new RuntimeException("Formatter shutdown failed", e);
        }
    }
}
