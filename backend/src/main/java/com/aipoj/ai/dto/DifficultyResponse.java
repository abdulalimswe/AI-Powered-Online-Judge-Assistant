package com.aipoj.ai.dto;

import lombok.Data;

@Data
public class DifficultyResponse {
    private String predictedDifficulty;   // EASY | MEDIUM | HARD
    private double confidence;
}

