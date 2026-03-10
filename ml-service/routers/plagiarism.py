"""POST /plagiarism — TF-IDF cosine similarity plagiarism detection."""
import os
from fastapi import APIRouter
from schemas.requests import PlagiarismRequest, PlagiarismResponse
from core.plagiarism_engine import check_plagiarism, PLAGIARISM_THRESHOLD

router = APIRouter()

THRESHOLD = float(os.getenv("PLAGIARISM_THRESHOLD", str(PLAGIARISM_THRESHOLD)))


@router.post("/plagiarism", response_model=PlagiarismResponse)
def detect_plagiarism(request: PlagiarismRequest) -> PlagiarismResponse:
    """
    Check a new submission against a corpus of existing submissions.

    Algorithm:
      1. Normalise all code (strip comments, rename identifiers)
      2. Vectorise with TF-IDF (unigrams + bigrams)
      3. Compute cosine similarity
      4. Return max score, most-similar submission ID, and flag if > threshold
    """
    if not request.corpusCodes:
        return PlagiarismResponse(
            similarityScore=0.0,
            mostSimilarSubmissionId=None,
            isFlagged=False,
        )

    score, most_similar_id = check_plagiarism(
        new_code     = request.submissionCode,
        corpus_codes = request.corpusCodes,
        corpus_ids   = request.corpusIds if request.corpusIds else None,
    )

    return PlagiarismResponse(
        similarityScore         = score,
        mostSimilarSubmissionId = most_similar_id,
        isFlagged               = score >= THRESHOLD,
    )

