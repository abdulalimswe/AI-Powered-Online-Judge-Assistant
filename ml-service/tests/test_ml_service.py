"""
ML Service Test Suite
=====================
Tests for all FastAPI endpoints and core ML logic.

Run:
    cd ml-service
    pytest tests/ -v
"""
import sys
import os
sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

import pytest
from fastapi.testclient import TestClient
from main import app

client = TestClient(app)


# ─── Health check ──────────────────────────────────────────────────────────

def test_health():
    response = client.get("/health")
    assert response.status_code == 200
    assert response.json()["status"] == "ok"


# ─── /analyze endpoint ─────────────────────────────────────────────────────

class TestAnalyze:

    JAVA_CODE = """
    public class Solution {
        public static void main(String[] args) {
            int n = 10;
            for (int i = 0; i < n; i++) {
                if (i % 2 == 0) {
                    System.out.println(i);
                }
            }
        }
    }
    """

    PYTHON_CODE = """
def binary_search(arr, target):
    lo, hi = 0, len(arr) - 1
    while lo <= hi:
        mid = (lo + hi) // 2
        if arr[mid] == target:
            return mid
        elif arr[mid] < target:
            lo = mid + 1
        else:
            hi = mid - 1
    return -1
    """

    def test_analyze_java_code(self):
        response = client.post("/analyze", json={
            "sourceCode": self.JAVA_CODE,
            "language":   "JAVA"
        })
        assert response.status_code == 200
        data = response.json()
        assert "bugRiskProbability"   in data
        assert "codeQualityScore"     in data
        assert "complexityScore"      in data
        assert "linesOfCode"          in data
        assert "cyclomaticComplexity" in data
        assert "nestingDepth"         in data
        assert "loopCount"            in data
        assert "conditionCount"       in data
        assert "functionCount"        in data
        assert "featureVector"        in data
        assert data["loopCount"]      >= 1   # has a for loop
        assert data["conditionCount"] >= 1   # has an if

    def test_analyze_python_code(self):
        response = client.post("/analyze", json={
            "sourceCode": self.PYTHON_CODE,
            "language":   "PYTHON"
        })
        assert response.status_code == 200
        data = response.json()
        assert data["linesOfCode"] > 0
        assert data["loopCount"]   >= 1    # has a while loop

    def test_analyze_scores_are_in_range(self):
        response = client.post("/analyze", json={
            "sourceCode": self.JAVA_CODE,
            "language":   "JAVA"
        })
        data = response.json()
        assert 0.0 <= data["bugRiskProbability"] <= 1.0
        assert 0.0 <= data["codeQualityScore"]   <= 100.0
        assert 0.0 <= data["complexityScore"]    <= 100.0

    def test_analyze_missing_field_returns_422(self):
        response = client.post("/analyze", json={"language": "JAVA"})
        assert response.status_code == 422


# ─── /plagiarism endpoint ──────────────────────────────────────────────────

class TestPlagiarism:

    CODE_A = "def solve(n):\n    return sum(range(n))"
    CODE_B = "def solve(n):\n    return sum(range(n))"    # identical → high similarity
    CODE_C = "public static int fib(int n) { return n <= 1 ? n : fib(n-1)+fib(n-2); }"

    def test_identical_code_high_similarity(self):
        response = client.post("/plagiarism", json={
            "submissionCode": self.CODE_A,
            "submissionId":   99,
            "corpusCodes":    [self.CODE_B],
            "corpusIds":      [1]
        })
        assert response.status_code == 200
        data = response.json()
        assert data["similarityScore"] > 0.8
        assert data["isFlagged"] is True

    def test_different_code_low_similarity(self):
        response = client.post("/plagiarism", json={
            "submissionCode": self.CODE_A,
            "submissionId":   99,
            "corpusCodes":    [self.CODE_C],
            "corpusIds":      [2]
        })
        assert response.status_code == 200
        data = response.json()
        assert data["similarityScore"] < 0.85

    def test_empty_corpus_returns_zero(self):
        response = client.post("/plagiarism", json={
            "submissionCode": self.CODE_A,
            "submissionId":   99,
            "corpusCodes":    [],
            "corpusIds":      []
        })
        assert response.status_code == 200
        assert response.json()["similarityScore"] == 0.0
        assert response.json()["isFlagged"] is False


