package com.example.price.service;

import com.example.price.model.PriceRecord;
import com.example.price.service.exception.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * ✅ TEST SUITE: InMemoryLastValuePriceServiceTest
 *
 * End-to-end TDD tests for verifying correctness, atomicity,
 * and concurrency guarantees of {@link InMemoryLastValuePriceService}.
 *
 * 🧱 Coverage:
 *  - Batch lifecycle (start, upload, complete, cancel)
 *  - Exception handling and validation
 *  - Latest record resolution by timestamp
 *  - Concurrency safety for producers and consumers
 */
class InMemoryLastValuePriceServiceTest {

    private InMemoryLastValuePriceService service;

    @BeforeEach
    void setup() {
        service = new InMemoryLastValuePriceService();
    }

    private PriceRecord record(String id, int price, int minutesOffset) {
        return new PriceRecord(
                id,
                LocalDateTime.now().plusMinutes(minutesOffset),
                Map.of("price", price)
        );
    }

    // ---------------------------------------------------------------------------------------------
    // 🧪 Basic Lifecycle Tests
    // ---------------------------------------------------------------------------------------------

    @Test
    @DisplayName("Should start a new batch successfully")
    void shouldStartBatchSuccessfully() {
        assertDoesNotThrow(() -> service.startBatch("B1"));
        assertEquals(1, service.getActiveBatchCount());
    }

    @Test
    @DisplayName("Should throw when starting the same batch twice")
    void shouldThrowWhenStartingSameBatchTwice() {
        service.startBatch("B2");
        assertThrows(BatchAlreadyStartedException.class, () -> service.startBatch("B2"));
    }

    @Test
    @DisplayName("Should throw when uploading before starting a batch")
    void shouldThrowWhenUploadingBeforeStart() {
        var records = List.of(record("AAPL", 100, 0));
        assertThrows(BatchNotFoundException.class, () -> service.uploadPrices("B3", records));
    }

    @Test
    @DisplayName("Should upload and complete batch successfully")
    void shouldUploadAndCompleteBatchSuccessfully() {
        service.startBatch("B4");
        var records = List.of(record("AAPL", 100, 0), record("GOOG", 200, 0));

        service.uploadPrices("B4", records);
        service.completeBatch("B4");

        assertEquals(2, service.getVisiblePriceCount());
        assertEquals(100, service.getLastPrice("AAPL").get().getPayload().get("price"));
        assertEquals(200, service.getLastPrice("GOOG").get().getPayload().get("price"));
    }

    @Test
    @DisplayName("Should cancel batch and discard data")
    void shouldCancelBatchSuccessfully() {
        service.startBatch("B5");
        service.uploadPrices("B5", List.of(record("TSLA", 300, 0)));
        service.cancelBatch("B5");

        assertTrue(service.getLastPrice("TSLA").isEmpty());
    }

    // ---------------------------------------------------------------------------------------------
    // 🧪 Exception & Validation Tests
    // ---------------------------------------------------------------------------------------------

    @Test
    @DisplayName("Should throw if batch ID is null or empty")
    void shouldThrowIfBatchIdInvalid() {
        assertThrows(IllegalArgumentException.class, () -> service.startBatch(""));
        assertThrows(IllegalArgumentException.class, () -> service.startBatch(null));
    }

    @Test
    @DisplayName("Should throw if batch ID is blank or whitespace-only")
    void shouldThrowIfBatchIdBlank() {
        assertThrows(IllegalArgumentException.class, () -> service.startBatch("   "));
        assertThrows(IllegalArgumentException.class, () -> service.startBatch("\t\n"));
        assertThrows(IllegalArgumentException.class, () -> service.startBatch(" \t \n "));
    }

    @Test
    @DisplayName("Should allow starting batch with same ID after completion")
    void shouldAllowStartingBatchAfterCompletion() {
        // Start and complete first batch
        service.startBatch("REUSABLE");
        service.uploadPrices("REUSABLE", List.of(record("AAPL", 100, 0)));
        service.completeBatch("REUSABLE");

        // Should be able to start a new batch with the same ID
        assertDoesNotThrow(() -> service.startBatch("REUSABLE"));
        assertEquals(1, service.getActiveBatchCount());
    }

    @Test
    @DisplayName("Should allow starting batch with same ID after cancellation")
    void shouldAllowStartingBatchAfterCancellation() {
        // Start and cancel first batch
        service.startBatch("REUSABLE_CANCEL");
        service.uploadPrices("REUSABLE_CANCEL", List.of(record("AAPL", 100, 0)));
        service.cancelBatch("REUSABLE_CANCEL");

        // Should be able to start a new batch with the same ID
        assertDoesNotThrow(() -> service.startBatch("REUSABLE_CANCEL"));
        assertEquals(1, service.getActiveBatchCount());
    }

