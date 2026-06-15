package com.gg.adapter.config;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Properties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Loads and validates GoldenGate adapter configuration from gg-adapter.properties file.
 * Configuration can be loaded from:
 * 1. Path specified by JVM system property 'gg.adapter.config'
 * 2. Working directory: gg-adapter.properties
 */
public class AdapterConfig {
    private static final Logger logger = LoggerFactory.getLogger(AdapterConfig.class);

    private static final String CONFIG_PROPERTY = "gg.adapter.config";
    private static final String DEFAULT_CONFIG_FILE = "gg-adapter.properties";
    private static final int DEFAULT_ROTATION_MAX_RECORDS = 10000;
    private static final int DEFAULT_MYSQL_PORT = 3306;
    private static final String DEFAULT_MYSQL_DATABASE = "mysql10";
    private static final String DEFAULT_TARGET_DATABASE = "GHCM";

    // Required properties
    private static final String MYSQL_HOST = "mysql.host";
    private static final String MYSQL_USER = "mysql.user";
    private static final String MYSQL_PASSWORD = "mysql.password";
    private static final String OUTPUT_DIR = "output.dir";

    // Optional properties with defaults
    private static final String MYSQL_PORT = "mysql.port";
    private static final String MYSQL_DATABASE = "mysql.database";
    private static final String MYSQL_JDBC_PARAMS = "mysql.jdbcParams";
    private static final String ROTATION_MAX_RECORDS = "rotation.maxRecords";
    private static final String TARGET_DATABASE = "target.database";

    private final Properties properties;

    /**
     * Load configuration from properties file.
     * @throws IllegalStateException if config file not found or required properties missing
     */
    public AdapterConfig() {
        this.properties = new Properties();
        loadConfiguration();
        validateRequiredProperties();
    }

    /**
     * Load configuration from the configured properties file.
     */
    private void loadConfiguration() {
        String configPath = resolveConfigPath();
        logger.info("Loading configuration from: {}", configPath);

        try (FileInputStream fis = new FileInputStream(configPath)) {
            properties.load(fis);
            logger.info("Configuration loaded successfully");
        } catch (IOException e) {
            String message = "Failed to load configuration from " + configPath + ": " + e.getMessage();
            logger.error(message);
            throw new IllegalStateException(message, e);
        }
    }

    /**
     * Resolve the configuration file path from system property or default location.
     */
    private String resolveConfigPath() {
        String configPath = System.getProperty(CONFIG_PROPERTY);
        if (configPath != null && !configPath.trim().isEmpty()) {
            logger.debug("Using config path from system property '{}': {}", CONFIG_PROPERTY, configPath);
            return configPath;
        }

        // Check if file exists in working directory
        if (Files.exists(Paths.get(DEFAULT_CONFIG_FILE))) {
            logger.debug("Using default config file from working directory: {}", DEFAULT_CONFIG_FILE);
            return DEFAULT_CONFIG_FILE;
        }

        throw new IllegalStateException(
            String.format(
                "Configuration file not found. Set system property '-%s' or place '%s' in working directory",
                CONFIG_PROPERTY,
                DEFAULT_CONFIG_FILE
            )
        );
    }

    /**
     * Validate that all required properties are present.
     */
    private void validateRequiredProperties() {
        String[] requiredProps = { MYSQL_HOST, MYSQL_USER, MYSQL_PASSWORD, OUTPUT_DIR };
        StringBuilder missing = new StringBuilder();

        for (String prop : requiredProps) {
            if (!properties.containsKey(prop) || properties.getProperty(prop).trim().isEmpty()) {
                missing.append(prop).append(", ");
            }
        }

        if (missing.length() > 0) {
            missing.setLength(missing.length() - 2); // Remove trailing ", "
            String message = "Missing required properties: " + missing;
            logger.error(message);
            throw new IllegalStateException(message);
        }

        logger.debug("All required properties validated");
    }

    // Getters with redaction for sensitive data

    public String getMysqlHost() {
        return getRequiredProperty(MYSQL_HOST);
    }

    public int getMysqlPort() {
        String port = properties.getProperty(MYSQL_PORT, String.valueOf(DEFAULT_MYSQL_PORT));
        try {
            return Integer.parseInt(port);
        } catch (NumberFormatException e) {
            logger.warn("Invalid mysql.port value '{}', using default {}", port, DEFAULT_MYSQL_PORT);
            return DEFAULT_MYSQL_PORT;
        }
    }

    public String getMysqlDatabase() {
        return properties.getProperty(MYSQL_DATABASE, DEFAULT_MYSQL_DATABASE);
    }

    public String getMysqlUser() {
        return getRequiredProperty(MYSQL_USER);
    }

    public String getMysqlPassword() {
        return getRequiredProperty(MYSQL_PASSWORD);
    }

    public String getMysqlJdbcParams() {
        return properties.getProperty(MYSQL_JDBC_PARAMS, "useSSL=false&serverTimezone=UTC");
    }

    public String getOutputDir() {
        return getRequiredProperty(OUTPUT_DIR);
    }

    public int getRotationMaxRecords() {
        String maxRecords = properties.getProperty(ROTATION_MAX_RECORDS, String.valueOf(DEFAULT_ROTATION_MAX_RECORDS));
        try {
            return Integer.parseInt(maxRecords);
        } catch (NumberFormatException e) {
            logger.warn("Invalid rotation.maxRecords value '{}', using default {}", maxRecords, DEFAULT_ROTATION_MAX_RECORDS);
            return DEFAULT_ROTATION_MAX_RECORDS;
        }
    }

    public String getTargetDatabase() {
        return properties.getProperty(TARGET_DATABASE, DEFAULT_TARGET_DATABASE);
    }

    /**
     * Build MySQL JDBC URL from configuration.
     * Format: jdbc:mysql://<host>:<port>/<database>?<jdbcParams>
     */
    public String buildMysqlJdbcUrl() {
        return String.format(
            "jdbc:mysql://%s:%d/%s?%s",
            getMysqlHost(),
            getMysqlPort(),
            getMysqlDatabase(),
            getMysqlJdbcParams()
        );
    }

    /**
     * Get a required property, ensuring it's not null or empty.
     */
    private String getRequiredProperty(String key) {
        String value = properties.getProperty(key);
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalStateException("Required property not set: " + key);
        }
        return value;
    }

    /**
     * toString with redacted password.
     */
    @Override
    public String toString() {
        return "AdapterConfig{" +
            "mysqlHost='" + getMysqlHost() + '\'' +
            ", mysqlPort=" + getMysqlPort() +
            ", mysqlDatabase='" + getMysqlDatabase() + '\'' +
            ", mysqlUser='" + getMysqlUser() + '\'' +
            ", mysqlPassword='" + "[REDACTED]" + '\'' +
            ", outputDir='" + getOutputDir() + '\'' +
            ", rotationMaxRecords=" + getRotationMaxRecords() +
            '}';
    }
}
