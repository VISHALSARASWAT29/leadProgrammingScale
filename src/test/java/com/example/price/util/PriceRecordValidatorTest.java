package com.example.price.util;

import com.example.price.model.PriceRecord;
import com.example.price.service.exception.InvalidBatchOperationException;
import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

/**
 * ✅ UNIT TEST: PriceRecordValidatorTest
 * Ensures all validation rules behave as expected.
 */
class PriceRecordValidatorTest {

    @Test
    void shouldValidateValidRecordAndBatch() {
        PriceRecord r = new PriceRecord("AAPL", LocalDateTime.now(), Map.of("price", 100));
        assertDoesNotThrow(() -> PriceRecordValidator.validatePriceRecord(r));
        assertDoesNotThrow(() -> PriceRecordValidator.validateBatchUpload("B1", List.of(r)));
    }

    @Test
    void shouldThrowIfRecordIdBlank() {
        PriceRecord r = new PriceRecord("", LocalDateTime.now(), Map.of("price", 100));
        assertThrows(InvalidBatchOperationException.class, () -> PriceRecordValidator.validatePriceRecord(r));
    }

    @Test
    void shouldThrowIfTimestampTooFarFuture() {
        PriceRecord r = new PriceRecord("AAPL", LocalDateTime.now().plusYears(10), Map.of("price", 100));
        assertThrows(InvalidBatchOperationException.class, () -> PriceRecordValidator.validatePriceRecord(r));
    }

    @Test
    void shouldThrowIfPayloadEmpty() {
        PriceRecord r = new PriceRecord("AAPL", LocalDateTime.now(), Map.of());
        assertThrows(InvalidBatchOperationException.class, () -> PriceRecordValidator.validatePriceRecord(r));
    }

    @Test
    void shouldThrowIfBatchIdInvalid() {
        PriceRecord r = new PriceRecord("AAPL", LocalDateTime.now(), Map.of("price", 100));
        assertThrows(InvalidBatchOperationException.class, () -> PriceRecordValidator.validateBatchUpload("", List.of(r)));
    }
}
