package com.aipoj.client.controller;

import com.aipoj.client.service.AuthService;
import com.aipoj.client.service.SceneManager;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;

/**
 * Login screen controller.
 * Handles login and navigation to the Register screen.
 */
public class LoginController {

    @FXML private TextField     usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Button        loginButton;
    @FXML private Label         errorLabel;
    @FXML private Hyperlink     registerLink;

    private final AuthService authService = new AuthService();

    @FXML
    public void initialize() {
        errorLabel.setVisible(false);
        loginButton.setOnAction(e -> handleLogin());
        registerLink.setOnAction(e -> SceneManager.navigate("Register"));
        // Allow Enter key to submit
        passwordField.setOnAction(e -> handleLogin());
    }

    private void handleLogin() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            showError("Please enter username and password.");
            return;
        }

        loginButton.setDisable(true);
        errorLabel.setVisible(false);

        // Perform HTTP call off the FX thread
        new Thread(() -> {
            try {
                JsonNode data = authService.login(username, password);
                String role   = data.path("role").asText("USER");
                Platform.runLater(() -> {
                    if ("ADMIN".equals(role)) {
                        SceneManager.navigate("AdminPanel");
                    } else {
                        SceneManager.navigate("ProblemList");
                    }
                });
            } catch (Exception ex) {
                Platform.runLater(() -> {
                    showError(ex.getMessage());
                    loginButton.setDisable(false);
                });
            }
        }).start();
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
    }
}

