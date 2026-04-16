package com.ronko.dph.service;

import com.ronko.dph.model.UserSettings;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Manages XSD schema files for XML validation.
 * Downloads schemas from official URLs and caches them locally.
 * Automatically updates schemas if they are older than 30 days.
 */
public class SchemaManager {

    private static final Path CONFIG_DIR = Path.of(System.getProperty("user.home"), ".dph");
    private static final Path SCHEMA_DIR = CONFIG_DIR.resolve("schemas");
    private static final String DPHDP3_SCHEMA_FILE = "dphdp3_epo2.xsd";
    private static final String DPHKH1_SCHEMA_FILE = "dphkh1_epo2.xsd";
    private static final String DPHDP3_TIMESTAMP_FILE = "dphdp3_epo2.timestamp";
    private static final String DPHKH1_TIMESTAMP_FILE = "dphkh1_epo2.timestamp";
    private static final String SESSION_MARKER_FILE = "session.marker";

    private static SchemaManager instance;
    private UserSettings settings;
    private boolean schemasUpdatedThisSession = false;

    private SchemaManager() {
        settings = UserSettings.getInstance();
        ensureSchemaDirectoryExists();
    }

    public static SchemaManager getInstance() {
        if (instance == null) {
            instance = new SchemaManager();
        }
        return instance;
    }

    /**
     * Get DPHDP3 schema content. Updates on first call per session, uses cache as fallback.
     */
    public String getDphdp3Schema() throws IOException {
        Path schemaPath = SCHEMA_DIR.resolve(DPHDP3_SCHEMA_FILE);
        Path timestampPath = SCHEMA_DIR.resolve(DPHDP3_TIMESTAMP_FILE);

        // Try to update schema if not yet updated this session
        if (!schemasUpdatedThisSession) {
            try {
                downloadSchema(settings.getDphdp3SchemaUrl(), schemaPath, timestampPath);
            } catch (IOException e) {
                System.err.println("Failed to update DPHDP3 schema, using cached version: " + e.getMessage());
                // If download fails and no cache exists, rethrow
                if (!Files.exists(schemaPath)) {
                    throw new IOException("Schéma DPHDP3 není k dispozici. Připojte se k internetu a zkuste znovu.", e);
                }
            }
        }

        return Files.readString(schemaPath, StandardCharsets.UTF_8);
    }

    /**
     * Get DPHKH1 schema content. Updates on first call per session, uses cache as fallback.
     */
    public String getDphkh1Schema() throws IOException {
        Path schemaPath = SCHEMA_DIR.resolve(DPHKH1_SCHEMA_FILE);
        Path timestampPath = SCHEMA_DIR.resolve(DPHKH1_TIMESTAMP_FILE);

        // Try to update schema if not yet updated this session
        if (!schemasUpdatedThisSession) {
            try {
                downloadSchema(settings.getDphkh1SchemaUrl(), schemaPath, timestampPath);
            } catch (IOException e) {
                System.err.println("Failed to update DPHKH1 schema, using cached version: " + e.getMessage());
                // If download fails and no cache exists, rethrow
                if (!Files.exists(schemaPath)) {
                    throw new IOException("Schéma DPHKH1 není k dispozici. Připojte se k internetu a zkuste znovu.", e);
                }
            }
        }

        return Files.readString(schemaPath, StandardCharsets.UTF_8);
    }

    /**
     * Initialize schemas at application startup. Downloads both schemas in the background.
     * This ensures schemas are updated at the start of each session.
     */
    public void initializeSchemasAsync() {
        Thread updateThread = new Thread(() -> {
            try {
                System.out.println("Initializing XSD schemas from MF ČR...");

                Path dphdp3Path = SCHEMA_DIR.resolve(DPHDP3_SCHEMA_FILE);
                Path dphdp3TimestampPath = SCHEMA_DIR.resolve(DPHDP3_TIMESTAMP_FILE);

                Path dphkh1Path = SCHEMA_DIR.resolve(DPHKH1_SCHEMA_FILE);
                Path dphkh1TimestampPath = SCHEMA_DIR.resolve(DPHKH1_TIMESTAMP_FILE);

                boolean dphdp3Success = false;
                boolean dphkh1Success = false;

                // Try to download DPHDP3 schema
                try {
                    downloadSchema(settings.getDphdp3SchemaUrl(), dphdp3Path, dphdp3TimestampPath);
                    dphdp3Success = true;
                    System.out.println("DPHDP3 schema updated successfully");
                } catch (IOException e) {
                    System.err.println("Failed to update DPHDP3 schema: " + e.getMessage());
                }

                // Try to download DPHKH1 schema
                try {
                    downloadSchema(settings.getDphkh1SchemaUrl(), dphkh1Path, dphkh1TimestampPath);
                    dphkh1Success = true;
                    System.out.println("DPHKH1 schema updated successfully");
                } catch (IOException e) {
                    System.err.println("Failed to update DPHKH1 schema: " + e.getMessage());
                }

                if (dphdp3Success || dphkh1Success) {
                    schemasUpdatedThisSession = true;
                }

                System.out.println("Schema initialization complete");
            } catch (Exception e) {
                System.err.println("Error during schema initialization: " + e.getMessage());
            }
        });

        updateThread.setDaemon(true);
        updateThread.setName("SchemaUpdater");
        updateThread.start();
    }

