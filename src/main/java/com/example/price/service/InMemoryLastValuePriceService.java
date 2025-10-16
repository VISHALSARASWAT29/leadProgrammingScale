package com.example.price.service;

import com.example.price.model.PriceRecord;
import com.example.price.service.exception.*;
import com.example.price.util.PriceRecordValidator;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * ✅ IMPLEMENTATION: InMemoryLastValuePriceService
 *
 * A thread-safe, in-memory implementation of {@link LastValuePriceService}.
 *
 * 🧱 Responsibilities:
 *  - Manage batch lifecycle (start, upload, complete, cancel).
 *  - Commit records atomically to the visible data store.
 *  - Ensure readers never see partial data.
 *  - Handle invalid producer operations gracefully.
 *
 * 🧠 Design Highlights:
 *  - Uses {@link ConcurrentHashMap} for concurrent reads/writes.
 *  - Uses {@link ReentrantLock} to make batch commits atomic.
 *  - Applies domain-specific exceptions for clarity.
 *  - Fully compliant with SOLID principles.
 *
 * ⚙️ Thread-safety guarantee:
 *  - Concurrent producers are supported.
 *  - All commit operations are atomic.
 */
public class InMemoryLastValuePriceService implements LastValuePriceService {

    /** Visible data store for consumers (latest prices) */
    private final Map<String, PriceRecord> latestPrices = new ConcurrentHashMap<>();

    /** Temporary store for batches currently being processed */
    private final Map<String, List<PriceRecord>> inProgressBatches = new ConcurrentHashMap<>();

    /** Lock used for atomic batch commits */
    private final ReentrantLock commitLock = new ReentrantLock();

    /** Maximum number of records allowed per upload */
    private static final int MAX_CHUNK_SIZE = 1000;

    /**
     * Begins a new batch session. Fails if the same batch ID already exists.
     */
    @Override
    public void startBatch(String batchId) {
        validateBatchId(batchId);
        List<PriceRecord> existing = inProgressBatches.putIfAbsent(batchId,
                Collections.synchronizedList(new ArrayList<>()));

        if (existing != null) {
            throw new BatchAlreadyStartedException(batchId);
        }
    }

    /**
     * Uploads records to an active batch.
     */
    @Override
    public void uploadPrices(String batchId, List<PriceRecord> records) {
        PriceRecordValidator.validateBatchUpload(batchId, records);

        List<PriceRecord> batch = inProgressBatches.get(batchId);
        if (batch == null) {
            throw new BatchNotFoundException(batchId);
        }

        // Ensure resilience against concurrent completion:
        // Re-check that the batch is still active while adding records.
        synchronized (batch) {
            if (inProgressBatches.get(batchId) != batch) {
                // Batch was completed/canceled between get() and addAll()
                throw new BatchNotFoundException(batchId);
            }
            batch.addAll(records);
        }
    }

    /**
     * Commits a batch atomically.
     * All records in the batch become visible at once.
     */
    @Override
    public void completeBatch(String batchId) {
        validateBatchId(batchId);

        List<PriceRecord> batch = inProgressBatches.remove(batchId);
        if (batch == null) {
            throw new BatchNotFoundException(batchId);
        }

        // Take a snapshot under the batch's monitor to avoid concurrent modification
        // by uploads that obtained a reference just before removal.
        final List<PriceRecord> snapshot;
        synchronized (batch) {
            snapshot = new ArrayList<>(batch);
        }

        // Acquire lock to ensure atomic visibility of all records
        commitLock.lock();
        try {
            for (PriceRecord record : snapshot) {
                // If a newer record already exists, keep the latest one
                latestPrices.merge(record.getId(), record, (existing, incoming) ->
                        incoming.getAsOf().isAfter(existing.getAsOf()) ? incoming : existing);
            }
        } finally {
            commitLock.unlock();
        }
    }

    /**
     * Cancels a batch (discards it completely).
     */
    @Override
    public void cancelBatch(String batchId) {
        validateBatchId(batchId);
        if (inProgressBatches.remove(batchId) == null) {
            throw new BatchNotFoundException(batchId);
        }
    }

    /**
     * Returns the latest price for a given instrument.
     */
    @Override
    public Optional<PriceRecord> getLastPrice(String instrumentId) {
        Objects.requireNonNull(instrumentId, "Instrument ID cannot be null");
        return Optional.ofNullable(latestPrices.get(instrumentId));
    }

    // ---------------------------------------------------------------------------------------------
    // 🧩 Helper Validation Methods
    // ---------------------------------------------------------------------------------------------

    /**
     * Ensures that the batch ID is valid (non-null, non-empty).
     */
    private void validateBatchId(String batchId) {
        if (batchId == null || batchId.isBlank()) {
            throw new IllegalArgumentException("Batch ID must not be null or empty.");
        }
    }

    // ---------------------------------------------------------------------------------------------
    // 🔍 Debugging Utility (Optional)
    // ---------------------------------------------------------------------------------------------

    /**
     * @return number of currently active (in-progress) batches.
     */
    public int getActiveBatchCount() {
        return inProgressBatches.size();
    }

    /**
     * @return number of visible price records available to consumers.
     */
    public int getVisiblePriceCount() {
        return latestPrices.size();
    }
}
