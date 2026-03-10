package com.aipoj.submission.dto;

import com.aipoj.submission.Submission;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SubmitRequest {

    @NotNull(message = "Problem ID is required")
    private Long problemId;

    @NotNull(message = "Language is required")
    private Submission.Language language;

    @NotBlank(message = "Source code is required")
    private String sourceCode;
}

