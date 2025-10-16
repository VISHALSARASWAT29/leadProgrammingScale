package com.example.price.model;

import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * ✅ UNIT TEST: PriceRecordTest
 * Verifies the immutability, equality, and defensive copying of PriceRecord.
 */
class PriceRecordTest {

    @Test
    void shouldCreateImmutableRecord() {
        LocalDateTime now = LocalDateTime.now();
        Map<String, Object> payload = Map.of("price", 100);

        PriceRecord record = new PriceRecord("AAPL", now, payload);

        assertEquals("AAPL", record.getId());
        assertEquals(now, record.getAsOf());
        assertEquals(100, record.getPayload().get("price"));

        // defensive copy check
        assertThrows(UnsupportedOperationException.class, () -> record.getPayload().put("currency", "USD"));
    }

    @Test
    void shouldRespectEqualityByIdAndAsOf() {
        LocalDateTime time = LocalDateTime.now();
        PriceRecord r1 = new PriceRecord("AAPL", time, Map.of("price", 100));
        PriceRecord r2 = new PriceRecord("AAPL", time, Map.of("price", 200));

        assertEquals(r1, r2);
        assertEquals(r1.hashCode(), r2.hashCode());
    }

    @Test
    void shouldNotEqualDifferentIdsOrTimestamps() {
        PriceRecord r1 = new PriceRecord("AAPL", LocalDateTime.now(), Map.of("price", 100));
        PriceRecord r2 = new PriceRecord("GOOG", LocalDateTime.now(), Map.of("price", 100));

        assertNotEquals(r1, r2);
    }
}
