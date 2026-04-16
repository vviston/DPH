package com.ronko.dph.model;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * User settings for DPH submission, stored persistently.
 */
public class UserSettings {
    private static final Path CONFIG_DIR = Path.of(System.getProperty("user.home"), ".dph");
    private static final Path CONFIG_FILE = CONFIG_DIR.resolve("settings.properties");

    // VetaP - Personal/Company data
    private String dic = "";
    private String jmeno = "";
    private String prijmeni = "";
    private String titul = "";
    private String email = "";
    private String cTelef = "";
    private String ulice = "";
    private String cPop = "";
    private String cOrient = "";
    private String nazObce = "";
    private String psc = "";
    private String stat = "ČESKÁ REPUBLIKA";

    // VetaP - Tax office data
    private String cUfo = "";
    private String cPracufo = "";

    // VetaD - Document data
    private String cOkec = "620100";
    private String typPlatce = "P";
    private String trans = "A";
    private String dapdphForma = "B";
    private String khdphForma = "B";

    // DPHKH1 specific
    private String idDats = "";
    private String dicOdb = "";

    // Default VAT rate
    private int defaultVatRate = 21;

    // XSD Schema URLs for validation
    private String dphdp3SchemaUrl = "https://adisspr.mfcr.cz/adis/jepo/schema/dphdp3_epo2.xsd";
    private String dphkh1SchemaUrl = "https://adisspr.mfcr.cz/adis/jepo/schema/dphkh1_epo2.xsd";
    private String dphdp3InfoUrl = "https://adisspr.mfcr.cz/dpr/adis/idpr_pub/epo2_info/popis_struktury_detail.faces?zkratka=DPHDP3";
    private String dphkh1InfoUrl = "https://adisspr.mfcr.cz/dpr/adis/idpr_pub/epo2_info/popis_struktury_detail.faces?zkratka=DPHKH1";

    private static UserSettings instance;

    private UserSettings() {
        load();
    }

    public static UserSettings getInstance() {
        if (instance == null) {
            instance = new UserSettings();
        }
        return instance;
    }

    public void load() {
        if (!Files.exists(CONFIG_FILE)) {
            return;
        }

        Properties props = new Properties();
        try (InputStream is = Files.newInputStream(CONFIG_FILE)) {
            props.load(new InputStreamReader(is, "UTF-8"));

            dic = props.getProperty("dic", "");
            jmeno = props.getProperty("jmeno", "");
            prijmeni = props.getProperty("prijmeni", "");
            titul = props.getProperty("titul", "");
            email = props.getProperty("email", "");
            cTelef = props.getProperty("cTelef", "");
            ulice = props.getProperty("ulice", "");
            cPop = props.getProperty("cPop", "");
            cOrient = props.getProperty("cOrient", "");
            nazObce = props.getProperty("nazObce", "");
            psc = props.getProperty("psc", "");
            stat = props.getProperty("stat", "ČESKÁ REPUBLIKA");
            cUfo = props.getProperty("cUfo", "");
            cPracufo = props.getProperty("cPracufo", "");
            cOkec = props.getProperty("cOkec", "620100");
            typPlatce = props.getProperty("typPlatce", "P");
            trans = props.getProperty("trans", "A");
            dapdphForma = props.getProperty("dapdphForma", "B");
            khdphForma = props.getProperty("khdphForma", "B");
            idDats = props.getProperty("idDats", "");
            dicOdb = props.getProperty("dicOdb", "");
            defaultVatRate = Integer.parseInt(props.getProperty("defaultVatRate", "21"));
            dphdp3SchemaUrl = props.getProperty("dphdp3SchemaUrl", "https://adisspr.mfcr.cz/adis/jepo/schema/dphdp3_epo2.xsd");
            dphkh1SchemaUrl = props.getProperty("dphkh1SchemaUrl", "https://adisspr.mfcr.cz/adis/jepo/schema/dphkh1_epo2.xsd");
            dphdp3InfoUrl = props.getProperty("dphdp3InfoUrl", "https://adisspr.mfcr.cz/dpr/adis/idpr_pub/epo2_info/popis_struktury_detail.faces?zkratka=DPHDP3");
            dphkh1InfoUrl = props.getProperty("dphkh1InfoUrl", "https://adisspr.mfcr.cz/dpr/adis/idpr_pub/epo2_info/popis_struktury_detail.faces?zkratka=DPHKH1");
        } catch (IOException e) {
            System.err.println("Failed to load settings: " + e.getMessage());
        }
    }

    public void save() throws IOException {
        if (!Files.exists(CONFIG_DIR)) {
            Files.createDirectories(CONFIG_DIR);
        }

        Properties props = new Properties();
        props.setProperty("dic", dic);
        props.setProperty("jmeno", jmeno);
        props.setProperty("prijmeni", prijmeni);
        props.setProperty("titul", titul);
        props.setProperty("email", email);
        props.setProperty("cTelef", cTelef);
        props.setProperty("ulice", ulice);
        props.setProperty("cPop", cPop);
        props.setProperty("cOrient", cOrient);
        props.setProperty("nazObce", nazObce);
        props.setProperty("psc", psc);
        props.setProperty("stat", stat);
        props.setProperty("cUfo", cUfo);
        props.setProperty("cPracufo", cPracufo);
        props.setProperty("cOkec", cOkec);
        props.setProperty("typPlatce", typPlatce);
        props.setProperty("trans", trans);
        props.setProperty("dapdphForma", dapdphForma);
        props.setProperty("khdphForma", khdphForma);
        props.setProperty("idDats", idDats);
        props.setProperty("dicOdb", dicOdb);
        props.setProperty("defaultVatRate", String.valueOf(defaultVatRate));
        props.setProperty("dphdp3SchemaUrl", dphdp3SchemaUrl);
        props.setProperty("dphkh1SchemaUrl", dphkh1SchemaUrl);
        props.setProperty("dphdp3InfoUrl", dphdp3InfoUrl);
        props.setProperty("dphkh1InfoUrl", dphkh1InfoUrl);

        try (OutputStream os = Files.newOutputStream(CONFIG_FILE)) {
            props.store(new OutputStreamWriter(os, "UTF-8"), "DPH Settings");
        }
    }

