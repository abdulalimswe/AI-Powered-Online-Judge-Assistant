package com.aipoj.problem;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TestCaseRepository extends JpaRepository<TestCase, Long> {
    List<TestCase> findAllByProblemIdOrderByOrdinalAsc(Long problemId);
    List<TestCase> findAllByProblemIdAndIsSampleTrue(Long problemId);
}