# ─── /difficulty endpoint ──────────────────────────────────────────────────

class TestDifficulty:

    def test_easy_problem_stats(self):
        response = client.post("/difficulty", json={
            "avgRuntimeMs":           100.0,
            "acceptanceRate":         0.80,
            "avgLinesOfCode":         20.0,
            "avgNestingDepth":        1.0,
            "avgCyclomaticComplexity":2.0,
            "avgLoopCount":           1.0,
            "totalSubmissions":       500
        })
        assert response.status_code == 200
        data = response.json()
        assert data["predictedDifficulty"] in ["EASY", "MEDIUM", "HARD"]
        assert 0.0 < data["confidence"] <= 1.0

    def test_hard_problem_stats(self):
        response = client.post("/difficulty", json={
            "avgRuntimeMs":           1800.0,
            "acceptanceRate":         0.05,
            "avgLinesOfCode":         200.0,
            "avgNestingDepth":        6.0,
            "avgCyclomaticComplexity":25.0,
            "avgLoopCount":           7.0,
            "totalSubmissions":       5000
        })
        assert response.status_code == 200
        data = response.json()
        # Heuristic should classify as HARD
        assert data["predictedDifficulty"] == "HARD"


# ─── /hint endpoint ────────────────────────────────────────────────────────

class TestHint:

    FAILED_CODE = """
def solve(arr, target):
    for i in range(len(arr)):
        for j in range(i+1, len(arr)):
            if arr[i] + arr[j] == target:
                return [i, j]
    return []
"""
    ACCEPTED_CODE = """
def solve(arr, target):
    seen = {}
    for i, v in enumerate(arr):
        complement = target - v
        if complement in seen:
            return [seen[complement], i]
        seen[v] = i
    return []
"""

    def test_hints_returned_for_failed_submission(self):
        response = client.post("/hint", json={
            "failedCode":        self.FAILED_CODE,
            "language":          "PYTHON",
            "acceptedSolutions": [self.ACCEPTED_CODE],
            "failedAttempts":    3
        })
        assert response.status_code == 200
        data = response.json()
        assert "hints" in data
        assert isinstance(data["hints"], list)

    def test_no_accepted_solutions_returns_general_hints(self):
        response = client.post("/hint", json={
            "failedCode":        self.FAILED_CODE,
            "language":          "PYTHON",
            "acceptedSolutions": [],
            "failedAttempts":    5
        })
        assert response.status_code == 200
        data = response.json()
        assert "hints" in data


# ─── Feature extractor unit tests ─────────────────────────────────────────

class TestFeatureExtractor:

    def test_loop_count_java(self):
        from core.feature_extractor import extract_features
        code = "for(int i=0;i<n;i++){while(x>0){x--;}}"
        features = extract_features(code, "JAVA")
        assert features["loop_count"] >= 2

    def test_nesting_depth_cpp(self):
        from core.feature_extractor import extract_features
        code = "void f(){if(a){for(int i=0;i<n;i++){while(x){if(b){}}}}}"
        features = extract_features(code, "CPP")
        assert features["nesting_depth"] >= 3

    def test_cyclomatic_complexity(self):
        from core.feature_extractor import extract_features
        # 1 baseline + 2 if + 1 for = 4
        code = "if(a){} if(b){} for(int i=0;i<n;i++){}"
        features = extract_features(code, "JAVA")
        assert features["cyclomatic_complexity"] >= 3

    def test_python_nesting_via_indentation(self):
        from core.feature_extractor import extract_features
        code = "def f():\n    for i in r:\n        if x:\n            while y:\n                pass"
        features = extract_features(code, "PYTHON")
        assert features["nesting_depth"] >= 3


# ─── Plagiarism engine unit tests ─────────────────────────────────────────

class TestPlagiarismEngine:

    def test_normalise_strips_comments(self):
        from core.plagiarism_engine import normalise
        code = "int x = 1; // this is a comment\n/* block */ int y = 2;"
        result = normalise(code)
        assert "comment" not in result
        assert "block" not in result

    def test_cosine_similarity_range(self):
        from core.plagiarism_engine import check_plagiarism
        code1 = "def solve(): return 42"
        code2 = "def solve(): return 42"
        score, _ = check_plagiarism(code1, [code2])
        assert 0.0 <= score <= 1.0

