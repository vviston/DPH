package com.ronko.dph.service;

import com.ronko.dph.model.SavedSubmission;

import java.io.*;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Repository for saving and loading submissions persistently.
 */
public class SubmissionRepository {
    private static final Path CONFIG_DIR = Path.of(System.getProperty("user.home"), ".dph");
    private static final Path SUBMISSIONS_FILE = CONFIG_DIR.resolve("submissions.dat");

    private static SubmissionRepository instance;
    private List<SavedSubmission> submissions = new ArrayList<>();

    private SubmissionRepository() {
        load();
    }

    public static SubmissionRepository getInstance() {
        if (instance == null) {
            instance = new SubmissionRepository();
        }
        return instance;
    }

    public void save(SavedSubmission submission) {
        submissions.add(0, submission); // Add to beginning for newest first
        persist();
    }

    public void delete(String id) {
        submissions.removeIf(s -> s.getId().equals(id));
        persist();
    }

    public List<SavedSubmission> getAll() {
        return new ArrayList<>(submissions);
    }

    public Optional<SavedSubmission> findById(String id) {
        return submissions.stream()
                .filter(s -> s.getId().equals(id))
                .findFirst();
    }

    @SuppressWarnings("unchecked")
    private void load() {
        if (!Files.exists(SUBMISSIONS_FILE)) {
            return;
        }

        try (BufferedReader reader = Files.newBufferedReader(SUBMISSIONS_FILE)) {
            submissions = new ArrayList<>();
            String line;
            SavedSubmission current = null;
            StringBuilder xmlBuilder = null;

            while ((line = reader.readLine()) != null) {
                if (line.equals("---SUBMISSION---")) {
                    if (current != null) {
                        submissions.add(current);
                    }
                    current = new SavedSubmission();
                    xmlBuilder = null;
                } else if (current != null) {
                    if (line.startsWith("---DPHDP3_START---")) {
                        xmlBuilder = new StringBuilder();
                    } else if (line.startsWith("---DPHDP3_END---")) {
                        current.setDphdp3Xml(xmlBuilder.toString());
                        xmlBuilder = null;
                    } else if (line.startsWith("---DPHKH1_START---")) {
                        xmlBuilder = new StringBuilder();
                    } else if (line.startsWith("---DPHKH1_END---")) {
                        current.setDphkh1Xml(xmlBuilder.toString());
                        xmlBuilder = null;
                    } else if (xmlBuilder != null) {
                        if (xmlBuilder.length() > 0) {
                            xmlBuilder.append("\n");
                        }
                        xmlBuilder.append(line);
                    } else if (line.startsWith("id=")) {
                        current.setId(line.substring(3));
                    } else if (line.startsWith("name=")) {
                        current.setName(line.substring(5));
                    } else if (line.startsWith("createdAt=")) {
                        current.setCreatedAt(LocalDateTime.parse(line.substring(10)));
                    } else if (line.startsWith("year=")) {
                        current.setYear(Integer.parseInt(line.substring(5)));
                    } else if (line.startsWith("month=")) {
                        current.setMonth(Integer.parseInt(line.substring(6)));
                    } else if (line.startsWith("submissionDate=")) {
                        current.setSubmissionDate(LocalDate.parse(line.substring(15)));
                    } else if (line.startsWith("taxDate=")) {
                        current.setTaxDate(LocalDate.parse(line.substring(8)));
                    } else if (line.startsWith("invoiceAmount=")) {
                        current.setInvoiceAmount(new BigDecimal(line.substring(14)));
                    } else if (line.startsWith("costsAmount=")) {
                        current.setCostsAmount(new BigDecimal(line.substring(12)));
                    } else if (line.startsWith("vatRate=")) {
                        current.setVatRate(Integer.parseInt(line.substring(8)));
                    } else if (line.startsWith("taxBase=")) {
                        current.setTaxBase(new BigDecimal(line.substring(8)));
                    } else if (line.startsWith("vatAmount=")) {
                        current.setVatAmount(new BigDecimal(line.substring(10)));
                    } else if (line.startsWith("invoiceNumber=")) {
                        current.setInvoiceNumber(line.substring(14));
                    }
                }
            }
            if (current != null) {
                submissions.add(current);
            }
        } catch (IOException e) {
            System.err.println("Failed to load submissions: " + e.getMessage());
        }
    }

    private void persist() {
        try {
            if (!Files.exists(CONFIG_DIR)) {
                Files.createDirectories(CONFIG_DIR);
            }

            try (BufferedWriter writer = Files.newBufferedWriter(SUBMISSIONS_FILE)) {
                for (SavedSubmission s : submissions) {
                    writer.write("---SUBMISSION---\n");
                    writer.write("id=" + s.getId() + "\n");
                    writer.write("name=" + (s.getName() != null ? s.getName() : "") + "\n");
                    writer.write("createdAt=" + s.getCreatedAt().toString() + "\n");
                    writer.write("year=" + s.getYear() + "\n");
                    writer.write("month=" + s.getMonth() + "\n");
                    writer.write("submissionDate=" + s.getSubmissionDate().toString() + "\n");
                    writer.write("taxDate=" + s.getTaxDate().toString() + "\n");
                    writer.write("invoiceAmount=" + s.getInvoiceAmount().toString() + "\n");
                    writer.write("costsAmount=" + (s.getCostsAmount() != null ? s.getCostsAmount().toString() : "0") + "\n");
                    writer.write("vatRate=" + s.getVatRate() + "\n");
                    writer.write("taxBase=" + s.getTaxBase().toString() + "\n");
                    writer.write("vatAmount=" + s.getVatAmount().toString() + "\n");
                    writer.write("invoiceNumber=" + (s.getInvoiceNumber() != null ? s.getInvoiceNumber() : "") + "\n");

                    if (s.getDphdp3Xml() != null) {
                        writer.write("---DPHDP3_START---\n");
                        writer.write(s.getDphdp3Xml() + "\n");
                        writer.write("---DPHDP3_END---\n");
                    }
                    if (s.getDphkh1Xml() != null) {
                        writer.write("---DPHKH1_START---\n");
                        writer.write(s.getDphkh1Xml() + "\n");
                        writer.write("---DPHKH1_END---\n");
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("Failed to save submissions: " + e.getMessage());
        }
    }
}
