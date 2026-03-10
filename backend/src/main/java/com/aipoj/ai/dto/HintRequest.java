package com.aipoj.ai.dto;

import lombok.Data;
import java.util.List;

@Data
public class HintRequest {
    private String       failedCode;
    private String       language;
    private List<String> acceptedSolutions;   // similar accepted codes for same problem
    private int          failedAttempts;
}

