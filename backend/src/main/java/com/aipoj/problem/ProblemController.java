package com.aipoj.problem;

import com.aipoj.common.response.ApiResponse;
import com.aipoj.problem.dto.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/problems")
@RequiredArgsConstructor
public class ProblemController {

    private final ProblemService problemService;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<ProblemResponse>>> listProblems(
            @RequestParam(required = false) Problem.Difficulty difficulty,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {

        PageRequest pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(ApiResponse.ok(problemService.listProblems(difficulty, search, pageable)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ProblemResponse>> getProblem(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(problemService.getProblem(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ProblemResponse>> createProblem(
            @Valid @RequestBody ProblemRequest request,
            Authentication auth) {
        Long adminId = (Long) auth.getDetails();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Problem created", problemService.createProblem(request, adminId)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ProblemResponse>> updateProblem(
            @PathVariable Long id,
            @Valid @RequestBody ProblemRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Problem updated", problemService.updateProblem(id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteProblem(@PathVariable Long id) {
        problemService.deleteProblem(id);
        return ResponseEntity.ok(ApiResponse.ok("Problem deleted", null));
    }

    @PostMapping("/{id}/testcases")
    public ResponseEntity<ApiResponse<List<TestCaseDto>>> addTestCases(
            @PathVariable Long id,
            @RequestBody List<TestCaseDto> testCases) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Test cases added", problemService.addTestCases(id, testCases)));
    }
}

