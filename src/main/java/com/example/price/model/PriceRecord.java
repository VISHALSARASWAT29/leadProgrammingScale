package com.example.price.model;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Objects;

/**
 * ✅ DOMAIN ENTITY: PriceRecord
 *
 * Represents a price record for a specific financial instrument.
 * This class is designed as an **immutable value object**:
 *  - Once created, it cannot be modified.
 *  - Equality is based on `id` and `asOf` fields.
 *
 * 🔒 THREAD SAFETY:
 *  - All fields are final.
 *  - The payload map is defensively copied.
 *
 * 🧱 Responsibilities:
 *  - Hold the price information for one instrument.
 *  - Provide equality, hashCode, and readable string representation.
 */
public final class PriceRecord {

    /** The unique instrument ID (e.g., "AAPL", "USDINR") */
    private final String id;

    /** The timestamp at which the price was recorded */
    private final LocalDateTime asOf;

    /** A flexible payload (e.g., {"price": 101.25, "currency": "USD"}) */
    private final Map<String, Object> payload;

    /**
     * Constructs an immutable PriceRecord.
     *
     * @param id the instrument identifier
     * @param asOf the timestamp of the price
     * @param payload a map containing flexible price data
     * @throws NullPointerException if any argument is null
     */
    public PriceRecord(String id, LocalDateTime asOf, Map<String, Object> payload) {
        this.id = Objects.requireNonNull(id, "Instrument id must not be null");
        this.asOf = Objects.requireNonNull(asOf, "asOf timestamp must not be null");
        this.payload = Map.copyOf(Objects.requireNonNull(payload, "payload map must not be null"));
    }

    public String getId() {
        return id;
    }

    public LocalDateTime getAsOf() {
        return asOf;
    }

    public Map<String, Object> getPayload() {
        return payload;
    }

    /**
     * Two PriceRecords are equal if they belong to the same instrument and timestamp.
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PriceRecord that)) return false;
        return id.equals(that.id) && asOf.equals(that.asOf);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, asOf);
    }

    @Override
    public String toString() {
        return "PriceRecord{" +
                "id='" + id + '\'' +
                ", asOf=" + asOf +
                ", payload=" + payload +
                '}';
    }
}
