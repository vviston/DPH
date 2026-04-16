package com.ronko.dph.controller;

import com.ronko.dph.model.FinancialOffice;
import com.ronko.dph.model.Odberatel;
import com.ronko.dph.model.UserSettings;
import com.ronko.dph.model.ValidationResult;
import com.ronko.dph.service.FinancialOfficeManager;
import com.ronko.dph.service.OdberatelRepository;
import com.ronko.dph.service.SchemaManager;
import com.ronko.dph.service.XmlTemplateEngine;
import com.ronko.dph.service.XmlTemplateManager;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.text.Normalizer;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SettingsController {

    // Personal data
    @FXML private TextField dicField;
    @FXML private TextField jmenoField;
    @FXML private TextField prijmeniField;
    @FXML private TextField titulField;
    @FXML private TextField emailField;
    @FXML private TextField cTelefField;

    // Address
    @FXML private TextField uliceField;
    @FXML private TextField cPopField;
    @FXML private TextField cOrientField;
    @FXML private TextField nazObceField;
    @FXML private TextField pscField;
    @FXML private TextField statField;

    // Tax office - changed to ComboBox
    @FXML private ComboBox<FinancialOffice> financialOfficeCombo;
    @FXML private ComboBox<FinancialOffice.Workplace> workplaceCombo;

    // Document settings
    @FXML private TextField cOkecField;
    @FXML private ComboBox<String> typPlatceCombo;
    @FXML private ComboBox<String> transCombo;
    @FXML private ComboBox<String> dapdphFormaCombo;
    @FXML private ComboBox<String> khdphFormaCombo;

    // DPHKH1 specific
    @FXML private TextField idDatsField;
    @FXML private ComboBox<Odberatel> odberatelCombo;

    // VAT settings
    @FXML private TextField defaultVatRateField;

    // XSD Schema settings
    @FXML private TextField dphdp3SchemaUrlField;
    @FXML private TextField dphkh1SchemaUrlField;
    @FXML private TextField dphdp3InfoUrlField;
    @FXML private TextField dphkh1InfoUrlField;
    @FXML private Label dphdp3SchemaStatusLabel;
    @FXML private Label dphkh1SchemaStatusLabel;
    @FXML private Label schemaCacheStatusLabel;

    // Template settings
    @FXML private TabPane templatesTabPane;
    @FXML private TextArea dphdp3TemplateArea;
    @FXML private TextArea dphkh1TemplateArea;
    @FXML private Label dphdp3ValidationLabel;
    @FXML private Label dphkh1ValidationLabel;

    // Status
    @FXML private Label statusLabel;
    @FXML private VBox validationErrorsBox;

    private UserSettings settings;
    private OdberatelRepository odberatelRepository;
    private XmlTemplateManager templateManager;
    private XmlTemplateEngine templateEngine;

    @FXML
    public void initialize() {
        settings = UserSettings.getInstance();
        odberatelRepository = OdberatelRepository.getInstance();
        templateManager = XmlTemplateManager.getInstance();
        templateEngine = new XmlTemplateEngine();

        // Setup odberatel combo
        refreshOdberatelCombo();

        // Initialize combo boxes with descriptive labels
        typPlatceCombo.getItems().addAll("P - Plátce DPH", "N - Neplátce DPH");
        transCombo.getItems().addAll("A - Automatická transakce", "N - Není automatická");
        dapdphFormaCombo.getItems().addAll("B - Běžné podání", "E - Elektronické", "R - Rozšířené");
        khdphFormaCombo.getItems().addAll("B - Běžné podání", "E - Elektronické", "R - Rozšířené");

        // Initialize financial office dropdowns
        setupFinancialOfficeComboBoxes();

        loadSettings();
        loadTemplates();
        setupSearchShortcuts();
    }

    /**
     * Sets up the financial office combo boxes with data and listeners.
     */
    private void setupFinancialOfficeComboBoxes() {
        FinancialOfficeManager officeManager = FinancialOfficeManager.getInstance();

        // Load financial offices into combo box
        financialOfficeCombo.getItems().setAll(officeManager.getAllOffices());

        // Listener: when financial office is selected, load its workplaces
        financialOfficeCombo.setOnAction(event -> {
            FinancialOffice selectedOffice = financialOfficeCombo.getValue();
            if (selectedOffice != null) {
                workplaceCombo.getItems().setAll(selectedOffice.getWorkplaces());
                workplaceCombo.setValue(null); // Clear previous selection
            } else {
                workplaceCombo.getItems().clear();
            }
        });
    }

    /**
     * Loads the financial office and workplace from UserSettings into the combo boxes.
     */
    private void loadFinancialOfficeFromSettings() {
        FinancialOfficeManager officeManager = FinancialOfficeManager.getInstance();

        String savedCUfo = settings.getCUfo();
        String savedCPracufo = settings.getCPracufo();

        if (savedCUfo != null && !savedCUfo.isEmpty()) {
            Optional<FinancialOffice> office = officeManager.findOfficeByCode(savedCUfo);
            if (office.isPresent()) {
                financialOfficeCombo.setValue(office.get());

                // Load workplaces for this office
                workplaceCombo.getItems().setAll(office.get().getWorkplaces());

                // Find and select the saved workplace
                if (savedCPracufo != null && !savedCPracufo.isEmpty()) {
                    Optional<FinancialOffice.Workplace> workplace =
                            officeManager.findWorkplaceByCode(office.get(), savedCPracufo);
                    workplace.ifPresent(workplaceCombo::setValue);
                }
            }
        }
    }

    private void setupSearchShortcuts() {
        // Create key combination for Ctrl+F (Windows/Linux) and Command+F (macOS)
        KeyCombination findCombination = new KeyCodeCombination(KeyCode.F, KeyCombination.SHORTCUT_DOWN);

        // Add search functionality to dphdp3 template area
        dphdp3TemplateArea.setOnKeyPressed(event -> {
            if (findCombination.match(event)) {
                event.consume();
                showSearchDialog(dphdp3TemplateArea);
            }
        });

        // Add search functionality to dphkh1 template area
        dphkh1TemplateArea.setOnKeyPressed(event -> {
            if (findCombination.match(event)) {
                event.consume();
                showSearchDialog(dphkh1TemplateArea);
            }
        });
    }

    private void showSearchDialog(TextArea textArea) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Vyhledat");
        dialog.setHeaderText("Hledat text v šabloně");

        // Create dialog content
        VBox content = new VBox(10);
        content.setPadding(new Insets(10));

        TextField searchField = new TextField();
        searchField.setPromptText("Hledaný text...");
        searchField.setPrefWidth(300);

        CheckBox exactMatchCheck = new CheckBox("Přesné hledání (rozlišovat velká/malá písmena a diakritiku)");

        Label resultLabel = new Label();
        resultLabel.setStyle("-fx-text-fill: #666;");

        content.getChildren().addAll(
            new Label("Hledat:"),
            searchField,
            exactMatchCheck,
            resultLabel
        );

        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().addAll(
            new ButtonType("Najít další", ButtonBar.ButtonData.OK_DONE),
            ButtonType.CLOSE
        );

        // Track search position
        final int[] lastSearchPosition = {0};

        // Handle search button
        Button findButton = (Button) dialog.getDialogPane().lookupButton(
            dialog.getDialogPane().getButtonTypes().get(0)
        );

        findButton.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            event.consume(); // Prevent dialog from closing

            String searchText = searchField.getText();
            if (searchText.isEmpty()) {
                resultLabel.setText("Zadejte text k vyhledání");
                resultLabel.setStyle("-fx-text-fill: #d32f2f;");
                return;
            }

            String content_text = textArea.getText();
            String searchContent;
            String searchTerm;

            if (exactMatchCheck.isSelected()) {
                // Exact match - use original text
                searchContent = content_text;
                searchTerm = searchText;
            } else {
                // Default: normalize (remove diacritics and lowercase)
                searchContent = normalizeText(content_text);
                searchTerm = normalizeText(searchText);
            }

            int foundIndex = searchContent.indexOf(searchTerm, lastSearchPosition[0]);

            if (foundIndex == -1 && lastSearchPosition[0] > 0) {
                // Wrap around to beginning
                foundIndex = searchContent.indexOf(searchTerm, 0);
                if (foundIndex != -1) {
                    resultLabel.setText("Hledání pokračuje od začátku");
                    resultLabel.setStyle("-fx-text-fill: #1976d2;");
                }
            }

            if (foundIndex != -1) {
                textArea.selectRange(foundIndex, foundIndex + searchText.length());
                textArea.requestFocus();
                lastSearchPosition[0] = foundIndex + 1;

                // Count total occurrences
                int count = 0;
                int pos = 0;
                while ((pos = searchContent.indexOf(searchTerm, pos)) != -1) {
                    count++;
                    pos++;
                }
                resultLabel.setText("Nalezeno (celkem " + count + " výskytů)");
                resultLabel.setStyle("-fx-text-fill: #388e3c;");
            } else {
                resultLabel.setText("Text nenalezen");
                resultLabel.setStyle("-fx-text-fill: #d32f2f;");
                lastSearchPosition[0] = 0;
            }
        });

        // Reset search position when search text changes
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            lastSearchPosition[0] = 0;
            resultLabel.setText("");
        });

        // Reset search position when exact match checkbox changes
        exactMatchCheck.selectedProperty().addListener((obs, oldVal, newVal) -> {
            lastSearchPosition[0] = 0;
            resultLabel.setText("");
        });

        // Focus search field when dialog opens
        searchField.requestFocus();

        dialog.showAndWait();
    }

    /**
     * Normalizes text by removing diacritics and converting to lowercase.
     * This makes search user-friendly by ignoring accents and case.
     *
     * @param text The text to normalize
     * @return Normalized text without diacritics and in lowercase
     */
    private String normalizeText(String text) {
        if (text == null) {
            return "";
        }

        // Decompose characters (e.g., á -> a + ´)
        String normalized = Normalizer.normalize(text, Normalizer.Form.NFD);

        // Remove diacritical marks (combining characters)
        normalized = normalized.replaceAll("\\p{M}", "");

        // Convert to lowercase
        return normalized.toLowerCase();
    }

    private void loadSettings() {
        dicField.setText(settings.getDic());
        jmenoField.setText(settings.getJmeno());
        prijmeniField.setText(settings.getPrijmeni());
        titulField.setText(settings.getTitul());
        emailField.setText(settings.getEmail());
        cTelefField.setText(settings.getCTelef());

        uliceField.setText(settings.getUlice());
        cPopField.setText(settings.getCPop());
        cOrientField.setText(settings.getCOrient());
        nazObceField.setText(settings.getNazObce());
        pscField.setText(settings.getPsc());
        statField.setText(settings.getStat());

        // Load financial office and workplace from settings
        loadFinancialOfficeFromSettings();

        cOkecField.setText(settings.getCOkec());
        typPlatceCombo.setValue(getComboValueFromCode(settings.getTypPlatce(), typPlatceCombo));
        transCombo.setValue(getComboValueFromCode(settings.getTrans(), transCombo));
        dapdphFormaCombo.setValue(getComboValueFromCode(settings.getDapdphForma(), dapdphFormaCombo));
        khdphFormaCombo.setValue(getComboValueFromCode(settings.getKhdphForma(), khdphFormaCombo));

        idDatsField.setText(settings.getIdDats());
        // Select the default odberatel stored in settings
        var savedDic = settings.getDicOdb();
        if (savedDic != null && !savedDic.isBlank()) {
            odberatelRepository.findByDic(savedDic).ifPresent(odberatelCombo::setValue);
        }

        defaultVatRateField.setText(String.valueOf(settings.getDefaultVatRate()));

        dphdp3SchemaUrlField.setText(settings.getDphdp3SchemaUrl());
        dphkh1SchemaUrlField.setText(settings.getDphkh1SchemaUrl());
        dphdp3InfoUrlField.setText(settings.getDphdp3InfoUrl());
        dphkh1InfoUrlField.setText(settings.getDphkh1InfoUrl());

        updateSchemaStatus();
    }

    private void loadTemplates() {
        try {
            dphdp3TemplateArea.setText(templateManager.loadDphdp3Template());
            dphkh1TemplateArea.setText(templateManager.loadDphkh1Template());
        } catch (IOException e) {
            statusLabel.setText("Chyba při načítání šablon: " + e.getMessage());
            statusLabel.setStyle("-fx-text-fill: #d32f2f;");
        }
    }

    @FXML
    private void onValidateDphdp3() {
        String template = dphdp3TemplateArea.getText();
        ValidationResult result = templateEngine.validateTemplate(template, "dphdp3");

        if (result.isValid()) {
            dphdp3ValidationLabel.setText("Šablona je validní");
            dphdp3ValidationLabel.setStyle("-fx-text-fill: #388e3c;");
        } else {
            dphdp3ValidationLabel.setText(String.join("; ", result.getErrors()));
            dphdp3ValidationLabel.setStyle("-fx-text-fill: #d32f2f;");
        }
    }

    @FXML
    private void onValidateDphkh1() {
        String template = dphkh1TemplateArea.getText();
        ValidationResult result = templateEngine.validateTemplate(template, "dphkh1");

        if (result.isValid()) {
            dphkh1ValidationLabel.setText("Šablona je validní");
            dphkh1ValidationLabel.setStyle("-fx-text-fill: #388e3c;");
        } else {
            dphkh1ValidationLabel.setText(String.join("; ", result.getErrors()));
            dphkh1ValidationLabel.setStyle("-fx-text-fill: #d32f2f;");
        }
    }

    @FXML
    private void onResetDphdp3() {
        try {
            templateManager.resetDphdp3ToDefault();
            dphdp3TemplateArea.setText(templateManager.loadDphdp3Template());
            dphdp3ValidationLabel.setText("Šablona obnovena na výchozí");
            dphdp3ValidationLabel.setStyle("-fx-text-fill: #1976d2;");
        } catch (IOException e) {
            dphdp3ValidationLabel.setText("Chyba: " + e.getMessage());
            dphdp3ValidationLabel.setStyle("-fx-text-fill: #d32f2f;");
        }
    }

    @FXML
    private void onResetDphkh1() {
        try {
            templateManager.resetDphkh1ToDefault();
            dphkh1TemplateArea.setText(templateManager.loadDphkh1Template());
            dphkh1ValidationLabel.setText("Šablona obnovena na výchozí");
            dphkh1ValidationLabel.setStyle("-fx-text-fill: #1976d2;");
        } catch (IOException e) {
            dphkh1ValidationLabel.setText("Chyba: " + e.getMessage());
            dphkh1ValidationLabel.setStyle("-fx-text-fill: #d32f2f;");
        }
    }

    private void refreshOdberatelCombo() {
        var current = odberatelCombo.getValue();
        odberatelCombo.getItems().setAll(odberatelRepository.getAll());
        if (current != null) {
            odberatelCombo.getItems().stream()
                    .filter(o -> o.getId().equals(current.getId()))
                    .findFirst()
                    .ifPresent(odberatelCombo::setValue);
        }
    }

    @FXML
    private void onEditOdberatele() {
        try {
            var loader = new FXMLLoader(getClass().getResource("/com/ronko/dph/odberatel-manager-view.fxml"));
            var stage = new Stage();
            stage.setTitle("Správa odběratelů");
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.initOwner(odberatelCombo.getScene().getWindow());
            stage.setScene(new Scene(loader.load()));
            OdberatelManagerController ctrl = loader.getController();
            ctrl.setOnCloseCallback(v -> refreshOdberatelCombo());
            stage.showAndWait();
            refreshOdberatelCombo();
        } catch (IOException e) {
            statusLabel.setText("Chyba při otevření dialogu: " + e.getMessage());
            statusLabel.setStyle("-fx-text-fill: #d32f2f;");
        }
    }

    @FXML
    private void onSaveClick() {
        // Update settings from fields
        settings.setDic(dicField.getText().trim());
        settings.setJmeno(jmenoField.getText().trim());
        settings.setPrijmeni(prijmeniField.getText().trim());
        settings.setTitul(titulField.getText().trim());
        settings.setEmail(emailField.getText().trim());
        settings.setCTelef(cTelefField.getText().trim());

        settings.setUlice(uliceField.getText().trim());
        settings.setCPop(cPopField.getText().trim());
        settings.setCOrient(cOrientField.getText().trim());
        settings.setNazObce(nazObceField.getText().trim());
        settings.setPsc(pscField.getText().trim());
        settings.setStat(statField.getText().trim());

        // Save financial office codes from combo box selection
        FinancialOffice selectedOffice = financialOfficeCombo.getValue();
        if (selectedOffice != null) {
            settings.setCUfo(selectedOffice.getCode());
        } else {
            settings.setCUfo("");
        }

        FinancialOffice.Workplace selectedWorkplace = workplaceCombo.getValue();
        if (selectedWorkplace != null) {
            settings.setCPracufo(selectedWorkplace.getCode());
        } else {
            settings.setCPracufo("");
        }

        settings.setCOkec(cOkecField.getText().trim());
        settings.setTypPlatce(getCodeFromComboValue(typPlatceCombo.getValue()));
        settings.setTrans(getCodeFromComboValue(transCombo.getValue()));
        settings.setDapdphForma(getCodeFromComboValue(dapdphFormaCombo.getValue()));
        settings.setKhdphForma(getCodeFromComboValue(khdphFormaCombo.getValue()));

        settings.setIdDats(idDatsField.getText().trim());
        // Persist selected odberatel's DIČ as the default
        var selectedOdberatel = odberatelCombo.getValue();
        settings.setDicOdb(selectedOdberatel != null ? selectedOdberatel.getDic() : "");

        // Parse VAT rate from text field
        try {
            int vatRate = Integer.parseInt(defaultVatRateField.getText().trim());
            settings.setDefaultVatRate(vatRate);
        } catch (NumberFormatException e) {
            statusLabel.setText("Sazba DPH musí být celé číslo");
            statusLabel.setStyle("-fx-text-fill: #d32f2f;");
            return;
        }

        // Save XSD Schema URLs
        settings.setDphdp3SchemaUrl(dphdp3SchemaUrlField.getText().trim());
        settings.setDphkh1SchemaUrl(dphkh1SchemaUrlField.getText().trim());
        settings.setDphdp3InfoUrl(dphdp3InfoUrlField.getText().trim());
        settings.setDphkh1InfoUrl(dphkh1InfoUrlField.getText().trim());

        // Validate
        ValidationResult validation = settings.validate();
        validationErrorsBox.getChildren().clear();

        if (!validation.isValid()) {
            for (String error : validation.getErrors()) {
                Label errorLabel = new Label("• " + error);
                errorLabel.setStyle("-fx-text-fill: #d32f2f;");
                validationErrorsBox.getChildren().add(errorLabel);
            }
            statusLabel.setText("Opravte prosím chyby ve formuláři");
            statusLabel.setStyle("-fx-text-fill: #d32f2f;");
            return;
        }

        // Save settings
        try {
            settings.save();
        } catch (IOException e) {
            statusLabel.setText("Chyba při ukládání nastavení: " + e.getMessage());
            statusLabel.setStyle("-fx-text-fill: #d32f2f;");
            return;
        }

        // Save templates
        try {
            templateManager.saveDphdp3Template(dphdp3TemplateArea.getText());
            templateManager.saveDphkh1Template(dphkh1TemplateArea.getText());
        } catch (IOException e) {
            statusLabel.setText("Chyba při ukládání šablon: " + e.getMessage());
            statusLabel.setStyle("-fx-text-fill: #d32f2f;");
            return;
        }

        statusLabel.setText("Nastavení bylo úspěšně uloženo");
        statusLabel.setStyle("-fx-text-fill: #388e3c;");
    }

    @FXML
    private void onResetClick() {
        loadSettings();
        loadTemplates();
        validationErrorsBox.getChildren().clear();
        statusLabel.setText("");
    }

    @FXML
    private void onUpdateDphdp3Schema() {
        dphdp3SchemaStatusLabel.setText("Stahuji schéma...");
        dphdp3SchemaStatusLabel.setStyle("-fx-text-fill: #1976d2;");

        try {
            SchemaManager schemaManager = SchemaManager.getInstance();
            schemaManager.updateDphdp3Schema();
            dphdp3SchemaStatusLabel.setText("Schéma úspěšně aktualizováno");
            dphdp3SchemaStatusLabel.setStyle("-fx-text-fill: #388e3c;");
            updateSchemaStatus();
        } catch (Exception e) {
            dphdp3SchemaStatusLabel.setText("Chyba při stahování: " + e.getMessage());
            dphdp3SchemaStatusLabel.setStyle("-fx-text-fill: #d32f2f;");
        }
    }

    @FXML
    private void onUpdateDphkh1Schema() {
        dphkh1SchemaStatusLabel.setText("Stahuji schéma...");
        dphkh1SchemaStatusLabel.setStyle("-fx-text-fill: #1976d2;");

        try {
            SchemaManager schemaManager = SchemaManager.getInstance();
            schemaManager.updateDphkh1Schema();
            dphkh1SchemaStatusLabel.setText("Schéma úspěšně aktualizováno");
            dphkh1SchemaStatusLabel.setStyle("-fx-text-fill: #388e3c;");
            updateSchemaStatus();
        } catch (Exception e) {
            dphkh1SchemaStatusLabel.setText("Chyba při stahování: " + e.getMessage());
            dphkh1SchemaStatusLabel.setStyle("-fx-text-fill: #d32f2f;");
        }
    }

    @FXML
    private void onClearSchemaCache() {
        try {
            SchemaManager schemaManager = SchemaManager.getInstance();
            schemaManager.clearCache();
            schemaCacheStatusLabel.setText("Cache schémat vymazána");
            schemaCacheStatusLabel.setStyle("-fx-text-fill: #388e3c;");
            updateSchemaStatus();
        } catch (Exception e) {
            schemaCacheStatusLabel.setText("Chyba: " + e.getMessage());
            schemaCacheStatusLabel.setStyle("-fx-text-fill: #d32f2f;");
        }
    }

    private void updateSchemaStatus() {
        SchemaManager schemaManager = SchemaManager.getInstance();

        // Update DPHDP3 status
        if (schemaManager.hasDphdp3Schema()) {
            java.time.Instant lastUpdate = schemaManager.getDphdp3SchemaLastUpdate();
            if (lastUpdate.equals(java.time.Instant.EPOCH)) {
                dphdp3SchemaStatusLabel.setText("Schéma není staženo");
                dphdp3SchemaStatusLabel.setStyle("-fx-text-fill: #666;");
            } else {
                java.time.format.DateTimeFormatter formatter =
                    java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
                    .withZone(java.time.ZoneId.systemDefault());
                dphdp3SchemaStatusLabel.setText("Naposledy aktualizováno: " + formatter.format(lastUpdate));
                dphdp3SchemaStatusLabel.setStyle("-fx-text-fill: #666;");
            }
        } else {
            dphdp3SchemaStatusLabel.setText("Schéma není staženo");
            dphdp3SchemaStatusLabel.setStyle("-fx-text-fill: #666;");
        }

        // Update DPHKH1 status
        if (schemaManager.hasDphkh1Schema()) {
            java.time.Instant lastUpdate = schemaManager.getDphkh1SchemaLastUpdate();
            if (lastUpdate.equals(java.time.Instant.EPOCH)) {
                dphkh1SchemaStatusLabel.setText("Schéma není staženo");
                dphkh1SchemaStatusLabel.setStyle("-fx-text-fill: #666;");
            } else {
                java.time.format.DateTimeFormatter formatter =
                    java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
                    .withZone(java.time.ZoneId.systemDefault());
                dphkh1SchemaStatusLabel.setText("Naposledy aktualizováno: " + formatter.format(lastUpdate));
                dphkh1SchemaStatusLabel.setStyle("-fx-text-fill: #666;");
            }
        } else {
            dphkh1SchemaStatusLabel.setText("Schéma není staženo");
            dphkh1SchemaStatusLabel.setStyle("-fx-text-fill: #666;");
        }
    }

    /**
     * Extract code from combo box value (e.g., "P - Plátce DPH" -> "P")
     */
    private String getCodeFromComboValue(String comboValue) {
        if (comboValue == null || comboValue.isEmpty()) {
            return "";
        }
        // Extract code before the " - " separator
        int separatorIndex = comboValue.indexOf(" - ");
        if (separatorIndex > 0) {
            return comboValue.substring(0, separatorIndex);
        }
        return comboValue;
    }

    /**
     * Get combo box display value from code (e.g., "P" -> "P - Plátce DPH")
     */
    private String getComboValueFromCode(String code, ComboBox<String> comboBox) {
        if (code == null || code.isEmpty()) {
            return null;
        }
        // Find item in combo box that starts with the code
        for (String item : comboBox.getItems()) {
            if (item.startsWith(code + " - ")) {
                return item;
            }
        }
        // If not found, return first item as default
        return comboBox.getItems().isEmpty() ? null : comboBox.getItems().get(0);
    }
}
