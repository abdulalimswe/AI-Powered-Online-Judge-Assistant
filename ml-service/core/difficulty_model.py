"""
Difficulty Prediction Model.

Loads a pre-trained Scikit-learn GradientBoostingClassifier from disk.
Falls back to a heuristic rule-based predictor when no model file exists
(useful for development before training data is available).

Training: see training/train_difficulty.py
Model artifact: models/difficulty_classifier.pkl
"""
import os
import logging
from typing import Tuple

import numpy as np

logger = logging.getLogger(__name__)

MODEL_PATH = os.path.join(
    os.getenv("MODEL_DIR", os.path.dirname(__file__) + "/../models"),
    "difficulty_classifier.pkl",
)

LABELS = ["EASY", "MEDIUM", "HARD"]

_model = None  # lazy-loaded singleton


def _load_model():
    global _model
    if _model is None:
        if os.path.exists(MODEL_PATH):
            import joblib
            _model = joblib.load(MODEL_PATH)
            logger.info("Difficulty model loaded from %s", MODEL_PATH)
        else:
            logger.warning("No difficulty model found at %s; using heuristic fallback", MODEL_PATH)
            _model = "heuristic"
    return _model


def predict_difficulty(
    avg_runtime_ms: float,
    acceptance_rate: float,
    avg_loc: float,
    avg_nesting_depth: float,
    avg_cyclomatic_complexity: float,
    avg_loop_count: float,
    total_submissions: int,
) -> Tuple[str, float]:
    """
    Predict difficulty label and confidence score.

    Returns:
        (label, confidence)  e.g. ("MEDIUM", 0.82)
    """
    model = _load_model()

    features = np.array([[
        avg_runtime_ms,
        acceptance_rate,
        avg_loc,
        avg_nesting_depth,
        avg_cyclomatic_complexity,
        avg_loop_count,
        total_submissions,
    ]])

    if model == "heuristic":
        return _heuristic_predict(acceptance_rate, avg_cyclomatic_complexity, avg_nesting_depth)

    # Sklearn model path
    probabilities = model.predict_proba(features)[0]
    label_idx     = int(np.argmax(probabilities))
    label         = LABELS[label_idx] if label_idx < len(LABELS) else "MEDIUM"
    confidence    = float(probabilities[label_idx])
    return label, round(confidence, 4)


def _heuristic_predict(
    acceptance_rate: float,
    avg_cyclomatic: float,
    avg_nesting: float,
) -> Tuple[str, float]:
    """
    Rule-based fallback when no trained model is available.
    Low acceptance rate + high complexity → HARD.
    """
    score = 0
    if acceptance_rate < 0.30:
        score += 2
    elif acceptance_rate < 0.60:
        score += 1

    if avg_cyclomatic > 15:
        score += 2
    elif avg_cyclomatic > 8:
        score += 1

    if avg_nesting > 4:
        score += 1

    if score >= 4:
        return "HARD", 0.70
    elif score >= 2:
        return "MEDIUM", 0.65
    else:
        return "EASY", 0.70

