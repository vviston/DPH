package com.ronko.dph.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Represents a single DPH submission with invoice amount and optional costs.
 */
public class DphSubmission {
    private LocalDate submissionDate;
    private int year;
    private int month;
    private BigDecimal invoiceAmountWithVat;
    private int vatRate;
    private boolean includeCosts;
    private BigDecimal costsAmount; // Legacy field for backward compatibility
    private List<CostItem> costItems;
    private String invoiceNumber;
    private LocalDate taxDate; // DPPD - datum povinnosti přiznat daň

    public DphSubmission() {
        this.submissionDate = LocalDate.now();
        this.year = submissionDate.getYear();
        this.month = submissionDate.getMonthValue();
        this.vatRate = 21;
        this.includeCosts = false;
        this.costsAmount = BigDecimal.ZERO;
        this.costItems = new ArrayList<>();
        this.invoiceAmountWithVat = BigDecimal.ZERO;
        this.taxDate = LocalDate.now();
    }

    /**
     * Calculate the tax base (základ daně) from the total amount including VAT.
     */
    public BigDecimal calculateTaxBase() {
        if (invoiceAmountWithVat == null || invoiceAmountWithVat.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal divisor = BigDecimal.ONE.add(BigDecimal.valueOf(vatRate).divide(BigDecimal.valueOf(100)));
        return invoiceAmountWithVat.divide(divisor, 2, RoundingMode.HALF_UP);
    }

    /**
     * Calculate the VAT amount (DPH).
     */
    public BigDecimal calculateVat() {
        return invoiceAmountWithVat.subtract(calculateTaxBase());
    }

    /**
     * Get total costs tax base from all cost items.
     */
    public BigDecimal getCostsTaxBase() {
        if (!includeCosts || costItems.isEmpty()) {
            return BigDecimal.ZERO;
        }
        return costItems.stream()
                .map(CostItem::calculateTaxBase)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Get total VAT from all cost items (odpočet DPH).
     */
    public BigDecimal getCostsVat() {
        if (!includeCosts || costItems.isEmpty()) {
            return BigDecimal.ZERO;
        }
        return costItems.stream()
                .map(CostItem::calculateVat)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Get the total tax base including costs if applicable.
     */
    public BigDecimal getTotalTaxBase() {
        BigDecimal base = calculateTaxBase();
        if (includeCosts) {
            base = base.add(getCostsTaxBase());
        }
        return base;
    }

    /**
     * Get the total VAT amount (output VAT minus input VAT from costs).
     * Costs VAT is deducted as it represents input tax credit (odpočet DPH).
     */
    public BigDecimal getTotalVat() {
        BigDecimal outputVat = calculateVat();
        if (includeCosts) {
            BigDecimal inputVat = getCostsVat();
            return outputVat.subtract(inputVat);
        }
        return outputVat;
    }

    // Getters and setters
    public LocalDate getSubmissionDate() { return submissionDate; }
    public void setSubmissionDate(LocalDate submissionDate) { this.submissionDate = submissionDate; }

    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }

    public int getMonth() { return month; }
    public void setMonth(int month) { this.month = month; }

    public BigDecimal getInvoiceAmountWithVat() { return invoiceAmountWithVat; }
    public void setInvoiceAmountWithVat(BigDecimal invoiceAmountWithVat) { this.invoiceAmountWithVat = invoiceAmountWithVat; }

    public int getVatRate() { return vatRate; }
    public void setVatRate(int vatRate) { this.vatRate = vatRate; }

    public boolean isIncludeCosts() { return includeCosts; }
    public void setIncludeCosts(boolean includeCosts) { this.includeCosts = includeCosts; }

    public BigDecimal getCostsAmount() { return costsAmount; }
    public void setCostsAmount(BigDecimal costsAmount) { this.costsAmount = costsAmount; }

    public List<CostItem> getCostItems() { return costItems; }
    public void setCostItems(List<CostItem> costItems) { this.costItems = costItems; }

    public void addCostItem(CostItem item) { this.costItems.add(item); }
    public void removeCostItem(CostItem item) { this.costItems.remove(item); }
    public void clearCostItems() { this.costItems.clear(); }

    public String getInvoiceNumber() { return invoiceNumber; }
    public void setInvoiceNumber(String invoiceNumber) { this.invoiceNumber = invoiceNumber; }

    public LocalDate getTaxDate() { return taxDate; }
    public void setTaxDate(LocalDate taxDate) { this.taxDate = taxDate; }
}
