package com.example.price.service.exception;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * ✅ SANITY TEST: BatchExceptionTest
 * Ensures all exception messages and hierarchy are correct.
 */
class BatchExceptionTest {

    @Test
    void shouldFormatMessagesProperly() {
        BatchAlreadyStartedException ex1 = new BatchAlreadyStartedException("B1");
        BatchNotFoundException ex2 = new BatchNotFoundException("B2");
        InvalidBatchOperationException ex3 = new InvalidBatchOperationException("Invalid");

        assertTrue(ex1.getMessage().contains("B1"));
        assertTrue(ex2.getMessage().contains("B2"));
        assertEquals("Invalid", ex3.getMessage());
    }

    @Test
    void shouldInheritFromBaseException() {
        assertTrue(PriceServiceException.class.isAssignableFrom(BatchAlreadyStartedException.class));
        assertTrue(PriceServiceException.class.isAssignableFrom(BatchNotFoundException.class));
    }
}
