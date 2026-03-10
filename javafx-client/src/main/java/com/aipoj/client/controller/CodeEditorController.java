package com.aipoj.client.controller;

import com.aipoj.client.service.ApiClient;
import com.aipoj.client.service.SceneManager;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.util.Map;

/**
 * Code Editor screen.
 *
 * Shows problem details (title, description, sample test cases) on the left,
 * and a code TextArea editor on the right.
 * Submits code and navigates to SubmissionResult screen.
 */
public class CodeEditorController {

    @FXML private Label         problemTitleLabel;
    @FXML private TextArea      descriptionArea;
    @FXML private TextArea      sampleInputArea;
    @FXML private TextArea      sampleOutputArea;
    @FXML private TextArea      codeEditor;
    @FXML private ComboBox<String> languageSelector;
    @FXML private Button        submitButton;
    @FXML private Button        backButton;
    @FXML private Label         timeLimitLabel;
    @FXML private Label         memoryLimitLabel;
    @FXML private Label         difficultyLabel;
    @FXML private ProgressIndicator spinner;

    private final ApiClient api = ApiClient.getInstance();

    @FXML
    public void initialize() {
        languageSelector.setItems(FXCollections.observableArrayList("JAVA", "PYTHON", "CPP"));
        languageSelector.setValue("JAVA");

        submitButton.setOnAction(e -> handleSubmit());
        backButton.setOnAction(e -> SceneManager.navigate("ProblemList"));
        spinner.setVisible(false);

        loadProblem();
    }

    private void loadProblem() {
        Long problemId = SessionHolder.currentProblemId;
        if (problemId == null) { SceneManager.navigate("ProblemList"); return; }

        new Thread(() -> {
            try {
                JsonNode problem = api.get("/api/problems/" + problemId);
                Platform.runLater(() -> {
                    problemTitleLabel.setText(problem.path("title").asText());
                    descriptionArea.setText(problem.path("description").asText());
                    timeLimitLabel.setText("Time: " + problem.path("timeLimitMs").asInt() + " ms");
                    memoryLimitLabel.setText("Memory: " + problem.path("memoryLimitMb").asInt() + " MB");
                    difficultyLabel.setText(problem.path("difficultyLabel").asText());

                    JsonNode samples = problem.path("sampleTestCases");
                    if (samples.isArray() && samples.size() > 0) {
                        sampleInputArea.setText(samples.get(0).path("input").asText());
                        sampleOutputArea.setText(samples.get(0).path("expectedOutput").asText());
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() ->
                        new Alert(Alert.AlertType.ERROR, "Failed to load problem: " + e.getMessage()).show());
            }
        }).start();
    }

    private void handleSubmit() {
        String code     = codeEditor.getText().trim();
        String language = languageSelector.getValue();

        if (code.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Please write some code before submitting.").show();
            return;
        }

        submitButton.setDisable(true);
        spinner.setVisible(true);

        Map<String, Object> body = Map.of(
                "problemId",  SessionHolder.currentProblemId,
                "language",   language,
                "sourceCode", code
        );

        new Thread(() -> {
            try {
                JsonNode result = api.post("/api/submissions", body);
                Long submissionId = result.path("id").asLong();
                SessionHolder.currentSubmissionId = submissionId;
                Platform.runLater(() -> SceneManager.navigate("SubmissionResult"));
            } catch (Exception e) {
                Platform.runLater(() -> {
                    new Alert(Alert.AlertType.ERROR, "Submission failed: " + e.getMessage()).show();
                    submitButton.setDisable(false);
                    spinner.setVisible(false);
                });
            }
        }).start();
    }
}

