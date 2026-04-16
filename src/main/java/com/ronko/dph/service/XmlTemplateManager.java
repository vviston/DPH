package com.ronko.dph.service;

import com.ronko.dph.DphApplication;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Manages XML template files for DPHDP3 and DPHKH1 generation.
 * Templates are stored in ~/.dph/templates/ directory.
 */
public class XmlTemplateManager {

    private static final Path CONFIG_DIR = Path.of(System.getProperty("user.home"), ".dph");
    private static final Path TEMPLATE_DIR = CONFIG_DIR.resolve("templates");
    private static final String DPHDP3_TEMPLATE_FILE = "dphdp3-template.xml";
    private static final String DPHKH1_TEMPLATE_FILE = "dphkh1-template.xml";

    private static XmlTemplateManager instance;

    private XmlTemplateManager() {
        ensureTemplateDirectoryExists();
    }

    public static XmlTemplateManager getInstance() {
        if (instance == null) {
            instance = new XmlTemplateManager();
        }
        return instance;
    }

    /**
     * Load the DPHDP3 template. If custom template exists, use it; otherwise use default.
     */
    public String loadDphdp3Template() throws IOException {
        Path customPath = TEMPLATE_DIR.resolve(DPHDP3_TEMPLATE_FILE);
        if (Files.exists(customPath)) {
            return Files.readString(customPath, StandardCharsets.UTF_8);
        }
        return loadDefaultTemplate("dphdp3-template.xml");
    }

    /**
     * Load the DPHKH1 template. If custom template exists, use it; otherwise use default.
     */
    public String loadDphkh1Template() throws IOException {
        Path customPath = TEMPLATE_DIR.resolve(DPHKH1_TEMPLATE_FILE);
        if (Files.exists(customPath)) {
            return Files.readString(customPath, StandardCharsets.UTF_8);
        }
        return loadDefaultTemplate("dphkh1-template.xml");
    }

    /**
     * Save a custom DPHDP3 template.
     */
    public void saveDphdp3Template(String content) throws IOException {
        ensureTemplateDirectoryExists();
        Path path = TEMPLATE_DIR.resolve(DPHDP3_TEMPLATE_FILE);
        Files.writeString(path, content, StandardCharsets.UTF_8);
    }

    /**
     * Save a custom DPHKH1 template.
     */
    public void saveDphkh1Template(String content) throws IOException {
        ensureTemplateDirectoryExists();
        Path path = TEMPLATE_DIR.resolve(DPHKH1_TEMPLATE_FILE);
        Files.writeString(path, content, StandardCharsets.UTF_8);
    }

    /**
     * Reset DPHDP3 template to default by deleting the custom one.
     */
    public void resetDphdp3ToDefault() throws IOException {
        Path path = TEMPLATE_DIR.resolve(DPHDP3_TEMPLATE_FILE);
        Files.deleteIfExists(path);
    }

    /**
     * Reset DPHKH1 template to default by deleting the custom one.
     */
    public void resetDphkh1ToDefault() throws IOException {
        Path path = TEMPLATE_DIR.resolve(DPHKH1_TEMPLATE_FILE);
        Files.deleteIfExists(path);
    }

    /**
     * Check if a custom DPHDP3 template exists.
     */
    public boolean hasCustomDphdp3Template() {
        return Files.exists(TEMPLATE_DIR.resolve(DPHDP3_TEMPLATE_FILE));
    }

    /**
     * Check if a custom DPHKH1 template exists.
     */
    public boolean hasCustomDphkh1Template() {
        return Files.exists(TEMPLATE_DIR.resolve(DPHKH1_TEMPLATE_FILE));
    }

    /**
     * Get the default DPHDP3 template from resources.
     */
    public String getDefaultDphdp3Template() throws IOException {
        return loadDefaultTemplate("dphdp3-template.xml");
    }

    /**
     * Get the default DPHKH1 template from resources.
     */
    public String getDefaultDphkh1Template() throws IOException {
        return loadDefaultTemplate("dphkh1-template.xml");
    }

    private String loadDefaultTemplate(String filename) throws IOException {
        try (InputStream is = DphApplication.class.getResourceAsStream("templates/" + filename)) {
            if (is == null) {
                throw new IOException("Default template not found: " + filename);
            }
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private void ensureTemplateDirectoryExists() {
        try {
            if (!Files.exists(TEMPLATE_DIR)) {
                Files.createDirectories(TEMPLATE_DIR);
            }
        } catch (IOException e) {
            System.err.println("Failed to create template directory: " + e.getMessage());
        }
    }
}
