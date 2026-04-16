package com.ronko.dph.controller;

import com.ronko.dph.model.SavedSubmission;
import com.ronko.dph.service.SubmissionRepository;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.format.DateTimeFormatter;

public class HistoryController {

    @FXML private TableView<SavedSubmission> submissionsTable;
    @FXML private TableColumn<SavedSubmission, String> nameColumn;
    @FXML private TableColumn<SavedSubmission, String> periodColumn;
    @FXML private TableColumn<SavedSubmission, String> vatColumn;
    @FXML private TableColumn<SavedSubmission, String> createdColumn;

    @FXML private VBox detailPane;
    @FXML private Label detailNameLabel;
    @FXML private Label detailPeriodLabel;
    @FXML private Label detailInvoiceLabel;
    @FXML private Label detailTaxBaseLabel;
    @FXML private Label detailVatLabel;
    @FXML private Label detailCreatedLabel;

    @FXML private TabPane xmlTabPane;
    @FXML private TextArea dphdp3TextArea;
    @FXML private TextArea dphkh1TextArea;

    @FXML private Button deleteButton;
    @FXML private Label statusLabel;

    private SubmissionRepository repository;
    private ObservableList<SavedSubmission> submissions;

    @FXML
    public void initialize() {
        repository = SubmissionRepository.getInstance();
        submissions = FXCollections.observableArrayList();

        // Setup table columns
        nameColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getName()));
        periodColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getPeriodDisplay()));
        vatColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getVatDisplay()));
        createdColumn.setCellValueFactory(data -> {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
            return new SimpleStringProperty(data.getValue().getCreatedAt().format(formatter));
        });

        submissionsTable.setItems(submissions);

        // Selection listener
        submissionsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            if (newSelection != null) {
                showDetails(newSelection);
                deleteButton.setDisable(false);
            } else {
                hideDetails();
                deleteButton.setDisable(true);
            }
        });

        // Hide detail pane initially and disable delete button
        hideDetails();
        deleteButton.setDisable(true);

        // Load data
        refreshList();
    }

    public void refreshList() {
        submissions.clear();
        submissions.addAll(repository.getAll());

        if (submissions.isEmpty()) {
            statusLabel.setText("Žádná uložená podání");
        } else {
            statusLabel.setText(submissions.size() + " podání");
        }
    }

    private void showDetails(SavedSubmission submission) {
        detailPane.setVisible(true);
        detailPane.setManaged(true);

        detailNameLabel.setText(submission.getName());
        detailPeriodLabel.setText(submission.getPeriodDisplay());
        detailInvoiceLabel.setText(String.format("%,.2f Kč", submission.getInvoiceAmount()));
        detailTaxBaseLabel.setText(String.format("%,.2f Kč", submission.getTaxBase()));
        detailVatLabel.setText(submission.getVatDisplay());

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
        detailCreatedLabel.setText(submission.getCreatedAt().format(formatter));

        dphdp3TextArea.setText(submission.getDphdp3Xml() != null ? submission.getDphdp3Xml() : "");
        dphkh1TextArea.setText(submission.getDphkh1Xml() != null ? submission.getDphkh1Xml() : "");
    }

    private void hideDetails() {
        detailPane.setVisible(false);
        detailPane.setManaged(false);
    }

    @FXML
    private void onExportDphdp3() {
        SavedSubmission selected = submissionsTable.getSelectionModel().getSelectedItem();
        if (selected == null || selected.getDphdp3Xml() == null) return;

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Uložit DPHDP3");
        chooser.setInitialFileName(String.format("dphdp3-%d-%dm.xml", selected.getYear(), selected.getMonth()));
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("XML soubory", "*.xml"));

        Stage stage = (Stage) submissionsTable.getScene().getWindow();
        File file = chooser.showSaveDialog(stage);

        if (file != null) {
            try {
                Files.writeString(file.toPath(), selected.getDphdp3Xml());
                statusLabel.setText("DPHDP3 exportován: " + file.getName());
            } catch (IOException e) {
                statusLabel.setText("Chyba při exportu: " + e.getMessage());
            }
        }
    }

    @FXML
    private void onExportDphkh1() {
        SavedSubmission selected = submissionsTable.getSelectionModel().getSelectedItem();
        if (selected == null || selected.getDphkh1Xml() == null) return;

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Uložit DPHKH1");
        chooser.setInitialFileName(String.format("dphkh1-%d-%dm.xml", selected.getYear(), selected.getMonth()));
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("XML soubory", "*.xml"));

        Stage stage = (Stage) submissionsTable.getScene().getWindow();
        File file = chooser.showSaveDialog(stage);

        if (file != null) {
            try {
                Files.writeString(file.toPath(), selected.getDphkh1Xml());
                statusLabel.setText("DPHKH1 exportován: " + file.getName());
            } catch (IOException e) {
                statusLabel.setText("Chyba při exportu: " + e.getMessage());
            }
        }
    }

    @FXML
    private void onDelete() {
        SavedSubmission selected = submissionsTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Smazat podání");
        confirm.setHeaderText("Opravdu chcete smazat podání \"" + selected.getName() + "\"?");
        confirm.setContentText("Tato akce je nevratná.");

        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                repository.delete(selected.getId());
                refreshList();
                hideDetails();
                deleteButton.setDisable(true);
                statusLabel.setText("Podání smazáno");
            }
        });
    }

    @FXML
    private void onRefresh() {
        refreshList();
    }
}
