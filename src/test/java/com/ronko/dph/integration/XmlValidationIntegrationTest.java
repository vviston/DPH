package com.ronko.dph.integration;

import com.ronko.dph.model.DphSubmission;
import com.ronko.dph.model.UserSettings;
import com.ronko.dph.model.ValidationResult;
import com.ronko.dph.service.DphXmlGenerator;
import com.ronko.dph.service.SchemaManager;
import com.ronko.dph.service.XmlTemplateEngine;
import com.ronko.dph.service.XmlTemplateManager;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests validating generated XML against official XSD schemas from MF ČR.
 * This is the most important test - it verifies that our XML output is actually valid
 * according to the government's official schemas.
 */
class XmlValidationIntegrationTest {

    private static SchemaManager schemaManager;
    private static XmlTemplateEngine templateEngine;
    private static XmlTemplateManager templateManager;

    private UserSettings settings;
    private DphSubmission submission;
    private DphXmlGenerator xmlGenerator;

    @BeforeAll
    static void setUpClass() throws IOException {
        System.out.println("\n" + "=".repeat(80));
        System.out.println("XML VALIDATION INTEGRATION TESTS");
        System.out.println("Testing against official XSD schemas from MF ČR");
        System.out.println("=".repeat(80) + "\n");

        schemaManager = SchemaManager.getInstance();
        templateEngine = new XmlTemplateEngine();
        templateManager = XmlTemplateManager.getInstance();

        // Download fresh schemas from MF ČR
        System.out.println("Downloading official XSD schemas from MF ČR...");
        schemaManager.updateDphdp3Schema();
        schemaManager.updateDphkh1Schema();
        System.out.println("✓ Schemas downloaded successfully\n");
    }

    @BeforeEach
    void setUp() {
        // Set up test user settings
        settings = UserSettings.getInstance();
        settings.setDic("12345678");
        settings.setJmeno("Jan");
        settings.setPrijmeni("Novák");
        settings.setTitul("");
        settings.setEmail("jan.novak@example.com");
        settings.setCTelef("+420123456789");
        settings.setUlice("Testovací");
        settings.setCPop("123");
        settings.setCOrient("");
        settings.setNazObce("Praha");
        settings.setPsc("11000");
        settings.setStat("ČESKÁ REPUBLIKA");
        settings.setCUfo("3101");
        settings.setCPracufo("31011");
        settings.setCOkec("620100");
        settings.setTypPlatce("P");
        settings.setTrans("A");
        settings.setDapdphForma("B");
        settings.setKhdphForma("B");
        settings.setIdDats("");
        settings.setDicOdb("");

        // Set up test submission
        submission = new DphSubmission();
        submission.setYear(2024);
        submission.setMonth(12);
        submission.setSubmissionDate(LocalDate.of(2025, 1, 25));
        submission.setTaxDate(LocalDate.of(2024, 12, 31));
        submission.setInvoiceAmountWithVat(new BigDecimal("121000.00"));
        submission.setCostsAmount(new BigDecimal("0.00"));
        submission.setVatRate(21);
        submission.setInvoiceNumber("2024-12-001");

        // Initialize XML generator with settings and submission
        xmlGenerator = new DphXmlGenerator(settings, submission);
    }

    @Test
    void testDphdp3XmlValidatesAgainstOfficialSchema() throws Exception {
        System.out.println("Test: DPHDP3 XML validation against official XSD schema");
        System.out.println("-".repeat(60));

        // Generate XML using our templates
        String dphdp3Xml = xmlGenerator.generateDPHDP3AsString();

        assertNotNull(dphdp3Xml, "Generated XML should not be null");
        assertFalse(dphdp3Xml.isEmpty(), "Generated XML should not be empty");

        System.out.println("Generated XML length: " + dphdp3Xml.length() + " characters");
        System.out.println("\nFirst 500 characters of generated XML:");
        System.out.println(dphdp3Xml.substring(0, Math.min(500, dphdp3Xml.length())));
        System.out.println("...\n");

        // Validate against official XSD schema from MF ČR
        ValidationResult result = templateEngine.validateAgainstSchema(dphdp3Xml, "dphdp3");

        // Print validation results
        if (result.isValid()) {
            System.out.println("✓ VALIDATION PASSED");
            System.out.println("  Generated DPHDP3 XML is valid according to official MF ČR schema!");
        } else {
            System.out.println("✗ VALIDATION FAILED");
            System.out.println("  Errors:");
            for (String error : result.getErrors()) {
                System.out.println("    - " + error);
            }
        }

        // Assert validation passed
        assertTrue(result.isValid(),
                "Generated DPHDP3 XML should validate against official XSD schema. Errors: " +
                        String.join("; ", result.getErrors()));

        System.out.println("-".repeat(60) + "\n");
    }

