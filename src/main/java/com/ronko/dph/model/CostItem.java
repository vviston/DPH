package com.ronko.dph.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/**
 * Represents a single cost item (nákladová položka) for VAT deduction.
 */
public class CostItem {

    /**
     * Přijatá plnění nad tuto hodnotu (včetně DPH) se v kontrolním hlášení
     * uvádějí jednotlivě v oddílu B2 s DIČ dodavatele; ostatní jdou do souhrnu B3.
     */
    public static final BigDecimal B2_THRESHOLD = new BigDecimal("10000");

    private String description;
    private BigDecimal amountWithVat;
    private int vatRate;
    // Údaje potřebné pro oddíl B2 kontrolního hlášení (u plnění nad 10 000 Kč)
    private String dodavatelDic;
    private String evidencniCislo;
    private LocalDate dppd;

    public CostItem() {
        this.description = "";
        this.amountWithVat = BigDecimal.ZERO;
        this.vatRate = 21;
    }

    public CostItem(String description, BigDecimal amountWithVat, int vatRate) {
        this(description, amountWithVat, vatRate, null, null, null);
    }

    public CostItem(String description, BigDecimal amountWithVat, int vatRate,
                    String dodavatelDic, String evidencniCislo, LocalDate dppd) {
        this.description = description;
        this.amountWithVat = amountWithVat;
        this.vatRate = vatRate;
        this.dodavatelDic = dodavatelDic;
        this.evidencniCislo = evidencniCislo;
        this.dppd = dppd;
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

    /**
     * True if this received supply must be reported individually in KH1 section B2
     * (value including VAT over 10 000 Kč), rather than in the B3 summary.
     */
    public boolean isOverB2Threshold() {
        return amountWithVat != null && amountWithVat.compareTo(B2_THRESHOLD) > 0;
    }

    // Getters and setters
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public BigDecimal getAmountWithVat() { return amountWithVat; }
    public void setAmountWithVat(BigDecimal amountWithVat) { this.amountWithVat = amountWithVat; }

    public int getVatRate() { return vatRate; }
    public void setVatRate(int vatRate) { this.vatRate = vatRate; }

    public String getDodavatelDic() { return dodavatelDic; }
    public void setDodavatelDic(String dodavatelDic) { this.dodavatelDic = dodavatelDic; }

    public String getEvidencniCislo() { return evidencniCislo; }
    public void setEvidencniCislo(String evidencniCislo) { this.evidencniCislo = evidencniCislo; }

    public LocalDate getDppd() { return dppd; }
    public void setDppd(LocalDate dppd) { this.dppd = dppd; }
}
