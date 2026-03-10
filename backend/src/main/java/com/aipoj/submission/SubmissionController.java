package com.aipoj.submission;

import com.aipoj.common.response.ApiResponse;
import com.aipoj.submission.dto.SubmitRequest;
import com.aipoj.submission.dto.SubmissionResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/submissions")
@RequiredArgsConstructor
public class SubmissionController {

    private final SubmissionService submissionService;

    @PostMapping
    public ResponseEntity<ApiResponse<SubmissionResponse>> submit(
            @Valid @RequestBody SubmitRequest request,
            Authentication auth) {
        Long userId = (Long) auth.getDetails();
        SubmissionResponse response = submissionService.submit(request, userId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Submission received", response));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<SubmissionResponse>> getSubmission(
            @PathVariable Long id,
            Authentication auth) {
        Long userId = (Long) auth.getDetails();
        return ResponseEntity.ok(ApiResponse.ok(submissionService.getSubmission(id, userId)));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<Page<SubmissionResponse>>> getMySubmissions(
            Authentication auth,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {
        Long userId = (Long) auth.getDetails();
        PageRequest pageable = PageRequest.of(page, size, Sort.by("submittedAt").descending());
        return ResponseEntity.ok(ApiResponse.ok(submissionService.getMySubmissions(userId, pageable)));
    }

    @GetMapping("/problem/{problemId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Page<SubmissionResponse>>> getProblemSubmissions(
            @PathVariable Long problemId,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("submittedAt").descending());
        return ResponseEntity.ok(ApiResponse.ok(
                submissionService.getProblemSubmissions(problemId, pageable)));
    }
}

