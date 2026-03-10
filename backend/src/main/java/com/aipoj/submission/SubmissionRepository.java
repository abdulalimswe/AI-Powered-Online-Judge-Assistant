package com.aipoj.submission;

import com.aipoj.execution.Verdict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {

    Page<Submission> findAllByUserIdOrderBySubmittedAtDesc(Long userId, Pageable pageable);

    Page<Submission> findAllByProblemIdOrderBySubmittedAtDesc(Long problemId, Pageable pageable);

    List<Submission> findAllByProblemIdAndVerdict(Long problemId, Verdict verdict);

    long countByProblemId(Long problemId);

    long countByProblemIdAndVerdict(Long problemId, Verdict verdict);

    @Query("SELECT COUNT(s) FROM Submission s WHERE s.user.id = :userId AND s.problem.id = :problemId " +
           "AND s.verdict <> com.aipoj.execution.Verdict.ACCEPTED")
    long countFailedAttempts(Long userId, Long problemId);

    @Query("SELECT s.sourceCode FROM Submission s WHERE s.problem.id = :problemId " +
           "AND s.verdict = com.aipoj.execution.Verdict.ACCEPTED ORDER BY s.submittedAt DESC")
    List<String> findAcceptedSourceCodes(Long problemId);
}

