package com.aipoj.ai.dto;

import lombok.Data;
import java.util.List;

@Data
public class HintResponse {
    private List<String> hints;
    private String       conceptualApproach;
    private String       similarPatternDetected;
}

