package com.aipoj.client.controller;

import com.aipoj.client.service.ApiClient;
import com.aipoj.client.service.SceneManager;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * Submission Result screen.
 *
 * Displays:
 *   - Verdict (colour-coded: green=AC, red=WA/TLE, orange=CE)
 *   - Runtime and memory usage
 *   - AI Feedback Panel:
 *       • Bug risk probability
 *       • Code quality score
 *       • Cyclomatic complexity
 *       • Plagiarism score
 *       • Difficulty prediction
 *       • Smart hints (if available)
 *
 * Polls GET /api/ai/analysis/{id} until status=COMPLETE or FAILED.
 */
public class SubmissionResultController {

    @FXML private Label  verdictLabel;
    @FXML private Label  runtimeLabel;
    @FXML private Label  memoryLabel;
    @FXML private Label  testCasesLabel;
    @FXML private Label  errorLabel;

    // AI panel
    @FXML private VBox   aiPanel;
    @FXML private Label  aiStatusLabel;
    @FXML private Label  bugRiskLabel;
    @FXML private Label  qualityLabel;
    @FXML private Label  complexityLabel;
    @FXML private Label  plagiarismLabel;
    @FXML private Label  difficultyLabel;
    @FXML private VBox   hintsBox;

    @FXML private Button backButton;
    @FXML private Button tryAgainButton;

    private final ApiClient              api      = ApiClient.getInstance();
    private       ScheduledExecutorService poller;

    @FXML
    public void initialize() {
        backButton.setOnAction(e    -> { stopPolling(); SceneManager.navigate("ProblemList"); });
        tryAgainButton.setOnAction(e -> { stopPolling(); SceneManager.navigate("CodeEditor"); });

        Long submissionId = SessionHolder.currentSubmissionId;
        if (submissionId == null) { SceneManager.navigate("ProblemList"); return; }

        loadSubmission(submissionId);
        startPollingAiAnalysis(submissionId);
    }

    private void loadSubmission(Long id) {
        new Thread(() -> {
            try {
                JsonNode s = api.get("/api/submissions/" + id);
                Platform.runLater(() -> {
                    String verdict = s.path("verdict").asText();
                    verdictLabel.setText(verdict);
                    verdictLabel.setTextFill(verdictColor(verdict));

                    int runtime = s.path("runtimeMs").asInt(-1);
                    runtimeLabel.setText(runtime < 0 ? "—" : runtime + " ms");
                    int memory  = s.path("memoryKb").asInt(-1);
                    memoryLabel.setText(memory  < 0 ? "—" : memory  + " KB");
                    testCasesLabel.setText(
                            s.path("testCasePassed").asInt() + " / " + s.path("testCaseTotal").asInt());
                    String error = s.path("errorMessage").asText("");
                    errorLabel.setText(error);
                    errorLabel.setVisible(!error.isEmpty());
                });
            } catch (Exception e) {
                Platform.runLater(() -> verdictLabel.setText("Error: " + e.getMessage()));
            }
        }).start();
    }

    private void startPollingAiAnalysis(Long submissionId) {
        poller = Executors.newSingleThreadScheduledExecutor();
        ScheduledFuture<?>[] futureHolder = new ScheduledFuture<?>[1];
        futureHolder[0] = poller.scheduleAtFixedRate(() -> {
            try {
                JsonNode analysis = api.get("/api/ai/analysis/" + submissionId);
                String status = analysis.path("status").asText("PENDING");
                Platform.runLater(() -> updateAiPanel(analysis, status));
                if ("COMPLETE".equals(status) || "FAILED".equals(status)) {
                    futureHolder[0].cancel(false);
                    poller.shutdown();
                }
            } catch (Exception e) {
                Platform.runLater(() -> aiStatusLabel.setText("AI analysis unavailable"));
            }
        }, 2, 3, TimeUnit.SECONDS);
    }

    private void updateAiPanel(JsonNode a, String status) {
        aiStatusLabel.setText("AI Analysis: " + status);

        if ("COMPLETE".equals(status)) {
            double bugRisk  = a.path("bugRiskProbability").asDouble(0);
            double quality  = a.path("codeQualityScore").asDouble(0);
            int    cyclo    = a.path("cyclomaticComplexity").asInt(0);
            double plagScore= a.path("plagiarismScore").asDouble(0);
            boolean flagged = a.path("isPlagiarismFlagged").asBoolean(false);
            String  diff    = a.path("predictedDifficulty").asText("—");

            bugRiskLabel.setText(String.format("Bug Risk: %.0f%%", bugRisk * 100));
            bugRiskLabel.setTextFill(bugRisk > 0.6 ? Color.RED : bugRisk > 0.3 ? Color.ORANGE : Color.LIMEGREEN);

            qualityLabel.setText(String.format("Code Quality: %.1f / 100", quality));
            complexityLabel.setText("Cyclomatic Complexity: " + cyclo);
            plagiarismLabel.setText(String.format("Plagiarism Score: %.0f%%%s",
                    plagScore * 100, flagged ? " ⚠ FLAGGED" : ""));
            plagiarismLabel.setTextFill(flagged ? Color.RED : Color.WHITE);
            difficultyLabel.setText("Predicted Difficulty: " + diff);

            // Hints
            hintsBox.getChildren().clear();
            JsonNode hints = a.path("hints");
            if (hints.isArray() && hints.size() > 0) {
                Label header = new Label("💡 Hints:");
                header.setStyle("-fx-font-weight: bold; -fx-text-fill: #FFD700;");
                hintsBox.getChildren().add(header);
                for (JsonNode hint : hints) {
                    Label lbl = new Label("• " + hint.asText());
                    lbl.setWrapText(true);
                    lbl.setStyle("-fx-text-fill: #E0E0E0;");
                    hintsBox.getChildren().add(lbl);
                }
            }
        }
    }

    private void stopPolling() {
        if (poller != null && !poller.isShutdown()) poller.shutdownNow();
    }

    private Color verdictColor(String verdict) {
        return switch (verdict) {
            case "ACCEPTED"             -> Color.LIMEGREEN;
            case "WRONG_ANSWER"         -> Color.TOMATO;
            case "COMPILATION_ERROR"    -> Color.ORANGE;
            case "TIME_LIMIT_EXCEEDED"  -> Color.DEEPSKYBLUE;
            case "MEMORY_LIMIT_EXCEEDED"-> Color.MEDIUMPURPLE;
            case "RUNTIME_ERROR"        -> Color.RED;
            default                     -> Color.WHITE;
        };
    }
}

