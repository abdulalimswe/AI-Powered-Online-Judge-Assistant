package com.aipoj.ai;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "ai_analysis")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AiAnalysis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "submission_id", nullable = false, unique = true)
    private Long submissionId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    @Builder.Default
    private Status status = Status.PENDING;

    // ─── Code quality metrics ──────────────────────────────
    @Column(name = "bug_risk_probability", precision = 5, scale = 4)
    private BigDecimal bugRiskProbability;

    @Column(name = "code_quality_score", precision = 5, scale = 2)
    private BigDecimal codeQualityScore;

    @Column(name = "complexity_score", precision = 5, scale = 2)
    private BigDecimal complexityScore;

    // ─── Code structure features ───────────────────────────
    @Column(name = "lines_of_code")
    private Integer linesOfCode;

    @Column(name = "cyclomatic_complexity")
    private Integer cyclomaticComplexity;

    @Column(name = "nesting_depth")
    private Integer nestingDepth;

    @Column(name = "loop_count")
    private Integer loopCount;

    @Column(name = "condition_count")
    private Integer conditionCount;

    @Column(name = "function_count")
    private Integer functionCount;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "feature_vector_json", columnDefinition = "JSON")
    private String featureVectorJson;

    // ─── Plagiarism ────────────────────────────────────────
    @Column(name = "plagiarism_score", precision = 5, scale = 4)
    private BigDecimal plagiarismScore;

    @Column(name = "most_similar_submission_id")
    private Long mostSimilarSubmissionId;

    @Column(name = "is_plagiarism_flagged")
    @Builder.Default
    private boolean isPlagiarismFlagged = false;

    // ─── Difficulty prediction ─────────────────────────────
    @Column(name = "predicted_difficulty", length = 10)
    private String predictedDifficulty;

    @Column(name = "difficulty_confidence", precision = 5, scale = 4)
    private BigDecimal difficultyConfidence;

    // ─── Smart hints ───────────────────────────────────────
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "hints_json", columnDefinition = "JSON")
    private String hintsJson;

    @Column(name = "analyzed_at")
    private Instant analyzedAt;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    public enum Status {
        PENDING, COMPLETE, FAILED
    }
}

