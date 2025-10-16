package com.example.price.service;

import com.example.price.model.PriceRecord;
import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * ✅ INTEGRATION TEST: ConcurrentBatchIntegrationTest
 *
 * Stress test to ensure the service behaves correctly under concurrent producer access.
 */
class ConcurrentBatchIntegrationTest {

    private final InMemoryLastValuePriceService service = new InMemoryLastValuePriceService();

    @Test
    void shouldHandleManyConcurrentProducers() throws InterruptedException {
        int producerCount = 10;
        ExecutorService executor = Executors.newFixedThreadPool(producerCount);

        CountDownLatch latch = new CountDownLatch(producerCount);

        for (int i = 0; i < producerCount; i++) {
            final String batchId = "Batch_" + i;
            int finalI = i;
            executor.submit(() -> {
                try {
                    service.startBatch(batchId);
                    service.uploadPrices(batchId, List.of(
                            new PriceRecord("AAPL", LocalDateTime.now().plusMinutes(finalI), Map.of("price", finalI))
                    ));
                    service.completeBatch(batchId);
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await(5, TimeUnit.SECONDS);
        executor.shutdown();

        assertTrue(service.getLastPrice("AAPL").isPresent());
        assertEquals(9, service.getLastPrice("AAPL").get().getPayload().get("price"));
    }
}
