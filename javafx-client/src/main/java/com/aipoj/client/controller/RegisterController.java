package com.aipoj.client.controller;

import com.aipoj.client.service.AuthService;
import com.aipoj.client.service.SceneManager;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;

/**
 * Register screen controller.
 */
public class RegisterController {

    @FXML private TextField     usernameField;
    @FXML private TextField     emailField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private Button        registerButton;
    @FXML private Label         errorLabel;
    @FXML private Hyperlink     loginLink;

    private final AuthService authService = new AuthService();

    @FXML
    public void initialize() {
        errorLabel.setVisible(false);
        registerButton.setOnAction(e -> handleRegister());
        loginLink.setOnAction(e -> SceneManager.navigate("Login"));
    }

    private void handleRegister() {
        String username = usernameField.getText().trim();
        String email    = emailField.getText().trim();
        String password = passwordField.getText();
        String confirm  = confirmPasswordField.getText();

        if (username.isEmpty() || email.isEmpty() || password.isEmpty()) {
            showError("All fields are required.");
            return;
        }
        if (!password.equals(confirm)) {
            showError("Passwords do not match.");
            return;
        }
        if (password.length() < 8) {
            showError("Password must be at least 8 characters.");
            return;
        }

        registerButton.setDisable(true);
        errorLabel.setVisible(false);

        new Thread(() -> {
            try {
                JsonNode data = authService.register(username, email, password);
                SessionHolder.currentUsername = data.path("username").asText();
                SessionHolder.currentRole     = data.path("role").asText("USER");
                Platform.runLater(() -> SceneManager.navigate("ProblemList"));
            } catch (Exception ex) {
                Platform.runLater(() -> {
                    showError(ex.getMessage());
                    registerButton.setDisable(false);
                });
            }
        }).start();
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
    }
}

