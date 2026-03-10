package com.aipoj.problem.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;

@Data
@Builder
public class ProblemResponse {
    private Long id;
    private String title;
    private String description;
    private String difficultyLabel;
    private String predictedDifficulty;
    private int timeLimitMs;
    private int memoryLimitMb;
    private String tags;
    private String createdByUsername;
    private long totalSubmissions;
    private long acceptedSubmissions;
    private double acceptanceRate;
    private List<TestCaseDto> sampleTestCases;
    private Instant createdAt;
}

