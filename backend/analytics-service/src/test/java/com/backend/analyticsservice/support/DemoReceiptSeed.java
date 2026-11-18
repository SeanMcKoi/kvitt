package com.backend.analyticsservice.support;

import org.flywaydb.core.Flyway;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.nio.file.Files;
import java.nio.file.Path;

import static com.backend.analyticsservice.support.TestDatabase.POSTGRES;

public final class DemoReceiptSeed {

    public static final long DEMO_USER = 1L;

    private static final String DATABASE = "receipt_db";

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

            POSTGRES.start();
            new JdbcTemplate(new DriverManagerDataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()))
                    .execute("create database " + DATABASE);

            var dataSource = new DriverManagerDataSource(
                    "jdbc:postgresql://" + POSTGRES.getHost() + ":" + POSTGRES.getMappedPort(5432) + "/" + DATABASE,
                    POSTGRES.getUsername(),
                    POSTGRES.getPassword()
            );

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
