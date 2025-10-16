package com.example.price.service.exception;

/**
 * ⚠️ Thrown when an operation references a batch that does not exist
 * (e.g., upload or complete called before start).
 *
 * Example:
 * <pre>
 *     service.uploadPrices("B999", records); // -> throws BatchNotFoundException
 * </pre>
 */
public class BatchNotFoundException extends PriceServiceException {

    public BatchNotFoundException(String batchId) {
        super("No active batch found with ID '" + batchId + "'.");
    }
}
