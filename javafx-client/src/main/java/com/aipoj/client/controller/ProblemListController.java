package com.aipoj.client.controller;

import com.aipoj.client.service.ApiClient;
import com.aipoj.client.service.SceneManager;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.MouseEvent;

/**
 * Problem List screen — shows paginated list of problems.
 * Double-click a row to open the Problem Detail/Code Editor.
 */
public class ProblemListController {

    @FXML private TableView<ProblemRow>              problemTable;
    @FXML private TableColumn<ProblemRow, String>    colTitle;
    @FXML private TableColumn<ProblemRow, String>    colDifficulty;
    @FXML private TableColumn<ProblemRow, String>    colAcceptanceRate;
    @FXML private TableColumn<ProblemRow, String>    colTags;
    @FXML private TextField                          searchField;
    @FXML private ComboBox<String>                   difficultyFilter;
    @FXML private Button                             prevBtn;
    @FXML private Button                             nextBtn;
    @FXML private Label                              pageLabel;

    private final ApiClient api = ApiClient.getInstance();

    private int  currentPage = 0;
    private int  totalPages  = 1;
    private Long selectedProblemId;

    @FXML
    public void initialize() {
        colTitle.setCellValueFactory(new PropertyValueFactory<>("title"));
        colDifficulty.setCellValueFactory(new PropertyValueFactory<>("difficulty"));
        colAcceptanceRate.setCellValueFactory(new PropertyValueFactory<>("acceptanceRate"));
        colTags.setCellValueFactory(new PropertyValueFactory<>("tags"));

        // Colour-code difficulty column
        colDifficulty.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                if (!empty) {
                    getStyleClass().removeAll("easy", "medium", "hard");
                    if (item != null) getStyleClass().add(item.toLowerCase());
                }
            }
        });

        difficultyFilter.setItems(FXCollections.observableArrayList("ALL", "EASY", "MEDIUM", "HARD"));
        difficultyFilter.setValue("ALL");
        difficultyFilter.setOnAction(e -> { currentPage = 0; loadProblems(); });
        searchField.setOnAction(e -> { currentPage = 0; loadProblems(); });
        prevBtn.setOnAction(e -> { if (currentPage > 0) { currentPage--; loadProblems(); } });
        nextBtn.setOnAction(e -> { if (currentPage < totalPages - 1) { currentPage++; loadProblems(); } });

        // Double-click row to open problem
        problemTable.setOnMouseClicked((MouseEvent event) -> {
            if (event.getClickCount() == 2) {
                ProblemRow row = problemTable.getSelectionModel().getSelectedItem();
                if (row != null) openProblem(row.getId());
            }
        });

        loadProblems();
    }

    private void loadProblems() {
        String difficulty = difficultyFilter.getValue();
        String search     = searchField.getText().trim();
        String query = "/api/problems?page=" + currentPage + "&size=20";
        if (!"ALL".equals(difficulty))   query += "&difficulty=" + difficulty;
        if (!search.isEmpty())            query += "&search=" + search;
        final String finalQuery = query;

        new Thread(() -> {
            try {
                JsonNode response = api.get(finalQuery);
                JsonNode content  = response.path("content");
                totalPages        = response.path("totalPages").asInt(1);
                ObservableList<ProblemRow> rows = FXCollections.observableArrayList();
                for (JsonNode item : content) {
                    rows.add(new ProblemRow(
                            item.path("id").asLong(),
                            item.path("title").asText(),
                            item.path("difficultyLabel").asText(),
                            String.format("%.1f%%", item.path("acceptanceRate").asDouble()),
                            item.path("tags").asText("")
                    ));
                }
                Platform.runLater(() -> {
                    problemTable.setItems(rows);
                    pageLabel.setText("Page " + (currentPage + 1) + " / " + totalPages);
                    prevBtn.setDisable(currentPage == 0);
                    nextBtn.setDisable(currentPage >= totalPages - 1);
                });
            } catch (Exception e) {
                Platform.runLater(() ->
                        new Alert(Alert.AlertType.ERROR, "Failed to load problems: " + e.getMessage()).show());
            }
        }).start();
    }

    private void openProblem(Long problemId) {
        // Store problem ID in a simple session holder, then navigate
        SessionHolder.currentProblemId = problemId;
        SceneManager.navigate("CodeEditor");
    }

    // ── Inner row model ───────────────────────────────────────────

    public static class ProblemRow {
        private final Long   id;
        private final String title;
        private final String difficulty;
        private final String acceptanceRate;
        private final String tags;

        public ProblemRow(Long id, String title, String difficulty, String acceptanceRate, String tags) {
            this.id = id; this.title = title; this.difficulty = difficulty;
            this.acceptanceRate = acceptanceRate; this.tags = tags;
        }
        public Long   getId()             { return id; }
        public String getTitle()          { return title; }
        public String getDifficulty()     { return difficulty; }
        public String getAcceptanceRate() { return acceptanceRate; }
        public String getTags()           { return tags; }
    }
}

