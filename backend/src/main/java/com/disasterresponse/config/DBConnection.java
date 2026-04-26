package com.disasterresponse.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;
import java.util.Properties;

/**
 * Lightweight JDBC helper for environments that still expect a DBConnection class.
 * The Spring Boot application itself uses the configured DataSource, but this class
 * reads the same local db.properties file and can open a direct JDBC connection.
 */
public final class DBConnection {

    private static final List<Path> EXTERNAL_CONFIG_PATHS = List.of(
            Path.of("db.properties"),
            Path.of("../db.properties")
    );

    private DBConnection() {}

    public static Connection getConnection() throws SQLException {
        Properties properties = loadDatabaseProperties();
        String url = requiredProperty(properties, "spring.datasource.url");
        String username = requiredProperty(properties, "spring.datasource.username");
        String password = requiredProperty(properties, "spring.datasource.password");
        return DriverManager.getConnection(url, username, password);
    }

    public static Properties loadDatabaseProperties() {
        Properties properties = new Properties();

        for (Path path : EXTERNAL_CONFIG_PATHS) {
            if (!Files.exists(path)) {
                continue;
            }

            try (InputStream inputStream = Files.newInputStream(path)) {
                properties.load(inputStream);
                return properties;
            } catch (IOException ex) {
                throw new IllegalStateException("Failed to read database settings from " + path.toAbsolutePath(), ex);
            }
        }

        throw new IllegalStateException("db.properties was not found. Create it from db.properties.example in the project root.");
    }

    private static String requiredProperty(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing required database property: " + key);
        }
        return value.trim();
    }
}
