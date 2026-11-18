package com.backend.analyticsservice.support;

import org.flywaydb.core.Flyway;
import org.springframework.jdbc.core.JdbcTemplate;

import java.nio.file.Files;
import java.nio.file.Path;

public final class DemoReceiptSeed {

    public static final long DEMO_USER = 1L;

    private static final Path RECEIPT_MIGRATIONS =
            Path.of("..", "receipt-service", "src", "main", "resources", "db", "migration");

    private static JdbcTemplate receiptDatabase;

    private DemoReceiptSeed() {
    }

    public static synchronized JdbcTemplate receiptDatabase() {
        if (receiptDatabase == null) {
            if (!Files.isDirectory(RECEIPT_MIGRATIONS)) {
                throw new IllegalStateException("receipt-service migrations not found at " + RECEIPT_MIGRATIONS.toAbsolutePath());
            }

            var dataSource = EmbeddedDatabase.dataSource("receipt_db");

            Flyway.configure()
                    .dataSource(dataSource)
                    .locations("filesystem:" + RECEIPT_MIGRATIONS.toAbsolutePath())
                    .load()
                    .migrate();

            receiptDatabase = new JdbcTemplate(dataSource);
        }
        return receiptDatabase;
    }
}
