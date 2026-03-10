package com.aipoj.problem;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ProblemRepository extends JpaRepository<Problem, Long> {

    Page<Problem> findAllByIsActiveTrue(Pageable pageable);

    Page<Problem> findAllByIsActiveTrueAndDifficultyLabel(Problem.Difficulty difficulty, Pageable pageable);

    @Query("SELECT p FROM Problem p WHERE p.isActive = true AND " +
           "(LOWER(p.title) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           " LOWER(p.tags)  LIKE LOWER(CONCAT('%', :query, '%')))")
    Page<Problem> searchByTitleOrTags(String query, Pageable pageable);

    @Query("SELECT COUNT(s) FROM Submission s WHERE s.problem.id = :problemId AND s.verdict = 'ACCEPTED'")
    long countAcceptedSubmissions(Long problemId);

    @Query("SELECT COUNT(s) FROM Submission s WHERE s.problem.id = :problemId")
    long countTotalSubmissions(Long problemId);
}

