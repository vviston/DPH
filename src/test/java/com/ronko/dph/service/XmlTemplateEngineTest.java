package com.ronko.dph.service;

import com.ronko.dph.model.DphSubmission;
import com.ronko.dph.model.UserSettings;
import com.ronko.dph.model.ValidationResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for XmlTemplateEngine - template processing and validation.
 */
class XmlTemplateEngineTest {

    private XmlTemplateEngine engine;
    private UserSettings settings;
    private DphSubmission submission;

    @BeforeEach
    void setUp() {
        engine = new XmlTemplateEngine();

        // Set up test settings
        settings = UserSettings.getInstance();
        settings.setDic("12345678");
        settings.setJmeno("Jan");
        settings.setPrijmeni("Novák");
        settings.setEmail("test@example.com");
        settings.setCTelef("+420123456789");
        settings.setUlice("Testovací");
        settings.setCPop("123");
        settings.setNazObce("Praha");
        settings.setPsc("11000");
        settings.setStat("ČESKÁ REPUBLIKA");
        settings.setCUfo("3101");
        settings.setCPracufo("31011");

        // Set up test submission
        submission = new DphSubmission();
        submission.setYear(2024);
        submission.setMonth(12);
        submission.setSubmissionDate(LocalDate.of(2025, 1, 25));
        submission.setTaxDate(LocalDate.of(2024, 12, 31));
        submission.setInvoiceAmountWithVat(new BigDecimal("121000.00"));
        submission.setVatRate(21);
    }

    @Test
    void testPlaceholderReplacement() {
        String template = "DIČ: {{DIC}}, Jméno: {{JMENO}} {{PRIJMENI}}";
        Map<String, String> context = engine.buildContext(settings, submission);

        String result = engine.process(template, context);

        assertTrue(result.contains("12345678"), "Should replace DIC placeholder");
        assertTrue(result.contains("Jan"), "Should replace JMENO placeholder");
        assertTrue(result.contains("Novák"), "Should replace PRIJMENI placeholder");
        assertFalse(result.contains("{{"), "Should not contain placeholder markers");
    }

    @Test
    void testConditionalProcessing() {
        String template = "{{#IF_C_ORIENT}}Číslo orientační: {{C_ORIENT}}{{/IF_C_ORIENT}}";

        // Test with empty value - should remove conditional block
        settings.setCOrient("");
        Map<String, String> context = engine.buildContext(settings, submission);
        String result = engine.process(template, context);
        assertFalse(result.contains("Číslo orientační"),
                "Should remove block when field is empty");

        // Test with value - should keep conditional block
        settings.setCOrient("5a");
        context = engine.buildContext(settings, submission);
        result = engine.process(template, context);
        assertTrue(result.contains("Číslo orientační: 5a"),
                "Should keep block when field has value");
    }

    @Test
    void testBuildContext() {
        Map<String, String> context = engine.buildContext(settings, submission);

        // Verify user settings are in context
        assertEquals("12345678", context.get("DIC"));
        assertEquals("Jan", context.get("JMENO"));
        assertEquals("Novák", context.get("PRIJMENI"));
        assertEquals("Praha", context.get("NAZ_OBCE"));

        // Verify submission data is in context
        assertEquals("2024", context.get("ROK"));
        assertEquals("12", context.get("MESIC"));
        assertEquals("25.01.2025", context.get("D_PODDP"));

        // Verify calculated values
        assertNotNull(context.get("DAN_23"));
        assertNotNull(context.get("OBRAT_23"));
    }

    @Test
    void testTemplateValidation() {
        String validTemplate = "<?xml version=\"1.0\"?><Pisemnost><DPHDP3>{{DIC}}</DPHDP3></Pisemnost>";
        ValidationResult result = engine.validateTemplate(validTemplate, "dphdp3");

        assertTrue(result.isValid(), "Valid template should pass validation");
        assertTrue(result.getErrors().isEmpty(), "Valid template should have no errors");
    }

    @Test
    void testInvalidXmlTemplate() {
        String invalidTemplate = "<Pisemnost><DPHDP3>{{DIC}}</DPHDP3>"; // Missing closing tag
        ValidationResult result = engine.validateTemplate(invalidTemplate, "dphdp3");

        assertFalse(result.isValid(), "Invalid XML should fail validation");
        assertFalse(result.getErrors().isEmpty(), "Invalid XML should have errors");
    }

    @Test
    void testUnknownPlaceholders() {
        String template = "<?xml version=\"1.0\"?><Pisemnost><DPHDP3>{{UNKNOWN_FIELD}}</DPHDP3></Pisemnost>";
        ValidationResult result = engine.validateTemplate(template, "dphdp3");

        assertFalse(result.isValid(), "Template with unknown placeholder should fail");
        assertTrue(result.getErrors().stream()
                        .anyMatch(e -> e.contains("UNKNOWN_FIELD")),
                "Error should mention unknown placeholder");
    }

    @Test
    void testVatCalculations() {
        // Test with 21% VAT
        submission.setVatRate(21);
        submission.setInvoiceAmountWithVat(new BigDecimal("121000.00"));

        Map<String, String> context = engine.buildContext(settings, submission);

        BigDecimal expectedBase = new BigDecimal("100000.00");
        BigDecimal expectedVat = new BigDecimal("21000.00");

        String taxBase = context.get("OBRAT_23");
        String vat = context.get("DAN_23");

        assertNotNull(taxBase, "Tax base should be calculated");
        assertNotNull(vat, "VAT should be calculated");

        assertTrue(taxBase.contains("100000"), "Tax base should be correct for 21%");
        assertTrue(vat.contains("21000"), "VAT should be correct for 21%");

        // Test with 12% VAT
        submission.setVatRate(12);
        context = engine.buildContext(settings, submission);

        String taxBase12 = context.get("OBRAT_5");
        String vat12 = context.get("DAN_5");

        assertNotNull(taxBase12, "Tax base should be calculated for 12%");
        assertNotNull(vat12, "VAT should be calculated for 12%");
    }

    @Test
    void testExtractPlaceholders() {
        String template = "{{DIC}} {{JMENO}} {{#IF_C_ORIENT}}{{C_ORIENT}}{{/IF_C_ORIENT}}";

        var placeholders = engine.extractPlaceholders(template);

        assertTrue(placeholders.contains("DIC"), "Should extract DIC");
        assertTrue(placeholders.contains("JMENO"), "Should extract JMENO");
        assertTrue(placeholders.contains("C_ORIENT"), "Should extract conditional placeholder");
    }
}