    /**
     * Force update of DPHDP3 schema from server.
     */
    public void updateDphdp3Schema() throws IOException {
        Path schemaPath = SCHEMA_DIR.resolve(DPHDP3_SCHEMA_FILE);
        Path timestampPath = SCHEMA_DIR.resolve(DPHDP3_TIMESTAMP_FILE);
        downloadSchema(settings.getDphdp3SchemaUrl(), schemaPath, timestampPath);
        schemasUpdatedThisSession = true;
    }

    /**
     * Force update of DPHKH1 schema from server.
     */
    public void updateDphkh1Schema() throws IOException {
        Path schemaPath = SCHEMA_DIR.resolve(DPHKH1_SCHEMA_FILE);
        Path timestampPath = SCHEMA_DIR.resolve(DPHKH1_TIMESTAMP_FILE);
        downloadSchema(settings.getDphkh1SchemaUrl(), schemaPath, timestampPath);
        schemasUpdatedThisSession = true;
    }

    /**
     * Get the last update time for DPHDP3 schema.
     */
    public Instant getDphdp3SchemaLastUpdate() {
        Path timestampPath = SCHEMA_DIR.resolve(DPHDP3_TIMESTAMP_FILE);
        return getSchemaTimestamp(timestampPath);
    }

    /**
     * Get the last update time for DPHKH1 schema.
     */
    public Instant getDphkh1SchemaLastUpdate() {
        Path timestampPath = SCHEMA_DIR.resolve(DPHKH1_TIMESTAMP_FILE);
        return getSchemaTimestamp(timestampPath);
    }

    /**
     * Check if DPHDP3 schema is cached locally.
     */
    public boolean hasDphdp3Schema() {
        return Files.exists(SCHEMA_DIR.resolve(DPHDP3_SCHEMA_FILE));
    }

    /**
     * Check if DPHKH1 schema is cached locally.
     */
    public boolean hasDphkh1Schema() {
        return Files.exists(SCHEMA_DIR.resolve(DPHKH1_SCHEMA_FILE));
    }

    /**
     * Clear all cached schemas and reset session flag.
     */
    public void clearCache() throws IOException {
        Files.deleteIfExists(SCHEMA_DIR.resolve(DPHDP3_SCHEMA_FILE));
        Files.deleteIfExists(SCHEMA_DIR.resolve(DPHKH1_SCHEMA_FILE));
        Files.deleteIfExists(SCHEMA_DIR.resolve(DPHDP3_TIMESTAMP_FILE));
        Files.deleteIfExists(SCHEMA_DIR.resolve(DPHKH1_TIMESTAMP_FILE));
        schemasUpdatedThisSession = false;
    }

    private Instant getSchemaTimestamp(Path timestampPath) {
        try {
            if (Files.exists(timestampPath)) {
                String timestamp = Files.readString(timestampPath, StandardCharsets.UTF_8);
                return Instant.parse(timestamp);
            }
        } catch (Exception e) {
            System.err.println("Failed to read schema timestamp: " + e.getMessage());
        }
        return Instant.EPOCH;
    }

    private void downloadSchema(String urlString, Path schemaPath, Path timestampPath) throws IOException {
        System.out.println("Downloading schema from: " + urlString);

        try {
            URI uri = URI.create(urlString);
            HttpURLConnection connection = (HttpURLConnection) uri.toURL().openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(10000); // 10 seconds
            connection.setReadTimeout(30000); // 30 seconds
            connection.setRequestProperty("User-Agent", "DPH Application/1.0");

            int responseCode = connection.getResponseCode();
            if (responseCode != 200) {
                throw new IOException("Failed to download schema. HTTP response code: " + responseCode);
            }

            try (InputStream is = connection.getInputStream()) {
                byte[] schemaContent = is.readAllBytes();
                Files.write(schemaPath, schemaContent);

                // Update timestamp
                Files.writeString(timestampPath, Instant.now().toString(), StandardCharsets.UTF_8);

                System.out.println("Schema downloaded successfully to: " + schemaPath);
            }
        } catch (IOException e) {
            System.err.println("Failed to download schema: " + e.getMessage());
            throw e;
        }
    }

    private void ensureSchemaDirectoryExists() {
        try {
            if (!Files.exists(SCHEMA_DIR)) {
                Files.createDirectories(SCHEMA_DIR);
            }
        } catch (IOException e) {
            System.err.println("Failed to create schema directory: " + e.getMessage());
        }
    }
}
