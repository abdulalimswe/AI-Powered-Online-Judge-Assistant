package com.aipoj.execution;

/**
 * All possible verdicts from the code execution engine.
 */
public enum Verdict {
    PENDING,
    ACCEPTED,
    WRONG_ANSWER,
    TIME_LIMIT_EXCEEDED,
    MEMORY_LIMIT_EXCEEDED,
    COMPILATION_ERROR,
    RUNTIME_ERROR
}

