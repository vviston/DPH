package com.ronko.dph.controller;

import com.ronko.dph.model.CostItem;
import com.ronko.dph.model.DphSubmission;
import com.ronko.dph.model.SavedSubmission;
import com.ronko.dph.model.UserSettings;
import com.ronko.dph.model.ValidationResult;
import com.ronko.dph.service.DphXmlGenerator;
import com.ronko.dph.service.SubmissionRepository;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import javafx.stage.Stage;

import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

public class SubmissionController {

    @FXML private TextField submissionNameField;
    @FXML private ComboBox<Integer> yearCombo;
    @FXML private ComboBox<Integer> monthCombo;
    @FXML private TextField invoiceAmountField;
    @FXML private ComboBox<Integer> vatRateCombo;
    @FXML private CheckBox includeCostsCheckbox;
    @FXML private VBox costsSection;
    @FXML private TextField invoiceNumberField;
    @FXML private DatePicker submissionDatePicker;
    @FXML private DatePicker taxDatePicker;

    // Cost items input
    @FXML private TextField costDescriptionField;
    @FXML private TextField costAmountField;
    @FXML private ComboBox<Integer> costVatRateCombo;
    @FXML private TextField costDodavatelDicField;
    @FXML private TextField costEvidencniCisloField;
    @FXML private DatePicker costDppdPicker;

    // Cost items table
    @FXML private TableView<CostItem> costItemsTable;
    @FXML private TableColumn<CostItem, String> costDescColumn;
    @FXML private TableColumn<CostItem, String> costAmountColumn;
    @FXML private TableColumn<CostItem, String> costVatRateColumn;
    @FXML private TableColumn<CostItem, String> costTaxBaseColumn;
    @FXML private TableColumn<CostItem, String> costVatColumn;
    @FXML private TableColumn<CostItem, String> costDodavatelColumn;
    @FXML private TableColumn<CostItem, String> costEvidencniColumn;
    @FXML private TableColumn<CostItem, Void> costActionColumn;

    // Calculated values display
    @FXML private Label taxBaseLabel;
    @FXML private Label vatAmountLabel;
    @FXML private Label totalTaxBaseLabel;
    @FXML private Label totalVatLabel;

    // Cost summary labels
    @FXML private VBox costsSummarySection;
    @FXML private Label costsTaxBaseLabel;
    @FXML private Label costsVatLabel;

    @FXML private Label statusLabel;
    @FXML private VBox validationErrorsBox;

    private DphSubmission submission;
    private UserSettings settings;
    private SubmissionRepository repository;
    private ObservableList<CostItem> costItemsList;

    @FXML
    public void initialize() {
        settings = UserSettings.getInstance();
        repository = SubmissionRepository.getInstance();
        submission = new DphSubmission();
        costItemsList = FXCollections.observableArrayList();

        // Initialize year combo (current year and previous 2 years)
        int currentYear = LocalDate.now().getYear();
        for (int y = currentYear; y >= currentYear - 2; y--) {
            yearCombo.getItems().add(y);
        }
        yearCombo.setValue(currentYear);

        // Initialize month combo
        for (int m = 1; m <= 12; m++) {
            monthCombo.getItems().add(m);
        }
        monthCombo.setValue(LocalDate.now().getMonthValue());

        // Initialize VAT rate combo
        vatRateCombo.getItems().addAll(21, 12, 0);
        vatRateCombo.setValue(settings.getDefaultVatRate());

        // Initialize cost VAT rate combo
        costVatRateCombo.getItems().addAll(21, 12, 0);
        costVatRateCombo.setValue(settings.getDefaultVatRate());

        // Initialize date pickers
        submissionDatePicker.setValue(LocalDate.now());
        updateDefaultTaxDate();

        // Setup cost items table
        setupCostItemsTable();

        // Hide costs section initially
        costsSection.setVisible(false);
        costsSection.setManaged(false);
        costsSummarySection.setVisible(false);
        costsSummarySection.setManaged(false);

        // Add listeners
        includeCostsCheckbox.selectedProperty().addListener((obs, oldVal, newVal) -> {
            costsSection.setVisible(newVal);
            costsSection.setManaged(newVal);
            costsSummarySection.setVisible(newVal);
            costsSummarySection.setManaged(newVal);
            recalculate();
        });

        invoiceAmountField.textProperty().addListener((obs, oldVal, newVal) -> recalculate());
        vatRateCombo.valueProperty().addListener((obs, oldVal, newVal) -> recalculate());

        // Update default tax date when year/month changes
        yearCombo.valueProperty().addListener((obs, oldVal, newVal) -> updateDefaultTaxDate());
        monthCombo.valueProperty().addListener((obs, oldVal, newVal) -> updateDefaultTaxDate());

        recalculate();
    }

