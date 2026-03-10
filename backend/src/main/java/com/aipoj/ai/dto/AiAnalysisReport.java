package com.aipoj.ai.dto;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Full AI analysis report returned to the client. */
@Data
@Builder
public class AiAnalysisReport {
    private Long   submissionId;
    private String status;          // PENDING | COMPLETE | FAILED

    // Code quality
    private BigDecimal bugRiskProbability;
    private BigDecimal codeQualityScore;
    private BigDecimal complexityScore;

    // Code structure
    private Integer linesOfCode;
    private Integer cyclomaticComplexity;
    private Integer nestingDepth;
    private Integer loopCount;
    private Integer conditionCount;
    private Integer functionCount;

    // Plagiarism
    private BigDecimal plagiarismScore;
    private Long       mostSimilarSubmissionId;
    private boolean    isPlagiarismFlagged;

    // Difficulty prediction
    private String     predictedDifficulty;
    private BigDecimal difficultyConfidence;

    // Smart hints
    private List<String> hints;

    private Instant analyzedAt;
}

