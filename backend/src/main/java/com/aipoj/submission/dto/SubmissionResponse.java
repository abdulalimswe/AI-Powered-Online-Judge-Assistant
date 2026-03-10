package com.aipoj.submission.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class SubmissionResponse {
    private Long   id;
    private Long   problemId;
    private String problemTitle;
    private String language;
    private String verdict;
    private Integer runtimeMs;
    private Integer memoryKb;
    private int    testCasePassed;
    private int    testCaseTotal;
    private String errorMessage;
    private Instant submittedAt;
    // AI analysis status — may be PENDING initially
    private String aiAnalysisStatus;
}

