package com.ronko.dph.controller;

import com.ronko.dph.DphApplication;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.HBox;

import java.io.IOException;

public class MainController {

    @FXML private StackPane contentArea;
    @FXML private Button submissionButton;
    @FXML private Button historyButton;
    @FXML private Button settingsButton;
    @FXML private HBox navigationPane;

    private Node submissionView;
    private Node historyView;
    private Node settingsView;

    private HistoryController historyController;

    @FXML
    public void initialize() {
        // Load views
        try {
            submissionView = loadView("submission-view.fxml");

            FXMLLoader historyLoader = new FXMLLoader(DphApplication.class.getResource("history-view.fxml"));
            historyView = historyLoader.load();
            historyController = historyLoader.getController();

            settingsView = loadView("settings-view.fxml");
        } catch (IOException e) {
            e.printStackTrace();
        }

        // Show submission view by default
        showSubmission();
    }

    private Node loadView(String fxmlFile) throws IOException {
        FXMLLoader loader = new FXMLLoader(DphApplication.class.getResource(fxmlFile));
        return loader.load();
    }

    @FXML
    private void showSubmission() {
        contentArea.getChildren().clear();
        if (submissionView != null) {
            contentArea.getChildren().add(submissionView);
        }
        updateButtonStyles(submissionButton);
    }

    @FXML
    private void showHistory() {
        contentArea.getChildren().clear();
        if (historyView != null) {
            contentArea.getChildren().add(historyView);
            // Refresh the list when showing history
            if (historyController != null) {
                historyController.refreshList();
            }
        }
        updateButtonStyles(historyButton);
    }

    @FXML
    private void showSettings() {
        contentArea.getChildren().clear();
        if (settingsView != null) {
            contentArea.getChildren().add(settingsView);
        }
        updateButtonStyles(settingsButton);
    }

    private void updateButtonStyles(Button activeButton) {
        String normalStyle = "-fx-background-color: transparent; -fx-text-fill: #333; -fx-font-size: 14px; -fx-padding: 10 20; -fx-cursor: hand;";
        String activeStyle = "-fx-background-color: #1976d2; -fx-text-fill: white; -fx-font-size: 14px; -fx-padding: 10 20; -fx-cursor: hand;";

        submissionButton.setStyle(normalStyle);
        historyButton.setStyle(normalStyle);
        settingsButton.setStyle(normalStyle);

        if (activeButton != null) {
            activeButton.setStyle(activeStyle);
        }
    }
}