    @Test
    void testDphkh1XmlValidatesAgainstOfficialSchema() throws Exception {
        System.out.println("Test: DPHKH1 XML validation against official XSD schema");
        System.out.println("-".repeat(60));

        // Generate XML using our templates
        String dphkh1Xml = xmlGenerator.generateDPHKH1AsString();

        assertNotNull(dphkh1Xml, "Generated XML should not be null");
        assertFalse(dphkh1Xml.isEmpty(), "Generated XML should not be empty");

        System.out.println("Generated XML length: " + dphkh1Xml.length() + " characters");
        System.out.println("\nFirst 500 characters of generated XML:");
        System.out.println(dphkh1Xml.substring(0, Math.min(500, dphkh1Xml.length())));
        System.out.println("...\n");

        // Validate against official XSD schema from MF ČR
        ValidationResult result = templateEngine.validateAgainstSchema(dphkh1Xml, "dphkh1");

        // Print validation results
        if (result.isValid()) {
            System.out.println("✓ VALIDATION PASSED");
            System.out.println("  Generated DPHKH1 XML is valid according to official MF ČR schema!");
        } else {
            System.out.println("✗ VALIDATION FAILED");
            System.out.println("  Errors:");
            for (String error : result.getErrors()) {
                System.out.println("    - " + error);
            }
        }

        // Assert validation passed
        assertTrue(result.isValid(),
                "Generated DPHKH1 XML should validate against official XSD schema. Errors: " +
                        String.join("; ", result.getErrors()));

        System.out.println("-".repeat(60) + "\n");
    }

    @Test
    void testDphdp3WithDifferentVatRates() throws Exception {
        System.out.println("Test: DPHDP3 validation with different VAT rates");
        System.out.println("-".repeat(60));

        int[] vatRates = {21, 12};

        for (int vatRate : vatRates) {
            System.out.println("\nTesting with VAT rate: " + vatRate + "%");

            submission.setVatRate(vatRate);
            // Recreate generator with updated submission
            xmlGenerator = new DphXmlGenerator(settings, submission);
            String xml = xmlGenerator.generateDPHDP3AsString();
            ValidationResult result = templateEngine.validateAgainstSchema(xml, "dphdp3");

            if (result.isValid()) {
                System.out.println("  ✓ Valid for VAT rate " + vatRate + "%");
            } else {
                System.out.println("  ✗ Invalid for VAT rate " + vatRate + "%");
                for (String error : result.getErrors()) {
                    System.out.println("    - " + error);
                }
            }

            assertTrue(result.isValid(),
                    "XML should be valid for VAT rate " + vatRate + "%");
        }

        System.out.println("-".repeat(60) + "\n");
    }

    @Test
    void testXmlWellFormedness() throws Exception {
        System.out.println("Test: XML well-formedness");
        System.out.println("-".repeat(60));

        String dphdp3Xml = xmlGenerator.generateDPHDP3AsString();
        String dphkh1Xml = xmlGenerator.generateDPHKH1AsString();

        // Check basic XML structure
        assertTrue(dphdp3Xml.startsWith("<?xml"), "DPHDP3 should start with XML declaration");
        assertTrue(dphdp3Xml.contains("<Pisemnost"), "DPHDP3 should contain Pisemnost element");
        assertTrue(dphdp3Xml.contains("<DPHDP3"), "DPHDP3 should contain DPHDP3 element");

        assertTrue(dphkh1Xml.startsWith("<?xml"), "DPHKH1 should start with XML declaration");
        assertTrue(dphkh1Xml.contains("<Pisemnost"), "DPHKH1 should contain Pisemnost element");
        assertTrue(dphkh1Xml.contains("<DPHKH1"), "DPHKH1 should contain DPHKH1 element");

        System.out.println("✓ Both XML documents are well-formed");
        System.out.println("-".repeat(60) + "\n");
    }

    @Test
    void testGeneratedXmlContainsRequiredData() throws Exception {
        System.out.println("Test: Generated XML contains required data");
        System.out.println("-".repeat(60));

        String dphdp3Xml = xmlGenerator.generateDPHDP3AsString();

        // Verify critical data is present
        assertTrue(dphdp3Xml.contains(settings.getDic()),
                "XML should contain user's DIČ");
        assertTrue(dphdp3Xml.contains(settings.getJmeno()),
                "XML should contain user's name");
        assertTrue(dphdp3Xml.contains(settings.getPrijmeni()),
                "XML should contain user's surname");
        assertTrue(dphdp3Xml.contains(String.valueOf(submission.getYear())),
                "XML should contain submission year");
        assertTrue(dphdp3Xml.contains(String.format("%02d", submission.getMonth())),
                "XML should contain submission month");

        System.out.println("✓ Generated XML contains all required data");
        System.out.println("  - DIČ: " + settings.getDic());
        System.out.println("  - Name: " + settings.getJmeno() + " " + settings.getPrijmeni());
        System.out.println("  - Period: " + submission.getYear() + "/" + submission.getMonth());
        System.out.println("-".repeat(60) + "\n");
    }
}
