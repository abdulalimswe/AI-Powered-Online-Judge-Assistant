package com.aipoj.submission;

import com.aipoj.ai.AiGatewayService;
import com.aipoj.common.exception.AppException;
import com.aipoj.execution.ExecutionResult;
import com.aipoj.execution.ExecutionService;
import com.aipoj.execution.Verdict;
import com.aipoj.problem.Problem;
import com.aipoj.problem.ProblemService;
import com.aipoj.problem.TestCase;
import com.aipoj.submission.dto.SubmitRequest;
import com.aipoj.submission.dto.SubmissionResponse;
import com.aipoj.user.User;
import com.aipoj.user.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SubmissionService {

    private final SubmissionRepository submissionRepository;
    private final ProblemService       problemService;
    private final UserService          userService;
    private final ExecutionService     executionService;
    private final AiGatewayService     aiGatewayService;

    /**
     * Main submission pipeline:
     * 1. Validate & save PENDING record
     * 2. Execute code against test cases (synchronous)
     * 3. Update verdict
     * 4. Trigger async AI analysis
     */
    @Transactional
    public SubmissionResponse submit(SubmitRequest request, Long userId) {
        User    user    = userService.findById(userId);
        Problem problem = problemService.findById(request.getProblemId());

        // Persist PENDING submission
        Submission submission = Submission.builder()
                .user(user)
                .problem(problem)
                .language(request.getLanguage())
                .sourceCode(request.getSourceCode())
                .verdict(Verdict.PENDING)
                .build();
        submission = submissionRepository.save(submission);

        // Execute
        List<TestCase> testCases = problemService.getTestCases(problem.getId());
        submission.setTestCaseTotal(testCases.size());

        ExecutionResult result = executionService.execute(
                request.getSourceCode(),
                request.getLanguage().name(),
                testCases,
                problem.getTimeLimitMs());

        // Update submission with result
        submission.setVerdict(result.getVerdict());
        submission.setRuntimeMs(result.getRuntimeMs());
        submission.setMemoryKb(result.getMemoryKb());
        submission.setErrorMessage(result.getErrorMessage());
        if (result.getVerdict() == Verdict.ACCEPTED) {
            submission.setTestCasePassed(testCases.size());
        }
        submission = submissionRepository.save(submission);

        // Trigger async AI analysis (fire-and-forget)
        Long submissionId = submission.getId();
        aiGatewayService.analyzeAsync(submissionId);

        return toResponse(submission, "PENDING");
    }

    @Transactional(readOnly = true)
    public SubmissionResponse getSubmission(Long id, Long requestingUserId) {
        Submission s = findById(id);
        // Users can only see their own; admins see all (enforced in controller via @PreAuthorize)
        if (!s.getUser().getId().equals(requestingUserId)) {
            throw new AppException(HttpStatus.FORBIDDEN, "Access denied");
        }
        String aiStatus = aiGatewayService.getAnalysisStatus(id);
        return toResponse(s, aiStatus);
    }

    @Transactional(readOnly = true)
    public Page<SubmissionResponse> getMySubmissions(Long userId, Pageable pageable) {
        return submissionRepository.findAllByUserIdOrderBySubmittedAtDesc(userId, pageable)
                .map(s -> toResponse(s, aiGatewayService.getAnalysisStatus(s.getId())));
    }

    @Transactional(readOnly = true)
    public Page<SubmissionResponse> getProblemSubmissions(Long problemId, Pageable pageable) {
        return submissionRepository.findAllByProblemIdOrderBySubmittedAtDesc(problemId, pageable)
                .map(s -> toResponse(s, null));
    }

    public Submission findById(Long id) {
        return submissionRepository.findById(id)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Submission not found"));
    }

    private SubmissionResponse toResponse(Submission s, String aiStatus) {
        return SubmissionResponse.builder()
                .id(s.getId())
                .problemId(s.getProblem().getId())
                .problemTitle(s.getProblem().getTitle())
                .language(s.getLanguage().name())
                .verdict(s.getVerdict().name())
                .runtimeMs(s.getRuntimeMs())
                .memoryKb(s.getMemoryKb())
                .testCasePassed(s.getTestCasePassed())
                .testCaseTotal(s.getTestCaseTotal())
                .errorMessage(s.getErrorMessage())
                .submittedAt(s.getSubmittedAt())
                .aiAnalysisStatus(aiStatus)
                .build();
    }
}

