package com.ronko.dph.controller;

import com.ronko.dph.model.Odberatel;
import com.ronko.dph.service.OdberatelRepository;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.util.function.Consumer;

/**
 * Controller for the Odberatel management dialog.
 * Supports add, edit (inline via table selection) and delete.
 */
public class OdberatelManagerController {

    @FXML private TableView<Odberatel> table;
    @FXML private TableColumn<Odberatel, String> nameColumn;
    @FXML private TableColumn<Odberatel, String> dicColumn;

    @FXML private TextField nameField;
    @FXML private TextField dicField;
    @FXML private Button saveBtn;
    @FXML private Button deleteBtn;
    @FXML private Button clearBtn;
    @FXML private Label statusLabel;

    private final OdberatelRepository repository = OdberatelRepository.getInstance();
    private final ObservableList<Odberatel> items = FXCollections.observableArrayList();

    /** Called after dialog closes so the caller can refresh its ComboBox. */
    private Consumer<Void> onCloseCallback;

    /** Currently edited record (null = new). */
    private Odberatel editing;

    public void setOnCloseCallback(Consumer<Void> callback) {
        this.onCloseCallback = callback;
    }

    @FXML
    public void initialize() {
        nameColumn.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getName()));
        dicColumn.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDic()));

        table.setItems(items);
        refresh();

        table.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
            if (selected != null) {
                editing = selected;
                nameField.setText(selected.getName());
                dicField.setText(selected.getDic());
                deleteBtn.setDisable(false);
                saveBtn.setText("Uložit změny");
            }
        });

        deleteBtn.setDisable(true);
    }

    @FXML
    private void onSave() {
        var name = nameField.getText().trim();
        var dic = dicField.getText().trim();

        if (name.isEmpty() || dic.isEmpty()) {
            setStatus("Vyplňte jméno i DIČ.", true);
            return;
        }

        if (editing == null) {
            // New record
            repository.save(new Odberatel(name, dic));
            setStatus("Odběratel přidán.", false);
        } else {
            // Update existing
            editing.setName(name);
            editing.setDic(dic);
            repository.save(editing);
            setStatus("Odběratel uložen.", false);
        }

        clearForm();
        refresh();
    }

    @FXML
    private void onDelete() {
        var selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        var alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Smazat odběratele \"" + selected.getName() + "\"?",
                ButtonType.YES, ButtonType.NO);
        alert.setTitle("Potvrdit smazání");
        alert.setHeaderText(null);
        alert.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                repository.delete(selected.getId());
                clearForm();
                refresh();
                setStatus("Odběratel smazán.", false);
            }
        });
    }

    @FXML
    private void onClear() {
        clearForm();
    }

    @FXML
    private void onClose() {
        if (onCloseCallback != null) {
            onCloseCallback.accept(null);
        }
        ((Stage) table.getScene().getWindow()).close();
    }

    private void refresh() {
        items.setAll(repository.getAll());
    }

    private void clearForm() {
        editing = null;
        nameField.clear();
        dicField.clear();
        deleteBtn.setDisable(true);
        saveBtn.setText("Přidat");
        table.getSelectionModel().clearSelection();
    }

    private void setStatus(String msg, boolean error) {
        statusLabel.setText(msg);
        statusLabel.setStyle(error ? "-fx-text-fill: #d32f2f;" : "-fx-text-fill: #388e3c;");
    }
}
