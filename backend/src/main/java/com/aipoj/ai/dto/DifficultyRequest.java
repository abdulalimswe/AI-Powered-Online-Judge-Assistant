package com.aipoj.ai.dto;

import lombok.Data;
import java.util.List;

@Data
public class DifficultyRequest {
    private double avgRuntimeMs;
    private double acceptanceRate;
    private double avgLinesOfCode;
    private double avgNestingDepth;
    private double avgCyclomaticComplexity;
    private double avgLoopCount;
    private long   totalSubmissions;
}

