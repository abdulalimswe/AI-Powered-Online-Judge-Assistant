"""POST /difficulty — Predict problem difficulty using ML or heuristics."""
from fastapi import APIRouter
from schemas.requests import DifficultyRequest, DifficultyResponse
from core.difficulty_model import predict_difficulty

router = APIRouter()


@router.post("/difficulty", response_model=DifficultyResponse)
def predict_problem_difficulty(request: DifficultyRequest) -> DifficultyResponse:
    """
    Predict problem difficulty (EASY | MEDIUM | HARD).

    Uses a GradientBoostingClassifier trained on problem statistics:
    - Acceptance rate
    - Average submission runtime
    - Average code complexity metrics
    - Total submission count

    Falls back to rule-based heuristics if no trained model is present.
    """
    label, confidence = predict_difficulty(
        avg_runtime_ms             = request.avgRuntimeMs,
        acceptance_rate            = request.acceptanceRate,
        avg_loc                    = request.avgLinesOfCode,
        avg_nesting_depth          = request.avgNestingDepth,
        avg_cyclomatic_complexity  = request.avgCyclomaticComplexity,
        avg_loop_count             = request.avgLoopCount,
        total_submissions          = request.totalSubmissions,
    )
    return DifficultyResponse(predictedDifficulty=label, confidence=confidence)

