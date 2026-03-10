package com.aipoj.problem;

import com.aipoj.common.exception.AppException;
import com.aipoj.problem.dto.*;
import com.aipoj.user.User;
import com.aipoj.user.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProblemService {

    private final ProblemRepository  problemRepository;
    private final TestCaseRepository testCaseRepository;
    private final UserService        userService;

    @Transactional(readOnly = true)
    public Page<ProblemResponse> listProblems(Problem.Difficulty difficulty, String query, Pageable pageable) {
        Page<Problem> page;
        if (query != null && !query.isBlank()) {
            page = problemRepository.searchByTitleOrTags(query, pageable);
        } else if (difficulty != null) {
            page = problemRepository.findAllByIsActiveTrueAndDifficultyLabel(difficulty, pageable);
        } else {
            page = problemRepository.findAllByIsActiveTrue(pageable);
        }
        return page.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public ProblemResponse getProblem(Long id) {
        Problem problem = findById(id);
        return toResponseWithSamples(problem);
    }

    @Transactional
    public ProblemResponse createProblem(ProblemRequest request, Long adminId) {
        User admin = userService.findById(adminId);
        Problem problem = Problem.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .difficultyLabel(request.getDifficultyLabel())
                .timeLimitMs(request.getTimeLimitMs())
                .memoryLimitMb(request.getMemoryLimitMb())
                .tags(request.getTags())
                .createdBy(admin)
                .isActive(true)
                .build();
        return toResponse(problemRepository.save(problem));
    }

    @Transactional
    public ProblemResponse updateProblem(Long id, ProblemRequest request) {
        Problem problem = findById(id);
        problem.setTitle(request.getTitle());
        problem.setDescription(request.getDescription());
        problem.setDifficultyLabel(request.getDifficultyLabel());
        problem.setTimeLimitMs(request.getTimeLimitMs());
        problem.setMemoryLimitMb(request.getMemoryLimitMb());
        problem.setTags(request.getTags());
        return toResponse(problemRepository.save(problem));
    }

    @Transactional
    public void deleteProblem(Long id) {
        Problem problem = findById(id);
        problem.setActive(false);   // soft delete
        problemRepository.save(problem);
    }

    @Transactional
    public List<TestCaseDto> addTestCases(Long problemId, List<TestCaseDto> dtos) {
        Problem problem = findById(problemId);
        int ordinal = problem.getTestCases().size();
        for (TestCaseDto dto : dtos) {
            TestCase tc = TestCase.builder()
                    .problem(problem)
                    .input(dto.getInput())
                    .expectedOutput(dto.getExpectedOutput())
                    .isSample(dto.isSample())
                    .ordinal(ordinal++)
                    .build();
            testCaseRepository.save(tc);
        }
        return testCaseRepository.findAllByProblemIdOrderByOrdinalAsc(problemId)
                .stream().map(this::toTestCaseDto).toList();
    }

    // ─── Helpers ──────────────────────────────────────────────────

    public Problem findById(Long id) {
        return problemRepository.findById(id)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Problem not found"));
    }

    public List<TestCase> getTestCases(Long problemId) {
        return testCaseRepository.findAllByProblemIdOrderByOrdinalAsc(problemId);
    }

    private ProblemResponse toResponse(Problem p) {
        long total    = problemRepository.countTotalSubmissions(p.getId());
        long accepted = problemRepository.countAcceptedSubmissions(p.getId());
        double rate   = total == 0 ? 0.0 : (double) accepted / total * 100.0;
        return ProblemResponse.builder()
                .id(p.getId())
                .title(p.getTitle())
                .description(p.getDescription())
                .difficultyLabel(p.getDifficultyLabel().name())
                .predictedDifficulty(p.getPredictedDifficulty() != null ? p.getPredictedDifficulty().name() : null)
                .timeLimitMs(p.getTimeLimitMs())
                .memoryLimitMb(p.getMemoryLimitMb())
                .tags(p.getTags())
                .createdByUsername(p.getCreatedBy().getUsername())
                .totalSubmissions(total)
                .acceptedSubmissions(accepted)
                .acceptanceRate(Math.round(rate * 100.0) / 100.0)
                .createdAt(p.getCreatedAt())
                .build();
    }

    private ProblemResponse toResponseWithSamples(Problem p) {
        List<TestCaseDto> samples = testCaseRepository
                .findAllByProblemIdAndIsSampleTrue(p.getId())
                .stream().map(this::toTestCaseDto).toList();
        ProblemResponse resp = toResponse(p);
        resp.setSampleTestCases(samples);
        return resp;
    }

    private TestCaseDto toTestCaseDto(TestCase tc) {
        return TestCaseDto.builder()
                .id(tc.getId())
                .input(tc.getInput())
                .expectedOutput(tc.getExpectedOutput())
                .isSample(tc.isSample())
                .ordinal(tc.getOrdinal())
                .build();
    }
}

