package com.aipoj.ai;

import com.aipoj.ai.dto.*;
import com.aipoj.submission.Submission;
import com.aipoj.submission.SubmissionRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.List;

/**
 * AI Gateway Service.
 *
 * Acts as the bridge between the Spring Boot backend and the Python FastAPI
 * ML microservice.  All AI work is triggered asynchronously after the
 * execution verdict has been written to the database.
 *
 * Async flow:
 *   SubmissionService.submit() → verdict saved → analyzeAsync(@Async)
 *                                                      ↓
 *                                          Python /analyze   (code features)
 *                                          Python /plagiarism (similarity)
 *                                          Python /difficulty (prediction)
 *                                          Python /hint       (if ≥3 failures)
 *                                                      ↓
 *                                          ai_analysis row updated → COMPLETE
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiGatewayService {

    private final AiAnalysisRepository aiAnalysisRepository;
    private final SubmissionRepository  submissionRepository;
    private final RestTemplate          restTemplate;
    private final ObjectMapper          objectMapper;

    @Value("${ml.service.url}")
    private String mlServiceUrl;

    @Value("${ml.plagiarism-threshold:0.85}")
    private double plagiarismThreshold;

    // ─── Async entry point ────────────────────────────────────────────────

    @Async("aiAnalysisExecutor")
    @Transactional
    public void analyzeAsync(Long submissionId) {
        // Create PENDING record
        AiAnalysis analysis = AiAnalysis.builder()
                .submissionId(submissionId)
                .status(AiAnalysis.Status.PENDING)
                .build();
        analysis = aiAnalysisRepository.save(analysis);

        try {
            Submission submission = submissionRepository.findById(submissionId)
                    .orElseThrow(() -> new RuntimeException("Submission not found: " + submissionId));

            // 1. Code feature extraction + quality scoring
            AnalyzeResponse analyzeResp = callAnalyze(submission.getSourceCode(),
                                                       submission.getLanguage().name());
            applyAnalysis(analysis, analyzeResp);

            // 2. Plagiarism detection against prior submissions for the same problem
            List<String> corpus = submissionRepository
                    .findAcceptedSourceCodes(submission.getProblem().getId());
            if (!corpus.isEmpty()) {
                PlagiarismRequest plagReq = new PlagiarismRequest();
                plagReq.setSubmissionCode(submission.getSourceCode());
                plagReq.setSubmissionId(submissionId);
                plagReq.setCorpusCodes(corpus);
                plagReq.setCorpusIds(Collections.emptyList());
                PlagiarismResponse plagResp = callPlagiarism(plagReq);
                applyPlagiarism(analysis, plagResp);
            }

            // 3. Difficulty prediction (uses problem-level stats)
            DifficultyRequest diffReq = buildDifficultyRequest(submission.getProblem().getId(), analyzeResp);
            DifficultyResponse diffResp = callDifficulty(diffReq);
            applyDifficulty(analysis, diffResp);

            // 4. Smart hints — only if user has ≥ 3 failed attempts
            long failedAttempts = submissionRepository
                    .countFailedAttempts(submission.getUser().getId(), submission.getProblem().getId());
            if (failedAttempts >= 3) {
                List<String> accepted = submissionRepository
                        .findAcceptedSourceCodes(submission.getProblem().getId());
                HintRequest hintReq = new HintRequest();
                hintReq.setFailedCode(submission.getSourceCode());
                hintReq.setLanguage(submission.getLanguage().name());
                hintReq.setAcceptedSolutions(accepted.stream().limit(5).toList());
                hintReq.setFailedAttempts((int) failedAttempts);
                HintResponse hintResp = callHint(hintReq);
                applyHints(analysis, hintResp);
            }

            analysis.setStatus(AiAnalysis.Status.COMPLETE);
            analysis.setAnalyzedAt(Instant.now());

        } catch (Exception e) {
            log.error("AI analysis failed for submission {}: {}", submissionId, e.getMessage(), e);
            analysis.setStatus(AiAnalysis.Status.FAILED);
        }

        aiAnalysisRepository.save(analysis);
    }

    // ─── Public read methods ──────────────────────────────────────────────

    @Transactional(readOnly = true)
    public AiAnalysisReport getReport(Long submissionId) {
        AiAnalysis a = aiAnalysisRepository.findBySubmissionId(submissionId)
                .orElse(null);
        if (a == null) {
            return AiAnalysisReport.builder()
                    .submissionId(submissionId)
                    .status("NOT_STARTED")
                    .build();
        }
        return toReport(a);
    }

    public String getAnalysisStatus(Long submissionId) {
        return aiAnalysisRepository.findBySubmissionId(submissionId)
                .map(a -> a.getStatus().name())
                .orElse("NOT_STARTED");
    }

    // ─── Python ML service calls ──────────────────────────────────────────

    private AnalyzeResponse callAnalyze(String sourceCode, String language) {
        AnalyzeRequest req = new AnalyzeRequest();
        req.setSourceCode(sourceCode);
        req.setLanguage(language);
        ResponseEntity<AnalyzeResponse> resp = restTemplate.postForEntity(
                mlServiceUrl + "/analyze", toHttpEntity(req), AnalyzeResponse.class);
        return resp.getBody();
    }

    private PlagiarismResponse callPlagiarism(PlagiarismRequest req) {
        ResponseEntity<PlagiarismResponse> resp = restTemplate.postForEntity(
                mlServiceUrl + "/plagiarism", toHttpEntity(req), PlagiarismResponse.class);
        return resp.getBody();
    }

    private DifficultyResponse callDifficulty(DifficultyRequest req) {
        ResponseEntity<DifficultyResponse> resp = restTemplate.postForEntity(
                mlServiceUrl + "/difficulty", toHttpEntity(req), DifficultyResponse.class);
        return resp.getBody();
    }

    private HintResponse callHint(HintRequest req) {
        ResponseEntity<HintResponse> resp = restTemplate.postForEntity(
                mlServiceUrl + "/hint", toHttpEntity(req), HintResponse.class);
        return resp.getBody();
    }

    // ─── Mapping helpers ─────────────────────────────────────────────────

    private void applyAnalysis(AiAnalysis a, AnalyzeResponse r) {
        if (r == null) return;
        a.setBugRiskProbability(BigDecimal.valueOf(r.getBugRiskProbability()));
        a.setCodeQualityScore(BigDecimal.valueOf(r.getCodeQualityScore()));
        a.setComplexityScore(BigDecimal.valueOf(r.getComplexityScore()));
        a.setLinesOfCode(r.getLinesOfCode());
        a.setCyclomaticComplexity(r.getCyclomaticComplexity());
        a.setNestingDepth(r.getNestingDepth());
        a.setLoopCount(r.getLoopCount());
        a.setConditionCount(r.getConditionCount());
        a.setFunctionCount(r.getFunctionCount());
        try {
            if (r.getFeatureVector() != null) {
                a.setFeatureVectorJson(objectMapper.writeValueAsString(r.getFeatureVector()));
            }
        } catch (Exception e) {
            log.warn("Failed to serialize feature vector", e);
        }
    }

    private void applyPlagiarism(AiAnalysis a, PlagiarismResponse r) {
        if (r == null) return;
        a.setPlagiarismScore(BigDecimal.valueOf(r.getSimilarityScore()));
        a.setMostSimilarSubmissionId(r.getMostSimilarSubmissionId());
        a.setPlagiarismFlagged(r.isFlagged() || r.getSimilarityScore() >= plagiarismThreshold);
    }

    private void applyDifficulty(AiAnalysis a, DifficultyResponse r) {
        if (r == null) return;
        a.setPredictedDifficulty(r.getPredictedDifficulty());
        a.setDifficultyConfidence(BigDecimal.valueOf(r.getConfidence()));
    }

    private void applyHints(AiAnalysis a, HintResponse r) {
        if (r == null) return;
        try {
            a.setHintsJson(objectMapper.writeValueAsString(r));
        } catch (Exception e) {
            log.warn("Failed to serialize hints", e);
        }
    }

    private DifficultyRequest buildDifficultyRequest(Long problemId, AnalyzeResponse analyzeResp) {
        DifficultyRequest req = new DifficultyRequest();
        long total    = submissionRepository.countByProblemId(problemId);
        long accepted = submissionRepository.countByProblemIdAndVerdict(problemId,
                com.aipoj.execution.Verdict.ACCEPTED);
        req.setTotalSubmissions(total);
        req.setAcceptanceRate(total == 0 ? 0 : (double) accepted / total);
        if (analyzeResp != null) {
            req.setAvgLinesOfCode(analyzeResp.getLinesOfCode());
            req.setAvgNestingDepth(analyzeResp.getNestingDepth());
            req.setAvgCyclomaticComplexity(analyzeResp.getCyclomaticComplexity());
            req.setAvgLoopCount(analyzeResp.getLoopCount());
        }
        return req;
    }

    @SuppressWarnings("unchecked")
    private AiAnalysisReport toReport(AiAnalysis a) {
        List<String> hints = Collections.emptyList();
        try {
            if (a.getHintsJson() != null) {
                HintResponse hr = objectMapper.readValue(a.getHintsJson(), HintResponse.class);
                hints = hr.getHints() != null ? hr.getHints() : hints;
            }
        } catch (Exception ignored) {}

        return AiAnalysisReport.builder()
                .submissionId(a.getSubmissionId())
                .status(a.getStatus().name())
                .bugRiskProbability(a.getBugRiskProbability())
                .codeQualityScore(a.getCodeQualityScore())
                .complexityScore(a.getComplexityScore())
                .linesOfCode(a.getLinesOfCode())
                .cyclomaticComplexity(a.getCyclomaticComplexity())
                .nestingDepth(a.getNestingDepth())
                .loopCount(a.getLoopCount())
                .conditionCount(a.getConditionCount())
                .functionCount(a.getFunctionCount())
                .plagiarismScore(a.getPlagiarismScore())
                .mostSimilarSubmissionId(a.getMostSimilarSubmissionId())
                .isPlagiarismFlagged(a.isPlagiarismFlagged())
                .predictedDifficulty(a.getPredictedDifficulty())
                .difficultyConfidence(a.getDifficultyConfidence())
                .hints(hints)
                .analyzedAt(a.getAnalyzedAt())
                .build();
    }

    private <T> HttpEntity<T> toHttpEntity(T body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return new HttpEntity<>(body, headers);
    }
}

