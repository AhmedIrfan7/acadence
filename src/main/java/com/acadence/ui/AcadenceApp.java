package com.acadence.ui;

import java.io.IOException;
import java.util.Locale;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

public class AcadenceApp extends Application {

    private static AcadenceApp current;
    private Stage stage;

    @Override
    public void start(Stage stage) {
        current = this;
        this.stage = stage;
        Locale.setDefault(Locale.UK);
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> Platform.runLater(() -> {
            error.printStackTrace();
            Alert alert = new Alert(Alert.AlertType.ERROR, "Something went wrong: " + error.getMessage());
            alert.setHeaderText(null);
            alert.showAndWait();
        }));
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        openWindow("LoginScreen.fxml");
        stage.show();
    }

    public void openWindow(String fxml) {
        try {
            FXMLLoader loader = new FXMLLoader(AcadenceApp.class.getResource(fxml));
            Parent root = loader.load();
            BaseScreen screen = loader.getController();
            Scene scene = new Scene(root);
            scene.getStylesheets().add(AcadenceApp.class.getResource("acadence.css").toExternalForm());
            stage.setScene(scene);
            stage.setTitle("Acadence - " + screen.getTitle());
            stage.sizeToScene();
            stage.centerOnScreen();
        } catch (IOException e) {
            throw new IllegalStateException("Could not open " + fxml + ": " + e.getMessage(), e);
        }
    }

    public static AcadenceApp getCurrent() {
        return current;
    }

    public Stage getStage() {
        return stage;
    }
}
