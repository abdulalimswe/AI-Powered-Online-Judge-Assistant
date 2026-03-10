package com.aipoj.execution;

import lombok.Builder;
import lombok.Data;

/**
 * Result of running one test case inside the sandbox.
 */
@Data
@Builder
public class ExecutionResult {
    private Verdict verdict;
    private String  actualOutput;
    private String  errorMessage;
    private int     runtimeMs;
    private int     memoryKb;
}

