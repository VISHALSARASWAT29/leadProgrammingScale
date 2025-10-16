package com.example.price.app;

import com.example.price.model.PriceRecord;
import com.example.price.service.InMemoryLastValuePriceService;
import com.example.price.service.LastValuePriceService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 🚀 APPLICATION ENTRY POINT
 *
 * DemoRunner starts the Last Value Price Service as a standalone application.
 *
 * 🧱 Responsibilities:
 *  - Bootstraps the service (in-memory implementation)
 *  - Simulates producer activity (batch uploads)
 *  - Simulates consumer retrieval (latest price lookup)
 *
 * 🧠 Design Notes:
 *  - This acts as a simple console-based simulation — not a web server.
 *  - For production, this logic could be moved into a REST controller or message consumer.
 */
public class DemoRunner {

    public static void main(String[] args) {
        System.out.println("📈 Starting Last Value Price Service Demo...\n");

        // 1️⃣ Initialize the service (in-memory implementation)
        LastValuePriceService service = new InMemoryLastValuePriceService();

        try {
            // 2️⃣ Start a batch upload
            String batchId = "BATCH_001";
            service.startBatch(batchId);
            System.out.println("✅ Batch started: " + batchId);

            // 3️⃣ Simulate producer uploading price records
            List<PriceRecord> records = List.of(
                    new PriceRecord("AAPL", LocalDateTime.now().minusMinutes(5), Map.of("price", 125.4, "currency", "USD")),
                    new PriceRecord("GOOG", LocalDateTime.now().minusMinutes(3), Map.of("price", 2798.2, "currency", "USD")),
                    new PriceRecord("TSLA", LocalDateTime.now(), Map.of("price", 742.5, "currency", "USD"))
            );
            service.uploadPrices(batchId, records);
            System.out.println("📦 Uploaded " + records.size() + " records to batch: " + batchId);

            // 4️⃣ Complete the batch (commit atomically)
            service.completeBatch(batchId);
            System.out.println("✅ Batch completed and committed successfully.");

            // 5️⃣ Simulate a consumer fetching latest prices
            System.out.println("\n💹 Fetching latest prices for consumers:");
            for (String instrument : List.of("AAPL", "GOOG", "TSLA")) {
                service.getLastPrice(instrument).ifPresentOrElse(
                        record -> System.out.printf(" - %s → %s%n", record.getId(), record.getPayload()),
                        () -> System.out.printf(" - %s → No price found%n", instrument)
                );
            }

            System.out.println("\n✅ Demo completed successfully. System functioning as expected.");

        } catch (Exception ex) {
            System.err.println("❌ Error during execution: " + ex.getMessage());
            ex.printStackTrace();
        }

        System.out.println("\n📊 Shutting down Last Value Price Service...");
    }
}
