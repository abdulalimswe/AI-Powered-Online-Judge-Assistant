package com.aipoj.ai.dto;

import lombok.Data;

/** Request sent to Python /analyze endpoint */
@Data
public class AnalyzeRequest {
    private String sourceCode;
    private String language;
}
