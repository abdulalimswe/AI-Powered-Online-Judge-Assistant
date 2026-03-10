package com.aipoj.ai.dto;

import lombok.Data;
import java.util.List;

@Data
public class PlagiarismRequest {
    private String       submissionCode;
    private Long         submissionId;
    private List<String> corpusCodes;
    private List<Long>   corpusIds;
}

