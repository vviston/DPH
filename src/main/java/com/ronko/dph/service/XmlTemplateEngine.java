package com.ronko.dph.service;

import com.ronko.dph.model.CostItem;
import com.ronko.dph.model.DphSubmission;
import com.ronko.dph.model.UserSettings;
import com.ronko.dph.model.ValidationResult;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import java.io.ByteArrayInputStream;
import java.io.StringReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Template engine for processing XML templates with placeholder substitution.
 * Supports {{PLACEHOLDER}} syntax and {{#IF_FIELD}}...{{/IF_FIELD}} conditionals.
 */
public class XmlTemplateEngine {

    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\{\\{([A-Z_0-9]+)\\}\\}");
    private static final Pattern CONDITIONAL_PATTERN = Pattern.compile(
            "\\{\\{#IF_([A-Z_0-9]+)\\}\\}(.*?)\\{\\{/IF_\\1\\}\\}",
            Pattern.DOTALL
    );

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    // Known placeholders for validation
    private static final Set<String> KNOWN_PLACEHOLDERS = Set.of(
            // User settings - personal
            "DIC", "JMENO", "PRIJMENI", "TITUL", "EMAIL", "C_TELEF",
            // User settings - address
            "ULICE", "C_POP", "C_ORIENT", "NAZ_OBCE", "PSC", "STAT",
            // User settings - tax office
            "C_UFO", "C_PRACUFO",
            // User settings - document
            "C_OKEC", "TYP_PLATCE", "TRANS", "DAPDPH_FORMA", "KHDPH_FORMA", "ID_DATS", "DIC_ODB",
            // Submission data
            "ROK", "MESIC", "D_PODDP", "DPPD", "C_EVID_DD",

            // DPHDP3 Veta1 - výstupy (uskutečněná zdanitelná plnění)
            "OBRAT_23", "DAN_23", "OBRAT_5", "DAN_5",
            "P_SL23_E", "DAN_PSL23_E", "P_SL5_E", "DAN_PSL5_E",
            "P_SL23_Z", "DAN_PSL23_Z", "P_SL5_Z", "DAN_PSL5_Z",
            "REZ_PREN23", "DAN_RPREN23", "REZ_PREN5", "DAN_RPREN5",

            // DPHDP3 Veta2 - ostatní plnění
            "PLN_SLUZBY", "PLN_REZ_PREN", "PLN_ZASLANI", "PLN_OST",

            // DPHDP3 Veta4 - odpočty (vstupy/náklady)
            "ODP_PLN23", "ODP_TUZ23_NAR", "ODP_PLN5", "ODP_TUZ5_NAR",
            "NAR_ZDP23", "OD_ZDP23", "NAR_ZDP5", "OD_ZDP5",
            "ODP_SUM_KR", "ODP_SUM_NAR",

            // DPHDP3 Veta6 - výpočet daňové povinnosti
            "DANO", "DANO_NO", "DANO_DA", "DAN_ZOCELK", "ODP_ZOCELK",

            // DPHKH1 VetaA4 - jednotlivé faktury
            "ZAKLAD_DANE_21", "DAN_21", "ZAKLAD_DANE_12", "DAN_12",
            "KOD_REZIM_PL", "ZDPH_44",

            // DPHKH1 VetaA5 - souhrn výstupů
            "A5_DAN1", "A5_DAN2", "A5_DAN3", "A5_ZAKL_DANE1", "A5_ZAKL_DANE2", "A5_ZAKL_DANE3",

            // DPHKH1 VetaB2 - jednotlivá přijatá plnění nad 10 000 Kč (odpočet)
            "VETAB2_ROWS",

            // DPHKH1 VetaB3 - souhrn vstupů/odpočtů
            "B3_DAN1", "B3_DAN2", "B3_DAN3", "B3_ZAKL_DANE1", "B3_ZAKL_DANE2", "B3_ZAKL_DANE3",

            // DPHKH1 VetaC - kontrolní součty
            "CELK_ZD_A2", "C_OBRAT23", "C_OBRAT5", "C_PLN23", "C_PLN5",
            "C_PLN_REZ_PREN", "C_REZ_PREN23", "C_REZ_PREN5",

            // Legacy aliases (for backwards compatibility)
            "CELKOVA_DAN", "CELKOVY_ZAKLAD"
    );

    /**
     * Process a template by replacing placeholders with values from context.
     */
    public String process(String template, Map<String, String> context) {
        // First, process conditionals
        String result = processConditionals(template, context);
        // Then replace simple placeholders
        result = replacePlaceholders(result, context);
        return result;
    }

    /**
     * Build a context map from UserSettings and DphSubmission.
     */
    public Map<String, String> buildContext(UserSettings settings, DphSubmission submission) {
        Map<String, String> context = new HashMap<>();

        // User settings - personal
        context.put("DIC", nullSafe(settings.getDic()));
        context.put("JMENO", nullSafe(settings.getJmeno()));
        context.put("PRIJMENI", nullSafe(settings.getPrijmeni()));
        context.put("TITUL", nullSafe(settings.getTitul()));
        context.put("EMAIL", nullSafe(settings.getEmail()));
        context.put("C_TELEF", nullSafe(settings.getCTelef()));

        // User settings - address
        context.put("ULICE", nullSafe(settings.getUlice()));
        context.put("C_POP", nullSafe(settings.getCPop()));
        context.put("C_ORIENT", nullSafe(settings.getCOrient()));
        context.put("NAZ_OBCE", nullSafe(settings.getNazObce()));
        context.put("PSC", nullSafe(settings.getPsc()));
        context.put("STAT", nullSafe(settings.getStat()));

        // User settings - tax office
        context.put("C_UFO", nullSafe(settings.getCUfo()));
        context.put("C_PRACUFO", nullSafe(settings.getCPracufo()));

        // User settings - document
        context.put("C_OKEC", nullSafe(settings.getCOkec()));
        context.put("TYP_PLATCE", nullSafe(settings.getTypPlatce()));
        context.put("TRANS", nullSafe(settings.getTrans()));
        context.put("DAPDPH_FORMA", nullSafe(settings.getDapdphForma()));
        context.put("KHDPH_FORMA", nullSafe(settings.getKhdphForma()));
        context.put("ID_DATS", nullSafe(settings.getIdDats()));
        context.put("DIC_ODB", nullSafe(settings.getDicOdb()));

        // Submission data
        context.put("ROK", String.valueOf(submission.getYear()));
        context.put("MESIC", String.valueOf(submission.getMonth()));
        context.put("D_PODDP", submission.getSubmissionDate().format(DATE_FORMAT));
        context.put("DPPD", submission.getTaxDate().format(DATE_FORMAT));

        // Invoice number
        String invoiceNumber = submission.getInvoiceNumber();
        if (invoiceNumber == null || invoiceNumber.isEmpty()) {
            invoiceNumber = submission.getYear() + "-" + String.format("%02d", submission.getMonth()) + "-01";
        }
        context.put("C_EVID_DD", invoiceNumber);

        // Output (výstupy) from the invoice ONLY. Daňové přiznání (DP) rounds to whole
        // crowns; kontrolní hlášení (KH) keeps exact haléře (2 desetinná místa).
        BigDecimal outputBaseExact = scale2(submission.calculateTaxBase());
        BigDecimal outputVatExact = scale2(submission.calculateVat());
        BigDecimal outputBase = roundToInt(outputBaseExact);
        BigDecimal outputVat = roundToInt(outputVatExact);

        // Input deductions (náklady). Přijatá plnění nad 10 000 Kč vč. DPH jdou do KH
        // jednotlivě (VetaB2 s DIČ dodavatele), ostatní do souhrnu VetaB3. Do přiznání
        // (Veta4) i do VetaC pln23/pln5 jde ODPOČET ZE VŠECH nákladů dohromady.
        BigDecimal allBase21 = BigDecimal.ZERO, allVat21 = BigDecimal.ZERO;
        BigDecimal allBase12 = BigDecimal.ZERO, allVat12 = BigDecimal.ZERO;
        BigDecimal smallBase21 = BigDecimal.ZERO, smallVat21 = BigDecimal.ZERO;
        BigDecimal smallBase12 = BigDecimal.ZERO, smallVat12 = BigDecimal.ZERO;
        List<CostItem> b2Items = new ArrayList<>();
        if (submission.isIncludeCosts()) {
            for (CostItem item : submission.getCostItems()) {
                BigDecimal base = item.calculateTaxBase();
                BigDecimal vat = item.calculateVat();
                boolean reduced = item.getVatRate() == 12;
                if (reduced) {
                    allBase12 = allBase12.add(base);
                    allVat12 = allVat12.add(vat);
                } else {
                    allBase21 = allBase21.add(base);
                    allVat21 = allVat21.add(vat);
                }
                if (item.isOverB2Threshold()) {
                    b2Items.add(item);
                } else if (reduced) {
                    smallBase12 = smallBase12.add(base);
                    smallVat12 = smallVat12.add(vat);
                } else {
                    smallBase21 = smallBase21.add(base);
                    smallVat21 = smallVat21.add(vat);
                }
            }
        }
        // Whole-crown deduction totals for the DP (Veta4 / Veta6).
        BigDecimal dpBase21 = roundToInt(allBase21);
        BigDecimal dpVat21 = roundToInt(allVat21);
        BigDecimal dpBase12 = roundToInt(allBase12);
        BigDecimal dpVat12 = roundToInt(allVat12);
        BigDecimal deductionTotal = dpVat21.add(dpVat12);

        // DPHDP3 Veta1 - výstupy podle sazby (MUST BE INTEGERS)
        if (submission.getVatRate() == 21) {
            context.put("OBRAT_23", formatInteger(outputBase));
            context.put("DAN_23", formatInteger(outputVat));
            context.put("OBRAT_5", "0");
            context.put("DAN_5", "0");
        } else if (submission.getVatRate() == 12) {
            context.put("OBRAT_23", "0");
            context.put("DAN_23", "0");
            context.put("OBRAT_5", formatInteger(outputBase));
            context.put("DAN_5", formatInteger(outputVat));
        } else {
            context.put("OBRAT_23", "0");
            context.put("DAN_23", "0");
            context.put("OBRAT_5", "0");
            context.put("DAN_5", "0");
        }

        // DPHDP3 Veta1 - přenesená daňová povinnost (default 0)
        context.put("P_SL23_E", "0.0");
        context.put("DAN_PSL23_E", "0.0");
        context.put("P_SL5_E", "0.0");
        context.put("DAN_PSL5_E", "0.0");
        context.put("P_SL23_Z", "0.0");
        context.put("DAN_PSL23_Z", "0.0");
        context.put("P_SL5_Z", "0.0");
        context.put("DAN_PSL5_Z", "0.0");
        context.put("REZ_PREN23", "0.0");
        context.put("DAN_RPREN23", "0.0");
        context.put("REZ_PREN5", "0.0");
        context.put("DAN_RPREN5", "0.0");

        // DPHDP3 Veta2 - ostatní plnění (default 0)
        context.put("PLN_SLUZBY", "0.0");
        context.put("PLN_REZ_PREN", "0.0");
        context.put("PLN_ZASLANI", "0.0");
        context.put("PLN_OST", "0.0");

        // DPHDP3 Veta4 - odpočty/náklady (všechna přijatá plnění, MUST BE INTEGERS)
        context.put("ODP_PLN23", formatInteger(dpBase21));
        context.put("ODP_TUZ23_NAR", formatInteger(dpVat21));
        context.put("ODP_PLN5", formatInteger(dpBase12));
        context.put("ODP_TUZ5_NAR", formatInteger(dpVat12));
        context.put("NAR_ZDP23", "0");
        context.put("OD_ZDP23", "0");
        context.put("NAR_ZDP5", "0");
        context.put("OD_ZDP5", "0");
        context.put("ODP_SUM_KR", "0");
        context.put("ODP_SUM_NAR", formatInteger(deductionTotal));

        // DPHDP3 Veta6 - výpočet daňové povinnosti (MUST BE INTEGERS)
        BigDecimal rozdil = outputVat.subtract(deductionTotal);
        context.put("DANO", "0");
        context.put("DAN_ZOCELK", formatInteger(outputVat));
        context.put("ODP_ZOCELK", formatInteger(deductionTotal));
        if (rozdil.signum() >= 0) {
            context.put("DANO_DA", formatInteger(rozdil));
            context.put("DANO_NO", "0");
        } else {
            context.put("DANO_DA", "0");
            context.put("DANO_NO", formatInteger(rozdil.abs()));
        }

        // DPHKH1 VetaA4 - jednotlivá faktura na výstupu (invoice-only, přesné haléře)
        if (submission.getVatRate() == 21) {
            context.put("ZAKLAD_DANE_21", formatDecimal(outputBaseExact));
            context.put("DAN_21", formatDecimal(outputVatExact));
            context.put("ZAKLAD_DANE_12", "0.0");
            context.put("DAN_12", "0.0");
        } else if (submission.getVatRate() == 12) {
            context.put("ZAKLAD_DANE_21", "0.0");
            context.put("DAN_21", "0.0");
            context.put("ZAKLAD_DANE_12", formatDecimal(outputBaseExact));
            context.put("DAN_12", formatDecimal(outputVatExact));
        } else {
            context.put("ZAKLAD_DANE_21", "0.0");
            context.put("DAN_21", "0.0");
            context.put("ZAKLAD_DANE_12", "0.0");
            context.put("DAN_12", "0.0");
        }
        context.put("KOD_REZIM_PL", "0");
        context.put("ZDPH_44", "N");

        // DPHKH1 VetaA5 - souhrn výstupů (default 0)
        context.put("A5_DAN1", "0.0");
        context.put("A5_DAN2", "0.0");
        context.put("A5_DAN3", "0.0");
        context.put("A5_ZAKL_DANE1", "0.0");
        context.put("A5_ZAKL_DANE2", "0.0");
        context.put("A5_ZAKL_DANE3", "0.0");

        // DPHKH1 VetaB2 - jednotlivá přijatá plnění nad 10 000 Kč vč. DPH (přesné haléře)
        context.put("VETAB2_ROWS", buildVetaB2Rows(b2Items, submission.getTaxDate()));

        // DPHKH1 VetaB3 - souhrn přijatých plnění do 10 000 Kč (přesné haléře)
        context.put("B3_DAN1", formatDecimal(smallVat21));
        context.put("B3_DAN2", formatDecimal(smallVat12));
        context.put("B3_DAN3", "0.0");
        context.put("B3_ZAKL_DANE1", formatDecimal(smallBase21));
        context.put("B3_ZAKL_DANE2", formatDecimal(smallBase12));
        context.put("B3_ZAKL_DANE3", "0.0");

        // DPHKH1 VetaC - kontrolní součty (přesné haléře, kontrola na DP)
        context.put("CELK_ZD_A2", "0");
        if (submission.getVatRate() == 21) {
            context.put("C_OBRAT23", formatDecimal(outputBaseExact));
            context.put("C_OBRAT5", "0.0");
        } else if (submission.getVatRate() == 12) {
            context.put("C_OBRAT23", "0.0");
            context.put("C_OBRAT5", formatDecimal(outputBaseExact));
        } else {
            context.put("C_OBRAT23", "0.0");
            context.put("C_OBRAT5", "0.0");
        }
        // Input (odpočet) bases ze VŠECH nákladů - kontrolní řádky na DP ř. 40 / 41
        context.put("C_PLN23", formatDecimal(allBase21));
        context.put("C_PLN5", formatDecimal(allBase12));
        context.put("C_PLN_REZ_PREN", "0");
        context.put("C_REZ_PREN23", "0");
        context.put("C_REZ_PREN5", "0");

        // Legacy aliases (MUST BE INTEGERS)
        context.put("CELKOVA_DAN", context.get("DANO_DA"));
        context.put("CELKOVY_ZAKLAD", formatInteger(outputBase));

        return context;
    }

    /**
     * Validate a template for well-formedness and placeholder validity.
     */
    public ValidationResult validateTemplate(String template, String templateType) {
        ValidationResult result = new ValidationResult();

        if (template == null || template.trim().isEmpty()) {
            result.addError("Šablona je prázdná");
            return result;
        }

        // Check XML well-formedness
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            // Temporarily replace placeholders with dummy values for XML parsing
            String testXml = template.replaceAll("\\{\\{#IF_[A-Z_0-9]+\\}\\}", "");
            testXml = testXml.replaceAll("\\{\\{/IF_[A-Z_0-9]+\\}\\}", "");
            testXml = testXml.replaceAll("\\{\\{[A-Z_0-9]+\\}\\}", "TEST");
            builder.parse(new ByteArrayInputStream(testXml.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            result.addError("Neplatný XML formát: " + e.getMessage());
            return result;
        }

        // Check for unknown placeholders
        Set<String> usedPlaceholders = extractPlaceholders(template);
        for (String placeholder : usedPlaceholders) {
            if (!KNOWN_PLACEHOLDERS.contains(placeholder)) {
                result.addError("Neznámý placeholder: {{" + placeholder + "}}");
            }
        }

        // Check for required root element
        String docType = "dphdp3".equals(templateType) ? "DPHDP3" : "DPHKH1";
        if (!template.contains("<Pisemnost")) {
            result.addError("Chybí kořenový element <Pisemnost>");
        }
        if (!template.contains("<" + docType)) {
            result.addError("Chybí element <" + docType + ">");
        }

        return result;
    }

    /**
     * Validate generated XML against official XSD schema from MF ČR.
     * This validates the actual XML structure against the official schema.
     */
    public ValidationResult validateAgainstSchema(String xml, String templateType) {
        ValidationResult result = new ValidationResult();

        if (xml == null || xml.trim().isEmpty()) {
            result.addError("XML je prázdné");
            return result;
        }

        try {
            SchemaManager schemaManager = SchemaManager.getInstance();
            String schemaContent;

            // Get appropriate schema
            if ("dphdp3".equals(templateType)) {
                schemaContent = schemaManager.getDphdp3Schema();
            } else if ("dphkh1".equals(templateType)) {
                schemaContent = schemaManager.getDphkh1Schema();
            } else {
                result.addError("Neznámý typ šablony: " + templateType);
                return result;
            }

            // Create schema validator
            SchemaFactory schemaFactory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
            Schema schema = schemaFactory.newSchema(new StreamSource(new StringReader(schemaContent)));
            Validator validator = schema.newValidator();

            // Validate XML against schema
            validator.validate(new StreamSource(new StringReader(xml)));

            // If we get here, validation passed
            System.out.println("XML validation against XSD schema passed");

        } catch (org.xml.sax.SAXException e) {
            result.addError("Validace proti XSD schématu selhala: " + e.getMessage());
        } catch (Exception e) {
            result.addError("Chyba při validaci: " + e.getMessage());
            System.err.println("Schema validation error: " + e.getMessage());
            e.printStackTrace();
        }

        return result;
    }

    /**
     * Extract all placeholder names from a template.
     */
    public Set<String> extractPlaceholders(String template) {
        Set<String> placeholders = new HashSet<>();
        Matcher matcher = PLACEHOLDER_PATTERN.matcher(template);
        while (matcher.find()) {
            placeholders.add(matcher.group(1));
        }
        // Also extract from conditionals
        Matcher condMatcher = CONDITIONAL_PATTERN.matcher(template);
        while (condMatcher.find()) {
            placeholders.add(condMatcher.group(1));
        }
        return placeholders;
    }

    /**
     * Get all known placeholders for display in UI.
     */
    public static Set<String> getKnownPlaceholders() {
        return KNOWN_PLACEHOLDERS;
    }

    private String processConditionals(String template, Map<String, String> context) {
        Matcher matcher = CONDITIONAL_PATTERN.matcher(template);
        StringBuffer sb = new StringBuffer();

        while (matcher.find()) {
            String field = matcher.group(1);
            String content = matcher.group(2);

            // Check if the field has a non-empty value
            String value = context.get(field);
            String replacement;
            if (value != null && !value.isEmpty()) {
                // Include the content
                replacement = content;
            } else {
                // Exclude the content
                replacement = "";
            }
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private String replacePlaceholders(String template, Map<String, String> context) {
        Matcher matcher = PLACEHOLDER_PATTERN.matcher(template);
        StringBuffer sb = new StringBuffer();

        while (matcher.find()) {
            String placeholder = matcher.group(1);
            String value = context.getOrDefault(placeholder, "");
            matcher.appendReplacement(sb, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private String nullSafe(String value) {
        return value != null ? value : "";
    }

    private String formatDecimal(BigDecimal value) {
        if (value == null) {
            return "0.0";
        }
        return value.setScale(2, RoundingMode.HALF_UP).toString();
    }

    /**
     * Format BigDecimal as integer (whole number) for tax fields.
     * Fields like DAN23, OBRAT23, DANO_DA must be whole numbers for validation.
     */
    private String formatInteger(BigDecimal value) {
        if (value == null) {
            return "0";
        }
        return value.setScale(0, RoundingMode.HALF_UP).toString();
    }

    /**
     * Round a BigDecimal to whole crowns (Kč). All figures are rounded before
     * summing so the form's internal sums stay consistent (e.g. odp_sum_nar must
     * equal odp_tuz23_nar + odp_tuz5_nar, and dan = round(base * sazba)).
     */
    private BigDecimal roundToInt(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        return value.setScale(0, RoundingMode.HALF_UP);
    }

    private BigDecimal scale2(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Build the individual DPHKH1 VetaB2 rows for received supplies over 10 000 Kč
     * (value incl. VAT). Each such invoice must be reported individually with the
     * supplier's DIČ so the tax office can pair it against the supplier's output.
     * Amounts keep exact haléře (2 decimals) to match the counterparty's records.
     */
    private String buildVetaB2Rows(List<CostItem> items, LocalDate fallbackDppd) {
        if (items == null || items.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            CostItem item = items.get(i);
            BigDecimal base = scale2(item.calculateTaxBase());
            BigDecimal vat = scale2(item.calculateVat());
            String zakl1 = "0.0", dan1 = "0.0", zakl2 = "0.0", dan2 = "0.0";
            if (item.getVatRate() == 12) {
                zakl2 = formatDecimal(base);
                dan2 = formatDecimal(vat);
            } else {
                zakl1 = formatDecimal(base);
                dan1 = formatDecimal(vat);
            }
            LocalDate dppd = item.getDppd() != null ? item.getDppd() : fallbackDppd;
            String dppdStr = dppd != null ? dppd.format(DATE_FORMAT) : "";
            if (i > 0) {
                sb.append("\n    ");
            }
            sb.append("<VetaB2 c_evid_dd=\"").append(xmlAttr(item.getEvidencniCislo()))
              .append("\" dan1=\"").append(dan1)
              .append("\" dan2=\"").append(dan2)
              .append("\" dic_dod=\"").append(xmlAttr(numericDic(item.getDodavatelDic())))
              .append("\" dppd=\"").append(dppdStr)
              .append("\" pomer=\"N\" zakl_dane1=\"").append(zakl1)
              .append("\" zakl_dane2=\"").append(zakl2)
              .append("\" zdph_44=\"N\"/>");
        }
        return sb.toString();
    }

    /**
     * V oddílu B2 kontrolního hlášení se DIČ dodavatele uvádí jako "pouze číselná
     * část" – bez předpony státu (např. "CZ"), mezer a pomlček. Portál jinak hlásí,
     * že hodnota neodpovídá textové reprezentaci čísla.
     */
    private String numericDic(String value) {
        if (value == null) {
            return "";
        }
        return value.replaceAll("\\D", "");
    }

    private String xmlAttr(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
