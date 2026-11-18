package com.backend.analyticsservice.support;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.springframework.boot.test.util.TestPropertyValues;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;

import javax.sql.DataSource;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Set;

public final class EmbeddedDatabase {

    public static final String SERVICE_DATABASE = "analytics_db";

    private static EmbeddedPostgres postgres;
    private static final Set<String> databases = new HashSet<>();

    private EmbeddedDatabase() {
    }

    public static synchronized DataSource dataSource(String name) {
        createIfMissing(name);
        return server().getDatabase("postgres", name);
    }

    public static synchronized String jdbcUrl(String name) {
        createIfMissing(name);
        return server().getJdbcUrl("postgres", name);
    }

    private static EmbeddedPostgres server() {
        if (postgres == null) {
            try {
                postgres = EmbeddedPostgres.start();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try {
                    postgres.close();
                } catch (IOException ignored) {
                }
            }));
        }
        return postgres;
    }

    private static void createIfMissing(String name) {
        if (databases.contains(name)) {
            return;
        }
        try (Connection connection = server().getPostgresDatabase().getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("create database " + name);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not create database " + name, e);
        }
        databases.add(name);
    }

    public static class Initializer implements ApplicationContextInitializer<ConfigurableApplicationContext> {

        @Override
        public void initialize(ConfigurableApplicationContext context) {
            TestPropertyValues.of(
                    "spring.datasource.url=" + jdbcUrl(SERVICE_DATABASE),
                    "spring.datasource.username=postgres",
                    "spring.datasource.password="
            ).applyTo(context);
        }
    }
}
