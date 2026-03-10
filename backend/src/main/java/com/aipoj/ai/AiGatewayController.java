package com.aipoj.ai;

import com.aipoj.ai.dto.AiAnalysisReport;
import com.aipoj.common.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiGatewayController {

    private final AiGatewayService aiGatewayService;

    /**
     * Full AI analysis report for a submission.
     * Returns { status: "PENDING" } while analysis is still running.
     */
    @GetMapping("/analysis/{submissionId}")
    public ResponseEntity<ApiResponse<AiAnalysisReport>> getAnalysis(
            @PathVariable Long submissionId) {
        return ResponseEntity.ok(ApiResponse.ok(aiGatewayService.getReport(submissionId)));
    }

    /**
     * Convenience endpoint — plagiarism score only.
     */
    @GetMapping("/plagiarism/{submissionId}")
    public ResponseEntity<ApiResponse<Object>> getPlagiarism(
            @PathVariable Long submissionId) {
        AiAnalysisReport report = aiGatewayService.getReport(submissionId);
        var result = new java.util.HashMap<String, Object>();
        result.put("submissionId",              submissionId);
        result.put("plagiarismScore",            report.getPlagiarismScore());
        result.put("mostSimilarSubmissionId",    report.getMostSimilarSubmissionId());
        result.put("isPlagiarismFlagged",        report.isPlagiarismFlagged());
        result.put("status",                     report.getStatus());
        return ResponseEntity.ok(ApiResponse.ok(result));
    }

    /**
     * Convenience endpoint — smart hints only.
     */
    @GetMapping("/hint/{submissionId}")
    public ResponseEntity<ApiResponse<Object>> getHints(
            @PathVariable Long submissionId) {
        AiAnalysisReport report = aiGatewayService.getReport(submissionId);
        var result = new java.util.HashMap<String, Object>();
        result.put("submissionId", submissionId);
        result.put("hints",        report.getHints());
        result.put("status",       report.getStatus());
        return ResponseEntity.ok(ApiResponse.ok(result));
    }

    /**
     * Convenience endpoint — difficulty prediction only.
     */
    @GetMapping("/difficulty/{submissionId}")
    public ResponseEntity<ApiResponse<Object>> getDifficulty(
            @PathVariable Long submissionId) {
        AiAnalysisReport report = aiGatewayService.getReport(submissionId);
        var result = new java.util.HashMap<String, Object>();
        result.put("submissionId",          submissionId);
        result.put("predictedDifficulty",   report.getPredictedDifficulty());
        result.put("confidence",            report.getDifficultyConfidence());
        result.put("status",                report.getStatus());
        return ResponseEntity.ok(ApiResponse.ok(result));
    }
}

