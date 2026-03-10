package com.aipoj.problem.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class TestCaseDto {
    private Long id;
    private String input;
    private String expectedOutput;
    private boolean isSample;
    private int ordinal;
}

