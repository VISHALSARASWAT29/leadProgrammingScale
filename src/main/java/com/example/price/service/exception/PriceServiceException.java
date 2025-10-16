package com.example.price.service.exception;

/**
 * ✅ BASE EXCEPTION: PriceServiceException
 *
 * Represents the root of all domain-level exceptions
 * thrown by the Last Value Price Service.
 *
 * 🧱 Design rationale:
 *  - Extends {@link RuntimeException} because these are *programming errors*
 *    (e.g., calling upload before start) rather than recoverable conditions.
 *  - Centralizing exception hierarchy improves readability and testability.
 */
public abstract class PriceServiceException extends RuntimeException {

    /**
     * Constructs a PriceServiceException with a message.
     *
     * @param message the detailed error message
     */
    protected PriceServiceException(String message) {
        super(message);
    }

    /**
     * Constructs a PriceServiceException with a message and cause.
     *
     * @param message the detailed error message
     * @param cause the root cause of this exception
     */
    protected PriceServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