    @Test
    @DisplayName("Should throw when uploading more than 1000 records")
    void shouldThrowWhenUploadingTooManyRecords() {
        service.startBatch("B6");
        List<PriceRecord> tooMany = new ArrayList<>();
        for (int i = 0; i < 1001; i++) {
            tooMany.add(record("AAPL", i, 0));
        }

        assertThrows(InvalidBatchOperationException.class, () -> service.uploadPrices("B6", tooMany));
    }

    @Test
    @DisplayName("Should throw if completing a non-existent batch")
    void shouldThrowIfCompletingNonExistentBatch() {
        assertThrows(BatchNotFoundException.class, () -> service.completeBatch("B7"));
    }

    @Test
    @DisplayName("Should throw if canceling a non-existent batch")
    void shouldThrowIfCancelingNonExistentBatch() {
        assertThrows(BatchNotFoundException.class, () -> service.cancelBatch("B8"));
    }

    // ---------------------------------------------------------------------------------------------
    // 🧪 Data Logic Tests
    // ---------------------------------------------------------------------------------------------

    @Test
    @DisplayName("Should keep the latest record based on asOf timestamp")
    void shouldKeepLatestRecord() {
        service.startBatch("B9");
        service.uploadPrices("B9", List.of(
                record("AAPL", 100, 0),
                record("AAPL", 150, 10)
        ));
        service.completeBatch("B9");

        var latest = service.getLastPrice("AAPL").orElseThrow();
        assertEquals(150, latest.getPayload().get("price"));
    }

    @Test
    @DisplayName("Should support multiple batches and keep latest value across them")
    void shouldHandleMultipleBatches() {
        // First batch
        service.startBatch("B10");
        service.uploadPrices("B10", List.of(record("AAPL", 100, 0)));
        service.completeBatch("B10");

        // Second batch with newer timestamp
        service.startBatch("B11");
        service.uploadPrices("B11", List.of(record("AAPL", 200, 5)));
        service.completeBatch("B11");

        assertEquals(200, service.getLastPrice("AAPL").get().getPayload().get("price"));
    }

    // ---------------------------------------------------------------------------------------------
    // 🧪 Complete Batch Specific Tests
    // ---------------------------------------------------------------------------------------------

