package com.example.price.service.exception;

/**
 * ⚠️ Thrown when a batch operation violates business constraints,
 * such as uploading too many records or invalid data ordering.
 *
 * Example:
 * <pre>
 *     service.uploadPrices("B1", recordsOfSize2000);
 * </pre>
 * throws InvalidBatchOperationException
 */
public class InvalidBatchOperationException extends PriceServiceException {

    public InvalidBatchOperationException(String message) {
        super(message);
    }
}
