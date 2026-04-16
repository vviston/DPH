package com.ronko.dph.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for SchemaManager - downloading and caching XSD schemas from MF ČR.
 */
class SchemaManagerTest {

    private SchemaManager schemaManager;

    @BeforeEach
    void setUp() {
        schemaManager = SchemaManager.getInstance();
    }

    @Test
    void testDphdp3SchemaDownload() throws IOException {
        System.out.println("Testing DPHDP3 schema download from MF ČR...");

        // Force download of DPHDP3 schema
        schemaManager.updateDphdp3Schema();

        // Verify schema was downloaded
        assertTrue(schemaManager.hasDphdp3Schema(),
                "DPHDP3 schema should be downloaded");

        // Verify we can get the schema content
        String schema = schemaManager.getDphdp3Schema();
        assertNotNull(schema, "Schema content should not be null");
        assertFalse(schema.isEmpty(), "Schema content should not be empty");

        // Verify it's actually an XSD schema
        assertTrue(schema.contains("<?xml"), "Schema should be XML");
        assertTrue(schema.contains("schema") || schema.contains("xsd"),
                "Schema should contain XSD elements");

        System.out.println("✓ DPHDP3 schema downloaded successfully");
        System.out.println("  Schema size: " + schema.length() + " characters");
    }

    @Test
    void testDphkh1SchemaDownload() throws IOException {
        System.out.println("Testing DPHKH1 schema download from MF ČR...");

        // Force download of DPHKH1 schema
        schemaManager.updateDphkh1Schema();

        // Verify schema was downloaded
        assertTrue(schemaManager.hasDphkh1Schema(),
                "DPHKH1 schema should be downloaded");

        // Verify we can get the schema content
        String schema = schemaManager.getDphkh1Schema();
        assertNotNull(schema, "Schema content should not be null");
        assertFalse(schema.isEmpty(), "Schema content should not be empty");

        // Verify it's actually an XSD schema
        assertTrue(schema.contains("<?xml"), "Schema should be XML");
        assertTrue(schema.contains("schema") || schema.contains("xsd"),
                "Schema should contain XSD elements");

        System.out.println("✓ DPHKH1 schema downloaded successfully");
        System.out.println("  Schema size: " + schema.length() + " characters");
    }

    @Test
    void testSchemaTimestamp() throws IOException {
        System.out.println("Testing schema timestamp tracking...");

        // Download schema
        schemaManager.updateDphdp3Schema();

        // Get timestamp
        Instant timestamp = schemaManager.getDphdp3SchemaLastUpdate();

        assertNotNull(timestamp, "Timestamp should not be null");
        assertNotEquals(Instant.EPOCH, timestamp,
                "Timestamp should be set after download");

        // Timestamp should be recent (within last minute)
        Instant now = Instant.now();
        assertTrue(timestamp.isBefore(now) || timestamp.equals(now),
                "Timestamp should not be in the future");

        long secondsAgo = now.getEpochSecond() - timestamp.getEpochSecond();
        assertTrue(secondsAgo < 120,
                "Timestamp should be recent (within 2 minutes), was " + secondsAgo + " seconds ago");

        System.out.println("✓ Schema timestamp is correct: " + timestamp);
    }

    @Test
    void testSchemaCaching() throws IOException {
        System.out.println("Testing schema caching functionality...");

        // Download schema
        schemaManager.updateDphdp3Schema();
        String firstDownload = schemaManager.getDphdp3Schema();
        Instant firstTimestamp = schemaManager.getDphdp3SchemaLastUpdate();

        // Get schema again (should use cache)
        String secondGet = schemaManager.getDphdp3Schema();

        // Content should be the same
        assertEquals(firstDownload, secondGet,
                "Cached schema should match original");

        System.out.println("✓ Schema caching works correctly");
    }

    @Test
    void testClearCache() throws IOException {
        System.out.println("Testing cache clearing...");

        // Download schemas
        schemaManager.updateDphdp3Schema();
        schemaManager.updateDphkh1Schema();

        assertTrue(schemaManager.hasDphdp3Schema(), "DPHDP3 should be cached");
        assertTrue(schemaManager.hasDphkh1Schema(), "DPHKH1 should be cached");

        // Clear cache
        schemaManager.clearCache();

        assertFalse(schemaManager.hasDphdp3Schema(),
                "DPHDP3 cache should be cleared");
        assertFalse(schemaManager.hasDphkh1Schema(),
                "DPHKH1 cache should be cleared");

        System.out.println("✓ Cache cleared successfully");
    }

    @Test
    void testSchemaContentStructure() throws IOException {
        System.out.println("Testing schema content structure...");

        // Download DPHDP3 schema
        String dphdp3Schema = schemaManager.getDphdp3Schema();

        // Verify XSD schema structure
        assertTrue(dphdp3Schema.contains("xmlns:xs=") ||
                        dphdp3Schema.contains("xmlns:xsd="),
                "Schema should have XSD namespace");
        assertTrue(dphdp3Schema.contains("element") ||
                        dphdp3Schema.contains("complexType"),
                "Schema should define elements or types");

        // Download DPHKH1 schema
        String dphkh1Schema = schemaManager.getDphkh1Schema();

        assertTrue(dphkh1Schema.contains("xmlns:xs=") ||
                        dphkh1Schema.contains("xmlns:xsd="),
                "Schema should have XSD namespace");
        assertTrue(dphkh1Schema.contains("element") ||
                        dphkh1Schema.contains("complexType"),
                "Schema should define elements or types");

        System.out.println("✓ Both schemas have valid XSD structure");
    }
}
