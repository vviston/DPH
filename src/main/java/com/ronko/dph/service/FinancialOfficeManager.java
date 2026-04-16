package com.ronko.dph.service;

import com.ronko.dph.model.FinancialOffice;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Manages the registry of Financial Offices (Finanční úřady).
 * Loads from embedded XML file (financial-offices.xml) in resources.
 */
public class FinancialOfficeManager {
    private static final Logger LOGGER = Logger.getLogger(FinancialOfficeManager.class.getName());
    private static final String REGISTRY_RESOURCE = "/com/ronko/dph/data/financial-offices.xml";

    private static FinancialOfficeManager instance;

    private List<FinancialOffice> financialOffices;
    private Instant lastUpdate;
    private boolean registryLoaded = false;

    private FinancialOfficeManager() {
        this.financialOffices = new ArrayList<>();
        this.lastUpdate = Instant.now();
        loadRegistry();
    }

    public static synchronized FinancialOfficeManager getInstance() {
        if (instance == null) {
            instance = new FinancialOfficeManager();
        }
        return instance;
    }

    /**
     * Initialize registry at application startup.
     * Loads embedded financial offices data from resources.
     */
    public void initializeRegistryAsync() {
        if (registryLoaded) {
            LOGGER.info("Financial office registry already loaded");
            return;
        }

        Thread loadThread = new Thread(() -> {
            try {
                LOGGER.info("Loading financial office registry from resources...");
                loadRegistry();
                registryLoaded = true;
                LOGGER.info("Financial office registry loaded: " + financialOffices.size() + " offices");
            } catch (Exception e) {
                LOGGER.log(Level.SEVERE, "Failed to load financial office registry", e);
            }
        }, "FinancialOfficeRegistryLoad");

        loadThread.setDaemon(true);
        loadThread.start();
    }

    /**
     * Loads the financial office registry from embedded XML resource.
     */
    private void loadRegistry() {
        try (InputStream is = getClass().getResourceAsStream(REGISTRY_RESOURCE)) {
            if (is == null) {
                throw new IOException("Financial offices registry not found: " + REGISTRY_RESOURCE);
            }

            parseRegistry(is);
            lastUpdate = Instant.now();
            registryLoaded = true;

        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Failed to load financial office registry", e);
        }
    }

    /**
     * Parses the XML registry and populates the financial offices list.
     */
    private void parseRegistry(InputStream xmlStream) throws IOException {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(xmlStream);

            List<FinancialOffice> offices = new ArrayList<>();

            // Parse structure: <financialOffices><office>...
            NodeList officeNodes = doc.getElementsByTagName("office");

            for (int i = 0; i < officeNodes.getLength(); i++) {
                Element officeElement = (Element) officeNodes.item(i);

                String code = getElementText(officeElement, "code");
                String name = getElementText(officeElement, "name");

                if (code == null || code.isEmpty()) {
                    continue;
                }

                FinancialOffice office = new FinancialOffice(code, name != null ? name : "");

                // Parse workplaces
                NodeList workplaceNodes = officeElement.getElementsByTagName("workplace");
                for (int j = 0; j < workplaceNodes.getLength(); j++) {
                    Element workplaceElement = (Element) workplaceNodes.item(j);

                    String wpCode = getElementText(workplaceElement, "code");
                    String wpName = getElementText(workplaceElement, "name");
                    String wpOkec = getElementText(workplaceElement, "okec");

                    if (wpCode != null && !wpCode.isEmpty()) {
                        FinancialOffice.Workplace workplace = new FinancialOffice.Workplace(
                            wpCode,
                            wpName != null ? wpName : "",
                            wpOkec != null ? wpOkec : ""
                        );
                        office.addWorkplace(workplace);
                    }
                }

                offices.add(office);
            }

            // Sort by code
            offices.sort(Comparator.comparing(FinancialOffice::getCode));

            // Sort workplaces within each office
            for (FinancialOffice office : offices) {
                office.getWorkplaces().sort(Comparator.comparing(FinancialOffice.Workplace::getCode));
            }

            this.financialOffices = offices;

        } catch (Exception e) {
            throw new IOException("Failed to parse financial office registry XML", e);
        }
    }

    /**
     * Helper to get text content of an XML element.
     */
    private String getElementText(Element parent, String tagName) {
        NodeList nodeList = parent.getElementsByTagName(tagName);
        if (nodeList.getLength() > 0) {
            return nodeList.item(0).getTextContent();
        }
        return null;
    }


    /**
     * Returns all financial offices.
     */
    public List<FinancialOffice> getAllOffices() {
        return new ArrayList<>(financialOffices);
    }

    /**
     * Finds a financial office by its code.
     */
    public Optional<FinancialOffice> findOfficeByCode(String code) {
        if (code == null) {
            return Optional.empty();
        }
        return financialOffices.stream()
                .filter(office -> code.equals(office.getCode()))
                .findFirst();
    }

    /**
     * Finds a workplace by its code within a specific office.
     */
    public Optional<FinancialOffice.Workplace> findWorkplaceByCode(FinancialOffice office, String code) {
        if (office == null || code == null) {
            return Optional.empty();
        }
        return office.getWorkplaces().stream()
                .filter(workplace -> code.equals(workplace.getCode()))
                .findFirst();
    }

    /**
     * Returns true if the registry has been loaded.
     */
    public boolean hasRegistry() {
        return !financialOffices.isEmpty();
    }

    /**
     * Returns the timestamp of the last registry update.
     */
    public Instant getLastUpdate() {
        return lastUpdate;
    }

    /**
     * Reloads the registry from the embedded XML resource.
     */
    public void reloadRegistry() {
        registryLoaded = false;
        loadRegistry();
        LOGGER.info("Financial office registry reloaded");
    }
}