    private void setupCostItemsTable() {
        costItemsTable.setItems(costItemsList);

        costDescColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getDescription()));

        costAmountColumn.setCellValueFactory(data ->
                new SimpleStringProperty(formatAmount(data.getValue().getAmountWithVat())));

        costVatRateColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getVatRate() + "%"));

        costTaxBaseColumn.setCellValueFactory(data ->
                new SimpleStringProperty(formatAmount(data.getValue().calculateTaxBase())));

        costVatColumn.setCellValueFactory(data ->
                new SimpleStringProperty(formatAmount(data.getValue().calculateVat())));

        costDodavatelColumn.setCellValueFactory(data ->
                new SimpleStringProperty(nullSafe(data.getValue().getDodavatelDic())));

        costEvidencniColumn.setCellValueFactory(data ->
                new SimpleStringProperty(nullSafe(data.getValue().getEvidencniCislo())));

        // Add delete button column
        costActionColumn.setCellFactory(col -> new TableCell<>() {
            private final Button deleteBtn = new Button("X");
            {
                deleteBtn.setStyle("-fx-background-color: #f44336; -fx-text-fill: white; -fx-font-size: 10px; -fx-padding: 2 6;");
                deleteBtn.setOnAction(e -> {
                    CostItem item = getTableView().getItems().get(getIndex());
                    costItemsList.remove(item);
                    submission.removeCostItem(item);
                    recalculate();
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : deleteBtn);
            }
        });
    }

    @FXML
    private void onAddCostItem() {
        String description = costDescriptionField.getText().trim();
        String amountText = costAmountField.getText().trim();
        Integer vatRate = costVatRateCombo.getValue();

        if (description.isEmpty() || amountText.isEmpty() || vatRate == null) {
            return;
        }

        try {
            BigDecimal amount = parseAmount(amountText);
            if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                return;
            }

            String dodavatelDic = costDodavatelDicField.getText().trim();
            String evidencniCislo = costEvidencniCisloField.getText().trim();
            LocalDate dppd = costDppdPicker.getValue();

            // U přijatých plnění nad 10 000 Kč vč. DPH jsou údaje pro oddíl B2 povinné
            if (amount.compareTo(CostItem.B2_THRESHOLD) > 0
                    && (dodavatelDic.isEmpty() || evidencniCislo.isEmpty() || dppd == null)) {
                statusLabel.setText("Náklad nad 10 000 Kč vyžaduje DIČ dodavatele, evidenční číslo dokladu a DPPD (oddíl B2 KH).");
                statusLabel.setStyle("-fx-text-fill: #f44336;");
                return;
            }

            CostItem item = new CostItem(description, amount, vatRate,
                    dodavatelDic.isEmpty() ? null : dodavatelDic,
                    evidencniCislo.isEmpty() ? null : evidencniCislo,
                    dppd);
            costItemsList.add(item);
            submission.addCostItem(item);

            // Clear input fields
            costDescriptionField.clear();
            costAmountField.clear();
            costDodavatelDicField.clear();
            costEvidencniCisloField.clear();
            costDppdPicker.setValue(null);
            statusLabel.setText("");

            recalculate();
        } catch (NumberFormatException e) {
            // Invalid amount, ignore
        }
    }

    private String nullSafe(String value) {
        return value != null ? value : "";
    }


    private void recalculate() {
        try {
            BigDecimal invoiceAmount = parseAmount(invoiceAmountField.getText());
            int vatRate = vatRateCombo.getValue() != null ? vatRateCombo.getValue() : 21;

            submission.setInvoiceAmountWithVat(invoiceAmount);
            submission.setVatRate(vatRate);
            submission.setIncludeCosts(includeCostsCheckbox.isSelected());

            // Update display - invoice values
            taxBaseLabel.setText(formatAmount(submission.calculateTaxBase()));
            vatAmountLabel.setText(formatAmount(submission.calculateVat()));

            // Update costs summary
            if (includeCostsCheckbox.isSelected()) {
                costsTaxBaseLabel.setText(formatAmount(submission.getCostsTaxBase()));
                costsVatLabel.setText("-" + formatAmount(submission.getCostsVat()));
            }

            // Update totals
            totalTaxBaseLabel.setText(formatAmount(submission.getTotalTaxBase()));
            totalVatLabel.setText(formatAmount(submission.getTotalVat()));

        } catch (NumberFormatException e) {
            // Invalid input, keep previous values
        }
    }

    private void updateDefaultTaxDate() {
        Integer year = yearCombo.getValue();
        Integer month = monthCombo.getValue();

        if (year != null && month != null) {
            // Set DPPD to last day of selected month
            LocalDate lastDayOfMonth = YearMonth.of(year, month).atEndOfMonth();
            taxDatePicker.setValue(lastDayOfMonth);
        }
    }

    private BigDecimal parseAmount(String text) {
        if (text == null || text.isBlank()) {
            return BigDecimal.ZERO;
        }
        // Support both . and , as decimal separator
        text = text.replace(",", ".").replace(" ", "");
        return new BigDecimal(text);
    }

    private String formatAmount(BigDecimal amount) {
        return String.format("%,.2f Kč", amount);
    }

    @FXML
    private void onGenerateClick() {
        validationErrorsBox.getChildren().clear();

        // Validate settings first
        ValidationResult settingsValidation = settings.validate();
        if (!settingsValidation.isValid()) {
            for (String error : settingsValidation.getErrors()) {
                Label errorLabel = new Label("• Nastavení: " + error);
                errorLabel.setStyle("-fx-text-fill: #d32f2f;");
                validationErrorsBox.getChildren().add(errorLabel);
            }
            statusLabel.setText("Nejdříve vyplňte nastavení");
            statusLabel.setStyle("-fx-text-fill: #d32f2f;");
            return;
        }

        // Validate submission
        ValidationResult submissionValidation = validateSubmission();
        if (!submissionValidation.isValid()) {
            for (String error : submissionValidation.getErrors()) {
                Label errorLabel = new Label("• " + error);
                errorLabel.setStyle("-fx-text-fill: #d32f2f;");
                validationErrorsBox.getChildren().add(errorLabel);
            }
            statusLabel.setText("Opravte prosím chyby");
            statusLabel.setStyle("-fx-text-fill: #d32f2f;");
            return;
        }

        // Update submission object
        int year = yearCombo.getValue();
        int month = monthCombo.getValue();
        submission.setYear(year);
        submission.setMonth(month);
        submission.setTaxDate(taxDatePicker.getValue());
        submission.setSubmissionDate(submissionDatePicker.getValue());
        submission.setInvoiceNumber(invoiceNumberField.getText().trim());



        // Choose output directory
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Vyberte složku pro uložení souborů");
        chooser.setInitialDirectory(new File(System.getProperty("user.home")));

        Stage stage = (Stage) yearCombo.getScene().getWindow();
        File directory = chooser.showDialog(stage);

        if (directory == null) {
            return; // User cancelled
        }

        try {
            // Generate XML content and save to files
            DphXmlGenerator generator = new DphXmlGenerator(settings, submission);
            String dphdp3File = generator.generateDPHDP3(directory);
            String dphkh1File = generator.generateDPHKH1(directory);

            // Also generate XML strings for history
            String dphdp3Xml = generator.generateDPHDP3AsString();
            String dphkh1Xml = generator.generateDPHKH1AsString();

            // Create and save submission to history
            SavedSubmission savedSubmission = new SavedSubmission(submissionNameField.getText().trim(), submission);
            savedSubmission.setDphdp3Xml(dphdp3Xml);
            savedSubmission.setDphkh1Xml(dphkh1Xml);

            repository.save(savedSubmission);

            statusLabel.setText("Soubory uloženy: " + dphdp3File + ", " + dphkh1File);
            statusLabel.setStyle("-fx-text-fill: #388e3c;");

            // Clear form after successful save
            onClearClick();

        } catch (Exception e) {
            statusLabel.setText("Chyba při generování: " + e.getMessage());
            statusLabel.setStyle("-fx-text-fill: #d32f2f;");
        }
    }

    private ValidationResult validateSubmission() {
        ValidationResult result = new ValidationResult();

        String name = submissionNameField.getText();
        if (name == null || name.trim().isEmpty()) {
            result.addError("Název podání je povinný");
        }

        BigDecimal amount = parseAmount(invoiceAmountField.getText());
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            result.addError("Částka faktury musí být větší než 0");
        }

        if (yearCombo.getValue() == null) {
            result.addError("Vyberte rok");
        }

        if (monthCombo.getValue() == null) {
            result.addError("Vyberte měsíc");
        }

        if (taxDatePicker.getValue() == null) {
            result.addError("Vyberte DPPD (datum zdanitelného plnění)");
        }

        if (submissionDatePicker.getValue() == null) {
            result.addError("Vyberte datum podání");
        }

        return result;
    }

    @FXML
    private void onClearClick() {
        submissionNameField.clear();
        invoiceAmountField.clear();
        invoiceNumberField.clear();
        costDescriptionField.clear();
        costAmountField.clear();
        includeCostsCheckbox.setSelected(false);
        vatRateCombo.setValue(settings.getDefaultVatRate());
        costVatRateCombo.setValue(settings.getDefaultVatRate());
        yearCombo.setValue(LocalDate.now().getYear());
        monthCombo.setValue(LocalDate.now().getMonthValue());
        submissionDatePicker.setValue(LocalDate.now());
        updateDefaultTaxDate();
        validationErrorsBox.getChildren().clear();

        // Clear cost items
        costItemsList.clear();
        submission.clearCostItems();

        recalculate();
    }
}
