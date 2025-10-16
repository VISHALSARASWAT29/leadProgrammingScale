package com.example.price.util;

import com.example.price.model.PriceRecord;
import com.example.price.service.exception.InvalidBatchOperationException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * ✅ UTILITY CLASS: PriceRecordValidator
 *
 * Centralized validation logic for price records and batch uploads.
 * This class exists to enforce input consistency and improve separation of concerns.
 *
 * 🧱 Responsibilities:
 *  - Validate individual {@link PriceRecord} instances.
 *  - Validate batch upload constraints (non-empty, chunk size, timestamps).
 *
 * 🧠 Design Principles:
 *  - Pure static utility (no state).
 *  - Enforces SRP — validation is isolated from service logic.
 *  - Reusable across different service implementations.
 */
public final class PriceRecordValidator {

    private static final int MAX_CHUNK_SIZE = 1000;

    /** Prevent instantiation */
    private PriceRecordValidator() {
        throw new AssertionError("Utility class should not be instantiated");
    }

    /**
     * Validates a batch upload before processing.
     *
     * @param batchId unique batch ID
     * @param records list of price records
     * @throws InvalidBatchOperationException if validation fails
     */
    public static void validateBatchUpload(String batchId, List<PriceRecord> records) {
        if (batchId == null || batchId.isBlank()) {
            throw new InvalidBatchOperationException("Batch ID cannot be null or empty.");
        }
        if (records == null || records.isEmpty()) {
            throw new InvalidBatchOperationException("Batch record list cannot be null or empty.");
        }
        if (records.size() > MAX_CHUNK_SIZE) {
            throw new InvalidBatchOperationException("Batch upload exceeds max chunk size of " + MAX_CHUNK_SIZE + ".");
        }

        for (PriceRecord record : records) {
            validatePriceRecord(record);
        }
    }

    /**
     * Validates an individual {@link PriceRecord}.
     *
     * @param record the price record to validate
     * @throws InvalidBatchOperationException if record fields are invalid
     */
    public static void validatePriceRecord(PriceRecord record) {
        Objects.requireNonNull(record, "PriceRecord cannot be null");

        if (record.getId() == null || record.getId().isBlank()) {
            throw new InvalidBatchOperationException("PriceRecord 'id' cannot be null or blank.");
        }

        LocalDateTime asOf = record.getAsOf();
        if (asOf == null) {
            throw new InvalidBatchOperationException("PriceRecord 'asOf' timestamp cannot be null.");
        }
        if (asOf.isAfter(LocalDateTime.now().plusYears(5))) {
            throw new InvalidBatchOperationException("PriceRecord 'asOf' timestamp is too far in the future.");
        }

        if (record.getPayload() == null || record.getPayload().isEmpty()) {
            throw new InvalidBatchOperationException("PriceRecord payload cannot be null or empty.");
        }
    }
}
