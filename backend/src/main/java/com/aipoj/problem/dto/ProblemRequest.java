package com.aipoj.problem.dto;

import com.aipoj.problem.Problem;
import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class ProblemRequest {

    @NotBlank(message = "Title is required")
    @Size(max = 255)
    private String title;

    @NotBlank(message = "Description is required")
    private String description;

    @NotNull(message = "Difficulty is required")
    private Problem.Difficulty difficultyLabel;

    @Min(value = 500,  message = "Time limit must be at least 500ms")
    @Max(value = 10000, message = "Time limit must be at most 10000ms")
    private int timeLimitMs = 2000;

    @Min(value = 32,  message = "Memory limit must be at least 32MB")
    @Max(value = 512, message = "Memory limit must be at most 512MB")
    private int memoryLimitMb = 256;

    @Size(max = 500)
    private String tags;
}

