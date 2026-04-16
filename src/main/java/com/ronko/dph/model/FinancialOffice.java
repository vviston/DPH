package com.ronko.dph.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Model representing a Financial Office (Finanční úřad) with its workplaces.
 * Data loaded from official MF ČR registry.
 */
public class FinancialOffice {
    private String code;           // c_ufo - kód finančního úřadu
    private String name;           // název finančního úřadu
    private List<Workplace> workplaces;

    public FinancialOffice() {
        this.workplaces = new ArrayList<>();
    }

    public FinancialOffice(String code, String name) {
        this.code = code;
        this.name = name;
        this.workplaces = new ArrayList<>();
    }

    // Getters and setters
    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public List<Workplace> getWorkplaces() {
        return workplaces;
    }

    public void setWorkplaces(List<Workplace> workplaces) {
        this.workplaces = workplaces;
    }

    public void addWorkplace(Workplace workplace) {
        this.workplaces.add(workplace);
    }

    /**
     * Returns display string for ComboBox: "code - name"
     */
    public String getDisplayName() {
        return code + " - " + name;
    }

    @Override
    public String toString() {
        return getDisplayName();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        FinancialOffice that = (FinancialOffice) o;
        return Objects.equals(code, that.code);
    }

    @Override
    public int hashCode() {
        return Objects.hash(code);
    }

    /**
     * Model representing a workplace (územní pracoviště) of a financial office.
     */
    public static class Workplace {
        private String code;        // c_pracufo - kód pracoviště
        private String name;        // název pracoviště
        private String okecCode;    // c_okec - kód ORP/obce

        public Workplace() {
        }

        public Workplace(String code, String name, String okecCode) {
            this.code = code;
            this.name = name;
            this.okecCode = okecCode;
        }

        public String getCode() {
            return code;
        }

        public void setCode(String code) {
            this.code = code;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getOkecCode() {
            return okecCode;
        }

        public void setOkecCode(String okecCode) {
            this.okecCode = okecCode;
        }

        /**
         * Returns display string for ComboBox: "code - name"
         */
        public String getDisplayName() {
            return code + " - " + name;
        }

        @Override
        public String toString() {
            return getDisplayName();
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            Workplace workplace = (Workplace) o;
            return Objects.equals(code, workplace.code);
        }

        @Override
        public int hashCode() {
            return Objects.hash(code);
        }
    }
}
