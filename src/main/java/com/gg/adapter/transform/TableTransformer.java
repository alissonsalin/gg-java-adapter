package com.gg.adapter.transform;

/**
 * Interface for transforming GoldenGate DsOperation records into TransformedRecord objects.
 * Implementations apply table-specific or generic transformation logic.
 */
public interface TableTransformer {
    /**
     * Transform a GoldenGate operation into a TransformedRecord.
     * 
     * @param operation the source DsOperation from GoldenGate
     * @return a TransformedRecord ready for SQL generation
     * @throws Exception if transformation fails
     */
    TransformedRecord transform(Object operation) throws Exception;
}
