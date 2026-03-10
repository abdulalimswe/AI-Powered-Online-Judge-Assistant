package com.aipoj.client.controller;

import com.aipoj.client.service.ApiClient;
import com.aipoj.client.service.AuthService;
import com.aipoj.client.service.SceneManager;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.util.Map;

/**
 * Admin panel — create problems and manage test cases.
 * Only accessible to users with ADMIN role.
 */
public class AdminPanelController {

    // ─── Create problem form ─────────────────────────────────────
    @FXML private TextField     titleField;
    @FXML private TextArea      descriptionArea;
    @FXML private ComboBox<String> difficultyCombo;
    @FXML private TextField     timeLimitField;
    @FXML private TextField     memoryLimitField;
    @FXML private TextField     tagsField;
    @FXML private Button        createProblemBtn;
    @FXML private Label         statusLabel;

    // ─── Add test case form ──────────────────────────────────────
    @FXML private TextField     problemIdField;
    @FXML private TextArea      testInputArea;
    @FXML private TextArea      testOutputArea;
    @FXML private CheckBox      isSampleCheck;
    @FXML private Button        addTestCaseBtn;
    @FXML private Label         testCaseStatusLabel;

    @FXML private Button        logoutButton;

    private final ApiClient api = ApiClient.getInstance();

    @FXML
    public void initialize() {
        difficultyCombo.setItems(FXCollections.observableArrayList("EASY", "MEDIUM", "HARD"));
        difficultyCombo.setValue("MEDIUM");

        createProblemBtn.setOnAction(e -> handleCreateProblem());
        addTestCaseBtn.setOnAction(e -> handleAddTestCase());
        logoutButton.setOnAction(e -> {
            new AuthService().logout();
            SceneManager.navigate("Login");
        });

        statusLabel.setVisible(false);
        testCaseStatusLabel.setVisible(false);
    }

    private void handleCreateProblem() {
        String title  = titleField.getText().trim();
        String desc   = descriptionArea.getText().trim();
        String diff   = difficultyCombo.getValue();

        if (title.isEmpty() || desc.isEmpty()) {
            showStatus(statusLabel, "Title and description are required.", true);
            return;
        }

        int timeLimit = parseOrDefault(timeLimitField.getText(), 2000);
        int memLimit  = parseOrDefault(memoryLimitField.getText(), 256);

        Map<String, Object> body = Map.of(
                "title",           title,
                "description",     desc,
                "difficultyLabel", diff,
                "timeLimitMs",     timeLimit,
                "memoryLimitMb",   memLimit,
                "tags",            tagsField.getText().trim()
        );

        createProblemBtn.setDisable(true);
        new Thread(() -> {
            try {
                JsonNode result = api.post("/api/problems", body);
                Platform.runLater(() -> {
                    showStatus(statusLabel, "Problem created! ID: " + result.path("id").asInt(), false);
                    clearCreateForm();
                    createProblemBtn.setDisable(false);
                });
            } catch (Exception ex) {
                Platform.runLater(() -> {
                    showStatus(statusLabel, "Error: " + ex.getMessage(), true);
                    createProblemBtn.setDisable(false);
                });
            }
        }).start();
    }

    private void handleAddTestCase() {
        String pidText = problemIdField.getText().trim();
        String input   = testInputArea.getText();
        String output  = testOutputArea.getText();

        if (pidText.isEmpty() || input.isEmpty() || output.isEmpty()) {
            showStatus(testCaseStatusLabel, "Problem ID, input, and output are required.", true);
            return;
        }

        long problemId;
        try { problemId = Long.parseLong(pidText); }
        catch (NumberFormatException e) {
            showStatus(testCaseStatusLabel, "Invalid problem ID.", true);
            return;
        }

        var testCase = Map.of(
                "input",          input,
                "expectedOutput", output,
                "isSample",       isSampleCheck.isSelected(),
                "ordinal",        0
        );

        addTestCaseBtn.setDisable(true);
        new Thread(() -> {
            try {
                api.post("/api/problems/" + problemId + "/testcases",
                        new Object[]{testCase});
                Platform.runLater(() -> {
                    showStatus(testCaseStatusLabel, "Test case added successfully.", false);
                    testInputArea.clear();
                    testOutputArea.clear();
                    addTestCaseBtn.setDisable(false);
                });
            } catch (Exception ex) {
                Platform.runLater(() -> {
                    showStatus(testCaseStatusLabel, "Error: " + ex.getMessage(), true);
                    addTestCaseBtn.setDisable(false);
                });
            }
        }).start();
    }

    private void showStatus(Label label, String message, boolean isError) {
        label.setText(message);
        label.setStyle(isError ? "-fx-text-fill: #F38BA8;" : "-fx-text-fill: #A6E3A1;");
        label.setVisible(true);
    }

    private void clearCreateForm() {
        titleField.clear();
        descriptionArea.clear();
        tagsField.clear();
        timeLimitField.clear();
        memoryLimitField.clear();
        difficultyCombo.setValue("MEDIUM");
    }

    private int parseOrDefault(String text, int defaultValue) {
        try { return Integer.parseInt(text.trim()); }
        catch (NumberFormatException e) { return defaultValue; }
    }
}

