package com.example.price.service;

import com.example.price.model.PriceRecord;
import java.util.List;
import java.util.Optional;

/**
 * ✅ SERVICE CONTRACT: LastValuePriceService
 *
 * Defines the core operations for managing and retrieving last price data for financial instruments.
 * This interface separates the definition of behavior from its implementation,
 * enabling multiple implementations (in-memory, Redis, SQL, etc.) without code changes to clients.
 *
 * 🧱 Responsibilities:
 *  - Manage batch-based uploads from producers.
 *  - Provide atomic visibility of completed batch data to consumers.
 *  - Ensure data integrity and order based on the {@code asOf} timestamp.
 *
 * 🧠 Design Notes:
 *  - Batch operations must be thread-safe.
 *  - All invalid operations (e.g., uploading to a non-started batch) must throw meaningful exceptions.
 *  - All reads must be non-blocking and consistent.
 */
public interface LastValuePriceService {

    /**
     * Signals the beginning of a new batch upload session.
     *
     * @param batchId unique identifier for this batch run
     * @throws com.example.price.service.exception.BatchAlreadyStartedException if a batch with this ID already exists
     * @throws IllegalArgumentException if batchId is null or empty
     */
    void startBatch(String batchId);

    /**
     * Uploads up to 1000 price records into an existing batch.
     * Records are temporarily stored until the batch is completed or canceled.
     *
     * @param batchId batch identifier
     * @param records list of price records (must not exceed 1000 items)
     * @throws com.example.price.service.exception.BatchNotFoundException if the batch does not exist
     * @throws com.example.price.service.exception.InvalidBatchOperationException if invalid data or order is detected
     * @throws IllegalArgumentException if the record list is empty or exceeds 1000 elements
     */
    void uploadPrices(String batchId, List<PriceRecord> records);

    /**
     * Completes the batch, committing all its records atomically
     * and making them visible to all consumers at once.
     *
     * @param batchId batch identifier
     * @throws com.example.price.service.exception.BatchNotFoundException if no such batch exists
     */
    void completeBatch(String batchId);

    /**
     * Cancels the batch and discards all uploaded data.
     * Canceled batches must never impact the visible data store.
     *
     * @param batchId batch identifier
     * @throws com.example.price.service.exception.BatchNotFoundException if the batch was not started
     */
    void cancelBatch(String batchId);

    /**
     * Retrieves the latest price record for a given instrument.
     *
     * @param instrumentId unique identifier of the instrument
     * @return an {@link Optional} containing the last known price record, or empty if none exists
     */
    Optional<PriceRecord> getLastPrice(String instrumentId);
}
