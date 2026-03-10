package com.aipoj.ai.dto;

import lombok.Data;

@Data
public class PlagiarismResponse {
    private double  similarityScore;
    private Long    mostSimilarSubmissionId;
    private boolean isFlagged;
}

