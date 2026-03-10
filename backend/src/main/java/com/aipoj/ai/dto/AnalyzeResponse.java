package com.aipoj.ai.dto;

import lombok.Data;
import java.util.List;
import java.util.Map;

/** Response from /analyze */
@Data
public class AnalyzeResponse {
    private double bugRiskProbability;
    private double codeQualityScore;
    private double complexityScore;
    private int    linesOfCode;
    private int    cyclomaticComplexity;
    private int    nestingDepth;
    private int    loopCount;
    private int    conditionCount;
    private int    functionCount;
    private Map<String, Object> featureVector;
}

