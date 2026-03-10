package com.aipoj.client.service;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Centralized scene/screen navigation manager.
 */
public class SceneManager {

    private static Stage primaryStage;

    public static void init(Stage stage) {
        primaryStage = stage;
    }

    public static void navigate(String fxmlFile) {
        navigate(primaryStage, fxmlFile);
    }

    public static void navigate(Stage stage, String fxmlFile) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    SceneManager.class.getResource("/fxml/" + fxmlFile + ".fxml"));
            Parent root  = loader.load();
            Scene  scene = stage.getScene();
            if (scene == null) {
                scene = new Scene(root, 1024, 700);
                scene.getStylesheets().add(
                        SceneManager.class.getResource("/css/dark-theme.css").toExternalForm());
                stage.setScene(scene);
            } else {
                scene.setRoot(root);
            }
            stage.show();
        } catch (IOException e) {
            throw new RuntimeException("Failed to load FXML: " + fxmlFile, e);
        }
    }
}