    public ValidationResult validate() {
        ValidationResult result = new ValidationResult();

        if (dic == null || dic.isBlank()) {
            result.addError("DIČ je povinné pole");
        } else if (!dic.matches("\\d{8,10}")) {
            result.addError("DIČ musí obsahovat 8-10 číslic");
        }

        if (jmeno == null || jmeno.isBlank()) {
            result.addError("Jméno je povinné pole");
        }

        if (prijmeni == null || prijmeni.isBlank()) {
            result.addError("Příjmení je povinné pole");
        }

        if (email == null || email.isBlank()) {
            result.addError("Email je povinný pole");
        } else if (!email.matches("^[\\w.-]+@[\\w.-]+\\.[a-zA-Z]{2,}$")) {
            result.addError("Email není ve správném formátu");
        }

        if (cTelef == null || cTelef.isBlank()) {
            result.addError("Telefon je povinné pole");
        }

        if (ulice == null || ulice.isBlank()) {
            result.addError("Ulice je povinné pole");
        }

        if (cPop == null || cPop.isBlank()) {
            result.addError("Číslo popisné je povinné pole");
        }

        if (nazObce == null || nazObce.isBlank()) {
            result.addError("Obec je povinné pole");
        }

        if (psc == null || psc.isBlank()) {
            result.addError("PSČ je povinné pole");
        } else if (!psc.matches("\\d{5}")) {
            result.addError("PSČ musí obsahovat 5 číslic");
        }

        if (cUfo == null || cUfo.isBlank()) {
            result.addError("Číslo finančního úřadu je povinné pole");
        }

        if (cPracufo == null || cPracufo.isBlank()) {
            result.addError("Číslo územního pracoviště je povinné pole");
        }

        return result;
    }

    // Getters and setters
    public String getDic() { return dic; }
    public void setDic(String dic) { this.dic = dic; }

    public String getJmeno() { return jmeno; }
    public void setJmeno(String jmeno) { this.jmeno = jmeno; }

    public String getPrijmeni() { return prijmeni; }
    public void setPrijmeni(String prijmeni) { this.prijmeni = prijmeni; }

    public String getTitul() { return titul; }
    public void setTitul(String titul) { this.titul = titul; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getCTelef() { return cTelef; }
    public void setCTelef(String cTelef) { this.cTelef = cTelef; }

    public String getUlice() { return ulice; }
    public void setUlice(String ulice) { this.ulice = ulice; }

    public String getCPop() { return cPop; }
    public void setCPop(String cPop) { this.cPop = cPop; }

    public String getCOrient() { return cOrient; }
    public void setCOrient(String cOrient) { this.cOrient = cOrient; }

    public String getNazObce() { return nazObce; }
    public void setNazObce(String nazObce) { this.nazObce = nazObce; }

    public String getPsc() { return psc; }
    public void setPsc(String psc) { this.psc = psc; }

    public String getStat() { return stat; }
    public void setStat(String stat) { this.stat = stat; }

    public String getCUfo() { return cUfo; }
    public void setCUfo(String cUfo) { this.cUfo = cUfo; }

    public String getCPracufo() { return cPracufo; }
    public void setCPracufo(String cPracufo) { this.cPracufo = cPracufo; }

    public String getCOkec() { return cOkec; }
    public void setCOkec(String cOkec) { this.cOkec = cOkec; }

    public String getTypPlatce() { return typPlatce; }
    public void setTypPlatce(String typPlatce) { this.typPlatce = typPlatce; }

    public String getTrans() { return trans; }
    public void setTrans(String trans) { this.trans = trans; }

    public String getDapdphForma() { return dapdphForma; }
    public void setDapdphForma(String dapdphForma) { this.dapdphForma = dapdphForma; }

    public String getKhdphForma() { return khdphForma; }
    public void setKhdphForma(String khdphForma) { this.khdphForma = khdphForma; }

    public String getIdDats() { return idDats; }
    public void setIdDats(String idDats) { this.idDats = idDats; }

    public String getDicOdb() { return dicOdb; }
    public void setDicOdb(String dicOdb) { this.dicOdb = dicOdb; }

    public int getDefaultVatRate() { return defaultVatRate; }
    public void setDefaultVatRate(int defaultVatRate) { this.defaultVatRate = defaultVatRate; }

    public String getDphdp3SchemaUrl() { return dphdp3SchemaUrl; }
    public void setDphdp3SchemaUrl(String dphdp3SchemaUrl) { this.dphdp3SchemaUrl = dphdp3SchemaUrl; }

    public String getDphkh1SchemaUrl() { return dphkh1SchemaUrl; }
    public void setDphkh1SchemaUrl(String dphkh1SchemaUrl) { this.dphkh1SchemaUrl = dphkh1SchemaUrl; }

    public String getDphdp3InfoUrl() { return dphdp3InfoUrl; }
    public void setDphdp3InfoUrl(String dphdp3InfoUrl) { this.dphdp3InfoUrl = dphdp3InfoUrl; }

    public String getDphkh1InfoUrl() { return dphkh1InfoUrl; }
    public void setDphkh1InfoUrl(String dphkh1InfoUrl) { this.dphkh1InfoUrl = dphkh1InfoUrl; }
}
