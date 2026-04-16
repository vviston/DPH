package com.ronko.dph.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Represents a single cost item (nákladová položka) for VAT deduction.
 */
public class CostItem {
    private String description;
    private BigDecimal amountWithVat;
    private int vatRate;

    public CostItem() {
        this.description = "";
        this.amountWithVat = BigDecimal.ZERO;
        this.vatRate = 21;
    }

    public CostItem(String description, BigDecimal amountWithVat, int vatRate) {
        this.description = description;
        this.amountWithVat = amountWithVat;
        this.vatRate = vatRate;
    }

    /**
     * Calculate the tax base (základ daně) from the amount including VAT.
     */
    public BigDecimal calculateTaxBase() {
        if (amountWithVat == null || amountWithVat.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal divisor = BigDecimal.ONE.add(BigDecimal.valueOf(vatRate).divide(BigDecimal.valueOf(100)));
        return amountWithVat.divide(divisor, 2, RoundingMode.HALF_UP);
    }

    /**
     * Calculate the VAT amount (DPH) from this cost item.
     */
    public BigDecimal calculateVat() {
        return amountWithVat.subtract(calculateTaxBase());
    }

    // Getters and setters
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public BigDecimal getAmountWithVat() { return amountWithVat; }
    public void setAmountWithVat(BigDecimal amountWithVat) { this.amountWithVat = amountWithVat; }

    public int getVatRate() { return vatRate; }
    public void setVatRate(int vatRate) { this.vatRate = vatRate; }
}
