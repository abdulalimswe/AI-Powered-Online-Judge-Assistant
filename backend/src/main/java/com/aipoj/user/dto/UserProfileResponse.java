package com.aipoj.user.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class UserProfileResponse {
    private Long id;
    private String username;
    private String email;
    private String role;
    private Instant createdAt;
    // Stats
    private int totalSubmissions;
    private int solvedProblems;
    private int acceptedSubmissions;
}

