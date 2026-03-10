"""POST /hint — Smart hint generator for failed submissions."""
from fastapi import APIRouter
from schemas.requests import HintRequest, HintResponse
from core.hint_generator import generate_hints

router = APIRouter()


@router.post("/hint", response_model=HintResponse)
def get_hints(request: HintRequest) -> HintResponse:
    """
    Generate conceptual hints for a user who has failed multiple submissions.

    Strategy:
    - Compare failed code vs accepted solutions via TF-IDF similarity
    - Detect algorithmic patterns present in accepted but absent in failed code
    - Emit ranked, non-spoiler hints
    """
    hints, conceptual_approach, similar_pattern = generate_hints(
        failed_code        = request.failedCode,
        language           = request.language,
        accepted_solutions = request.acceptedSolutions,
        failed_attempts    = request.failedAttempts,
    )
    return HintResponse(
        hints                  = hints,
        conceptualApproach     = conceptual_approach,
        similarPatternDetected = similar_pattern,
    )

