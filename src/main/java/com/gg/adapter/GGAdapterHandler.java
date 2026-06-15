package com.gg.adapter;

import com.gg.adapter.transform.DefaultTransformer;
import com.gg.adapter.transform.DefaultTransformeNoReflection;
import com.gg.adapter.transform.TransformedRecord;
import com.gg.adapter.transform.TransformerRegistry;
import oracle.goldengate.datasource.DsOperation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * GoldenGate adapter handler that transforms CDC events.
 * 
 * This class receives CDC events from GoldenGate and transforms them using the configured
 * transformer registry. The transformed records are available for downstream consumers to
 * handle (file output, database writes, message queues, etc.).
 * 
 * Lifecycle:
 * 1. init() - Called when adapter is initialized
 * 2. operationAdded() - Called for each CDC operation (transforms and returns result)
 * 3. destroy() - Called when adapter is shutting down
 */
public class GGAdapterHandler {
    private static final Logger logger = LoggerFactory.getLogger(GGAdapterHandler.class);

    private TransformerRegistry transformerRegistry;
    private boolean initialized = false;

    /**
     * Initialize the adapter.
     * Called once by GoldenGate JUE when the adapter is loaded.
     * 
     * Responsibilities:
     * - Build transformer registry
     * - Log startup information
     * 
     * @throws Exception if initialization fails
     */
    public void init() throws Exception {
        try {
            logger.info("=== GoldenGate Transformation Adapter Initializing ===");

            // Build transformer registry
            transformerRegistry = new TransformerRegistry(new DefaultTransformeNoReflection());
            logger.info("Transformer registry initialized with no-reflection default transformer");

            initialized = true;
            logger.info("=== GoldenGate Transformation Adapter Ready ===");

        } catch (Exception e) {
            logger.error("Adapter initialization failed: {}", e.getMessage(), e);
            throw e;
        }
    }

    /**
     * Called for each operation from GoldenGate (INSERT, UPDATE, DELETE).
     * Transforms the operation and returns the transformed record.
     * 
     * @param operation the GoldenGate DsOperation
     * @return the transformed record
     * @throws Exception if operation processing fails
     */
    public TransformedRecord operationAdded(Object operation) throws Exception {
        if (!initialized) {
            throw new IllegalStateException("Adapter not initialized");
        }

        try {
            // Look up transformer for this table
            String tableName = getTableName(operation); 
            TransformerRegistry registry = transformerRegistry;

            // For production, would use:
            // com.goldengate.atg.datasource.DsOperation dsOp = (com.goldengate.atg.datasource.DsOperation) operation;
            // String tableName = dsOp.getTableName().getShortName();

            logger.debug("Processing operation for table: {}", tableName);

            // Transform operation
            TransformedRecord transformedRecord = registry.get(tableName)
                .transform(operation);

            logger.debug(
                "Operation transformed: table={}, type={}, columns={}",
                tableName,
                transformedRecord.getOperationType(),
                transformedRecord.getAfterImage().size()
            );

            return transformedRecord;

        } catch (Exception e) {
            logger.error("Error processing operation: {}", e.getMessage(), e);
            throw e;
        }
    }

    /**
     * Called when GoldenGate is shutting down the adapter.
     * 
     * @throws Exception if shutdown fails
     */
    public void destroy() throws Exception {
        try {
            logger.info("=== GoldenGate Transformation Adapter Shutting Down ===");

            initialized = false;
            logger.info("=== GoldenGate Transformation Adapter Stopped ===");

        } catch (Exception e) {
            logger.error("Error during adapter shutdown: {}", e.getMessage(), e);
            throw e;
        }
    }

    /**
     * Helper method to extract table name from operation.
     * Uses direct GoldenGate APIs for real operations and keeps mock support for tests.
     */
    private String getTableName(Object operation) throws Exception {
        // For mock objects or testing
        if (operation instanceof DefaultTransformer.DsOperationMock) {
            return ((DefaultTransformer.DsOperationMock) operation).getTableName();
        }

        if (operation instanceof DsOperation) {
            DsOperation dsOperation = (DsOperation) operation;
            if (dsOperation.getTableName() != null && dsOperation.getTableName().getShortName() != null) {
                return dsOperation.getTableName().getShortName();
            }
            logger.warn("Real DsOperation did not expose a short table name, using default");
            return "UNKNOWN";
        }

        logger.warn("Unsupported operation type {}, using default", operation != null ? operation.getClass().getName() : "null");
        return "UNKNOWN";
    }

    // === Getters for testing ===

    public TransformerRegistry getTransformerRegistry() {
        return transformerRegistry;
    }

    public boolean isInitialized() {
        return initialized;
    }
}
