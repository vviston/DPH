package com.ronko.dph.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Represents a saved DPH submission with its generated XML files.
 */
public class SavedSubmission implements Serializable {
    private static final long serialVersionUID = 1L;

    private String id;
    private String name;
    private LocalDateTime createdAt;
    private int year;
    private int month;
    private LocalDate submissionDate;
    private LocalDate taxDate;
    private BigDecimal invoiceAmount;
    private BigDecimal costsAmount;
    private int vatRate;
    private BigDecimal taxBase;
    private BigDecimal vatAmount;
    private String invoiceNumber;

    // Generated XML content
    private String dphdp3Xml;
    private String dphkh1Xml;

    public SavedSubmission() {
        this.id = UUID.randomUUID().toString();
        this.createdAt = LocalDateTime.now();
    }

    public SavedSubmission(String name, DphSubmission submission) {
        this();
        this.name = name;
        this.year = submission.getYear();
        this.month = submission.getMonth();
        this.submissionDate = submission.getSubmissionDate();
        this.taxDate = submission.getTaxDate();
        this.invoiceAmount = submission.getInvoiceAmountWithVat();
        this.costsAmount = submission.getCostsAmount();
        this.vatRate = submission.getVatRate();
        this.taxBase = submission.getTotalTaxBase();
        this.vatAmount = submission.getTotalVat();
        this.invoiceNumber = submission.getInvoiceNumber();
    }

    // Getters and setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }

    public int getMonth() { return month; }
    public void setMonth(int month) { this.month = month; }

    public LocalDate getSubmissionDate() { return submissionDate; }
    public void setSubmissionDate(LocalDate submissionDate) { this.submissionDate = submissionDate; }

    public LocalDate getTaxDate() { return taxDate; }
    public void setTaxDate(LocalDate taxDate) { this.taxDate = taxDate; }

    public BigDecimal getInvoiceAmount() { return invoiceAmount; }
    public void setInvoiceAmount(BigDecimal invoiceAmount) { this.invoiceAmount = invoiceAmount; }

    public BigDecimal getCostsAmount() { return costsAmount; }
    public void setCostsAmount(BigDecimal costsAmount) { this.costsAmount = costsAmount; }

    public int getVatRate() { return vatRate; }
    public void setVatRate(int vatRate) { this.vatRate = vatRate; }

    public BigDecimal getTaxBase() { return taxBase; }
    public void setTaxBase(BigDecimal taxBase) { this.taxBase = taxBase; }

    public BigDecimal getVatAmount() { return vatAmount; }
    public void setVatAmount(BigDecimal vatAmount) { this.vatAmount = vatAmount; }

    public String getInvoiceNumber() { return invoiceNumber; }
    public void setInvoiceNumber(String invoiceNumber) { this.invoiceNumber = invoiceNumber; }

    public String getDphdp3Xml() { return dphdp3Xml; }
    public void setDphdp3Xml(String dphdp3Xml) { this.dphdp3Xml = dphdp3Xml; }

    public String getDphkh1Xml() { return dphkh1Xml; }
    public void setDphkh1Xml(String dphkh1Xml) { this.dphkh1Xml = dphkh1Xml; }

    public String getPeriodDisplay() {
        return month + "/" + year;
    }

    public String getVatDisplay() {
        return String.format("%,.2f Kč", vatAmount);
    }
}
