"""
Pydantic request/response schemas for all ML endpoints.
"""
from typing import Any, Dict, List, Optional
from pydantic import BaseModel, Field


# ─── /analyze ────────────────────────────────────────────────────────────────

class AnalyzeRequest(BaseModel):
    sourceCode: str = Field(..., description="Raw source code string")
    language: str   = Field(..., description="JAVA | CPP | PYTHON")


class AnalyzeResponse(BaseModel):
    bugRiskProbability: float
    codeQualityScore:   float
    complexityScore:    float
    linesOfCode:        int
    cyclomaticComplexity: int
    nestingDepth:       int
    loopCount:          int
    conditionCount:     int
    functionCount:      int
    featureVector:      Dict[str, Any]


# ─── /plagiarism ──────────────────────────────────────────────────────────────

class PlagiarismRequest(BaseModel):
    submissionCode: str         = Field(..., description="Code to check")
    submissionId:   int         = Field(..., description="ID of the new submission")
    corpusCodes:    List[str]   = Field(default=[], description="Existing submissions for same problem")
    corpusIds:      List[int]   = Field(default=[], description="IDs matching corpusCodes")


class PlagiarismResponse(BaseModel):
    similarityScore:          float
    mostSimilarSubmissionId:  Optional[int] = None
    isFlagged:                bool


# ─── /difficulty ─────────────────────────────────────────────────────────────

class DifficultyRequest(BaseModel):
    avgRuntimeMs:            float = 0.0
    acceptanceRate:          float = 0.0
    avgLinesOfCode:          float = 0.0
    avgNestingDepth:         float = 0.0
    avgCyclomaticComplexity: float = 0.0
    avgLoopCount:            float = 0.0
    totalSubmissions:        int   = 0


class DifficultyResponse(BaseModel):
    predictedDifficulty: str    # EASY | MEDIUM | HARD
    confidence:          float


# ─── /hint ───────────────────────────────────────────────────────────────────

class HintRequest(BaseModel):
    failedCode:        str
    language:          str
    acceptedSolutions: List[str] = []
    failedAttempts:    int       = 1


class HintResponse(BaseModel):
    hints:                  List[str]
    conceptualApproach:     Optional[str] = None
    similarPatternDetected: Optional[str] = None

