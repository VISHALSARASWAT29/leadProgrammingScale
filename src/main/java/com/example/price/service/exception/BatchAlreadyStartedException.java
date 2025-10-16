package com.example.price.service.exception;

/**
 * ⚠️ Thrown when a producer attempts to start a batch
 * that has already been started and is still in progress.
 *
 * Example:
 * <pre>
 *     service.startBatch("B123");
 *     service.startBatch("B123"); // -> throws BatchAlreadyStartedException
 * </pre>
 */
public class BatchAlreadyStartedException extends PriceServiceException {

    public BatchAlreadyStartedException(String batchId) {
        super("Batch with ID '" + batchId + "' has already been started.");
    }
}