    @Test
    @DisplayName("Should complete empty batch successfully")
    void shouldCompleteEmptyBatchSuccessfully() {
        service.startBatch("EMPTY_BATCH");
        
        assertDoesNotThrow(() -> service.completeBatch("EMPTY_BATCH"));
        assertEquals(0, service.getActiveBatchCount());
        assertEquals(0, service.getVisiblePriceCount());
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException when completing batch with null batchId")
    void shouldThrowWhenCompletingBatchWithNullBatchId() {
        var exception = assertThrows(IllegalArgumentException.class, 
            () -> service.completeBatch(null));
        assertEquals("Batch ID must not be null or empty.", exception.getMessage());
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException when completing batch with empty batchId")
    void shouldThrowWhenCompletingBatchWithEmptyBatchId() {
        var exception = assertThrows(IllegalArgumentException.class, 
            () -> service.completeBatch(""));
        assertEquals("Batch ID must not be null or empty.", exception.getMessage());
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException when completing batch with blank batchId")
    void shouldThrowWhenCompletingBatchWithBlankBatchId() {
        var exception = assertThrows(IllegalArgumentException.class, 
            () -> service.completeBatch("   "));
        assertEquals("Batch ID must not be null or empty.", exception.getMessage());
    }

    @Test
    @DisplayName("Should remove batch from inProgress collections after completion")
    void shouldRemoveBatchFromInProgressAfterCompletion() {
        service.startBatch("TO_REMOVE");
        service.uploadPrices("TO_REMOVE", List.of(record("MSFT", 250, 0)));
        
        assertEquals(1, service.getActiveBatchCount());
        
        service.completeBatch("TO_REMOVE");
        
        assertEquals(0, service.getActiveBatchCount());
        assertEquals(1, service.getVisiblePriceCount());
    }

    @Test
    @DisplayName("Should verify atomic commit - all records visible together")
    void shouldVerifyAtomicCommit() {
        service.startBatch("ATOMIC_TEST");
        var records = Arrays.asList(
            record("AAPL", 100, 0),
            record("GOOG", 200, 0),
            record("MSFT", 300, 0),
            record("TSLA", 400, 0)
        );
        service.uploadPrices("ATOMIC_TEST", records);
        
        // Before completion, no records should be visible
        assertEquals(0, service.getVisiblePriceCount());
        assertTrue(service.getLastPrice("AAPL").isEmpty());
        
        service.completeBatch("ATOMIC_TEST");
        
        // After completion, all records should be visible
        assertEquals(4, service.getVisiblePriceCount());
        assertEquals(100, service.getLastPrice("AAPL").get().getPayload().get("price"));
        assertEquals(200, service.getLastPrice("GOOG").get().getPayload().get("price"));
        assertEquals(300, service.getLastPrice("MSFT").get().getPayload().get("price"));
        assertEquals(400, service.getLastPrice("TSLA").get().getPayload().get("price"));
    }

    @Test
    @DisplayName("Should ignore older record when completing batch")
    void shouldIgnoreOlderRecordWhenCompletingBatch() {
        // First commit a newer record
        service.startBatch("NEWER_BATCH");
        service.uploadPrices("NEWER_BATCH", List.of(record("AAPL", 150, 10)));
        service.completeBatch("NEWER_BATCH");
        
        // Then try to commit an older record
        service.startBatch("OLDER_BATCH");
        service.uploadPrices("OLDER_BATCH", List.of(record("AAPL", 100, -5)));
        service.completeBatch("OLDER_BATCH");
        
        // Should keep the newer record
        var result = service.getLastPrice("AAPL").orElseThrow();
        assertEquals(150, result.getPayload().get("price"));
    }

    @Test
    @DisplayName("Should handle duplicate records in same batch correctly")
    void shouldHandleDuplicateRecordsInSameBatch() {
        service.startBatch("DUPLICATE_TEST");
        var records = Arrays.asList(
            record("AAPL", 100, 0),  // Earlier timestamp
            record("AAPL", 200, 5),  // Later timestamp - should win
            record("AAPL", 150, 2)   // Middle timestamp
        );
        service.uploadPrices("DUPLICATE_TEST", records);
        service.completeBatch("DUPLICATE_TEST");
        
        // Should keep the record with the latest timestamp (200 at +5 minutes)
        var result = service.getLastPrice("AAPL").orElseThrow();
        assertEquals(200, result.getPayload().get("price"));
        assertEquals(1, service.getVisiblePriceCount()); // Only one record should be visible
    }

    // ---------------------------------------------------------------------------------------------
    // 🧪 Concurrency Tests
    // ---------------------------------------------------------------------------------------------

    @Test
    @DisplayName("Should handle concurrent batch commits safely")
    void shouldHandleConcurrentCommits() throws InterruptedException, ExecutionException {
        ExecutorService executor = Executors.newFixedThreadPool(2);

        service.startBatch("B12");
        service.uploadPrices("B12", List.of(record("AAPL", 100, 0)));
        service.startBatch("B13");
        service.uploadPrices("B13", List.of(record("AAPL", 300, 10)));

        Future<?> f1 = executor.submit(() -> service.completeBatch("B12"));
        Future<?> f2 = executor.submit(() -> service.completeBatch("B13"));

        f1.get();
        f2.get();

        executor.shutdown();
        executor.awaitTermination(2, TimeUnit.SECONDS);

        var result = service.getLastPrice("AAPL").orElseThrow();
        assertEquals(300, result.getPayload().get("price"));
    }

    @Test
    @DisplayName("Should handle concurrent startBatch calls safely")
    void shouldHandleConcurrentStartBatch() throws InterruptedException {
        ExecutorService executor = Executors.newFixedThreadPool(10);
        CountDownLatch latch = new CountDownLatch(10);
        List<String> successfulBatches = Collections.synchronizedList(new ArrayList<>());
        List<Exception> exceptions = Collections.synchronizedList(new ArrayList<>());

        // Try to start the same batch ID from multiple threads
        for (int i = 0; i < 10; i++) {
            executor.submit(() -> {
                try {
                    service.startBatch("CONCURRENT_TEST");
                    successfulBatches.add("CONCURRENT_TEST");
                } catch (Exception e) {
                    exceptions.add(e);
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await(5, TimeUnit.SECONDS);
        executor.shutdown();
        executor.awaitTermination(2, TimeUnit.SECONDS);

        // Exactly one batch should succeed, the rest should throw BatchAlreadyStartedException
        assertEquals(1, successfulBatches.size());
        assertEquals(9, exceptions.size());
        assertEquals(1, service.getActiveBatchCount());
        
        // All exceptions should be BatchAlreadyStartedException
        for (Exception e : exceptions) {
            assertInstanceOf(BatchAlreadyStartedException.class, e);
        }
    }
}
