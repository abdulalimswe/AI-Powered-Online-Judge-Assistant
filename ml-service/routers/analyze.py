"""POST /analyze — Code feature extraction and quality scoring."""
from fastapi import APIRouter
from schemas.requests import AnalyzeRequest, AnalyzeResponse
from core.feature_extractor import extract_features, compute_scores

router = APIRouter()


@router.post("/analyze", response_model=AnalyzeResponse)
def analyze_code(request: AnalyzeRequest) -> AnalyzeResponse:
    """
    Extract structural features from source code and compute quality scores.

    Returns metrics including:
    - Bug risk probability
    - Code quality score (0-100)
    - Complexity score (0-100)
    - LOC, cyclomatic complexity, nesting depth, loop/condition/function counts
    """
    features = extract_features(request.sourceCode, request.language)
    scores   = compute_scores(features)

    return AnalyzeResponse(
        bugRiskProbability   = scores["bug_risk_probability"],
        codeQualityScore     = scores["code_quality_score"],
        complexityScore      = scores["complexity_score"],
        linesOfCode          = features["loc"],
        cyclomaticComplexity = features["cyclomatic_complexity"],
        nestingDepth         = features["nesting_depth"],
        loopCount            = features["loop_count"],
        conditionCount       = features["condition_count"],
        functionCount        = features["function_count"],
        featureVector        = features,
    )

