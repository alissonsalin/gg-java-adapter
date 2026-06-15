package com.gg.adapter.config;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Unit tests for AdapterConfig configuration loading and validation.
 */
public class AdapterConfigTest {
    private Path tempDir;
    private String originalWorkingDir;

    @Before
    public void setUp() throws IOException {
        tempDir = Files.createTempDirectory("gg-adapter-test");
        originalWorkingDir = System.getProperty("user.dir");
        System.setProperty("user.dir", tempDir.toString());
    }

    @After
    public void tearDown() throws IOException {
        System.setProperty("user.dir", originalWorkingDir);
        System.clearProperty("gg.adapter.config");
        // Clean up temp directory
        Files.walk(tempDir)
            .sorted(java.util.Comparator.reverseOrder())
            .forEach(path -> {
                try {
                    Files.delete(path);
                } catch (IOException e) {
                    // Ignore
                }
            });
    }

    @Test
    public void testLoadConfigurationFromDefaultLocation() throws IOException {
        // Create gg-adapter.properties in temp directory
        String content = "mysql.host=localhost\n" +
            "mysql.user=root\n" +
            "mysql.password=admin\n" +
            "output.dir=/tmp/output\n";
        Files.write(Paths.get(tempDir.toString(), "gg-adapter.properties"), content.getBytes());

        // Load configuration (changes working directory in setUp)
        AdapterConfig config = new AdapterConfig();

        assertEquals("localhost", config.getMysqlHost());
        assertEquals("root", config.getMysqlUser());
        assertEquals("admin", config.getMysqlPassword());
        assertEquals("/tmp/output", config.getOutputDir());
    }

    @Test
    public void testConfigurationDefaults() throws IOException {
        String content = "mysql.host=localhost\n" +
            "mysql.user=root\n" +
            "mysql.password=admin\n" +
            "output.dir=/tmp/output\n";
        Files.write(Paths.get(tempDir.toString(), "gg-adapter.properties"), content.getBytes());

        AdapterConfig config = new AdapterConfig();

        // Check defaults
        assertEquals(3306, config.getMysqlPort());
        assertEquals("mysql10", config.getMysqlDatabase());
        assertEquals(10000, config.getRotationMaxRecords());
        assertTrue(config.getMysqlJdbcParams().contains("useSSL=false"));
    }

    @Test
    public void testMissingRequiredProperty() throws IOException {
        String content = "mysql.host=localhost\n" +
            "mysql.user=root\n"; // Missing password and output.dir
        Files.write(Paths.get(tempDir.toString(), "gg-adapter.properties"), content.getBytes());

        assertThrows(IllegalStateException.class, AdapterConfig::new);
    }

    @Test
    public void testEmptyRequiredProperty() throws IOException {
        String content = "mysql.host=localhost\n" +
            "mysql.user=root\n" +
            "mysql.password=\n" + // Empty password
            "output.dir=/tmp/output\n";
        Files.write(Paths.get(tempDir.toString(), "gg-adapter.properties"), content.getBytes());

        assertThrows(IllegalStateException.class, AdapterConfig::new);
    }

    @Test
    public void testCustomRotationMaxRecords() throws IOException {
        String content = "mysql.host=localhost\n" +
            "mysql.user=root\n" +
            "mysql.password=admin\n" +
            "output.dir=/tmp/output\n" +
            "rotation.maxRecords=50000\n";
        Files.write(Paths.get(tempDir.toString(), "gg-adapter.properties"), content.getBytes());

        AdapterConfig config = new AdapterConfig();

        assertEquals(50000, config.getRotationMaxRecords());
    }

    @Test
    public void testInvalidRotationMaxRecords() throws IOException {
        String content = "mysql.host=localhost\n" +
            "mysql.user=root\n" +
            "mysql.password=admin\n" +
            "output.dir=/tmp/output\n" +
            "rotation.maxRecords=invalid\n";
        Files.write(Paths.get(tempDir.toString(), "gg-adapter.properties"), content.getBytes());

        AdapterConfig config = new AdapterConfig();
        // Should fall back to default
        assertEquals(10000, config.getRotationMaxRecords());
    }

    @Test
    public void testInvalidMysqlPort() throws IOException {
        String content = "mysql.host=localhost\n" +
            "mysql.user=root\n" +
            "mysql.password=admin\n" +
            "output.dir=/tmp/output\n" +
            "mysql.port=notanumber\n";
        Files.write(Paths.get(tempDir.toString(), "gg-adapter.properties"), content.getBytes());

        AdapterConfig config = new AdapterConfig();
        // Should fall back to default
        assertEquals(3306, config.getMysqlPort());
    }

    @Test
    public void testPasswordRedactionInToString() throws IOException {
        String content = "mysql.host=localhost\n" +
            "mysql.user=root\n" +
            "mysql.password=secretpassword123\n" +
            "output.dir=/tmp/output\n";
        Files.write(Paths.get(tempDir.toString(), "gg-adapter.properties"), content.getBytes());

        AdapterConfig config = new AdapterConfig();
        String toStringValue = config.toString();

        // Should contain REDACTED, not the actual password
        assertTrue(toStringValue.contains("[REDACTED]"));
        assertFalse(toStringValue.contains("secretpassword123"));
    }

    @Test
    public void testBuildMysqlJdbcUrl() throws IOException {
        String content = "mysql.host=db.example.com\n" +
            "mysql.port=3307\n" +
            "mysql.database=mydb\n" +
            "mysql.user=root\n" +
            "mysql.password=admin\n" +
            "output.dir=/tmp/output\n" +
            "mysql.jdbcParams=useSSL=true&allowPublicKeyRetrieval=false\n";
        Files.write(Paths.get(tempDir.toString(), "gg-adapter.properties"), content.getBytes());

        AdapterConfig config = new AdapterConfig();
        String jdbcUrl = config.buildMysqlJdbcUrl();

        assertEquals(
            "jdbc:mysql://db.example.com:3307/mydb?useSSL=true&allowPublicKeyRetrieval=false",
            jdbcUrl
        );
    }

    @Test
    public void testConfigurationFileNotFound() {
        System.clearProperty("gg.adapter.config");
        // Don't create the properties file
        assertThrows(IllegalStateException.class, AdapterConfig::new);
    }

    @Test
    public void testAllPropertiesSet() throws IOException {
        String content = "mysql.host=localhost\n" +
            "mysql.port=3306\n" +
            "mysql.database=mysql10\n" +
            "mysql.user=root\n" +
            "mysql.password=admin\n" +
            "output.dir=/app/output\n" +
            "rotation.maxRecords=25000\n" +
            "mysql.jdbcParams=useSSL=false\n";
        Files.write(Paths.get(tempDir.toString(), "gg-adapter.properties"), content.getBytes());

        AdapterConfig config = new AdapterConfig();

        assertEquals("localhost", config.getMysqlHost());
        assertEquals(3306, config.getMysqlPort());
        assertEquals("mysql10", config.getMysqlDatabase());
        assertEquals("root", config.getMysqlUser());
        assertEquals("admin", config.getMysqlPassword());
        assertEquals("/app/output", config.getOutputDir());
        assertEquals(25000, config.getRotationMaxRecords());
        assertEquals("useSSL=false", config.getMysqlJdbcParams());
    }
}
