package com.ronko.dph;

import com.ronko.dph.service.FinancialOfficeManager;
import com.ronko.dph.service.SchemaManager;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class DphApplication extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        // Initialize XSD schemas in background at application startup
        SchemaManager.getInstance().initializeSchemasAsync();

        // Initialize financial office registry from MF ČR
        FinancialOfficeManager.getInstance().initializeRegistryAsync();

        FXMLLoader fxmlLoader = new FXMLLoader(DphApplication.class.getResource("main-view.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), 900, 700);
        stage.setTitle("DPH Podání");
        stage.setScene(scene);
        stage.setMinWidth(800);
        stage.setMinHeight(600);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
