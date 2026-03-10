"""
Training Pipeline: Problem Difficulty Predictor
================================================
Trains a GradientBoostingClassifier to predict problem difficulty
(EASY / MEDIUM / HARD) from problem statistics and code features.

Usage:
    cd ml-service
    python training/train_difficulty.py

Output:
    models/difficulty_classifier.pkl
    models/difficulty_classifier_metrics.json

Dataset format (CSV):
    avg_runtime_ms, acceptance_rate, avg_loc, avg_nesting_depth,
    avg_cyclomatic_complexity, avg_loop_count, total_submissions, label

    label must be one of: EASY, MEDIUM, HARD
"""
import os
import sys
import json
import logging

import numpy as np
import joblib
from sklearn.ensemble import GradientBoostingClassifier
from sklearn.model_selection import train_test_split, GridSearchCV, StratifiedKFold
from sklearn.preprocessing import LabelEncoder
from sklearn.metrics import classification_report, confusion_matrix, accuracy_score
from sklearn.pipeline import Pipeline
from sklearn.preprocessing import StandardScaler

# ── Paths ─────────────────────────────────────────────────────────
ROOT       = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DATA_PATH  = os.path.join(ROOT, "training", "dataset", "problems.csv")
MODEL_DIR  = os.path.join(ROOT, "models")
MODEL_PATH = os.path.join(MODEL_DIR, "difficulty_classifier.pkl")
METRICS_PATH = os.path.join(MODEL_DIR, "difficulty_classifier_metrics.json")

logging.basicConfig(level=logging.INFO, format="%(levelname)s  %(message)s")
log = logging.getLogger(__name__)

FEATURE_COLS = [
    "avg_runtime_ms",
    "acceptance_rate",
    "avg_loc",
    "avg_nesting_depth",
    "avg_cyclomatic_complexity",
    "avg_loop_count",
    "total_submissions",
]
LABEL_COL = "label"
LABEL_ORDER = ["EASY", "MEDIUM", "HARD"]


def load_data(path: str):
    import csv
    rows = []
    with open(path, newline="", encoding="utf-8") as f:
        reader = csv.DictReader(f)
        for row in reader:
            try:
                features = [float(row[c]) for c in FEATURE_COLS]
                label    = row[LABEL_COL].strip().upper()
                if label in LABEL_ORDER:
                    rows.append((features, label))
            except (KeyError, ValueError):
                continue
    if not rows:
        raise ValueError(f"No valid rows found in {path}")
    X = np.array([r[0] for r in rows])
    y = np.array([r[1] for r in rows])
    return X, y


def train():
    os.makedirs(MODEL_DIR, exist_ok=True)

    # ── Load data ─────────────────────────────────────────────────
    if not os.path.exists(DATA_PATH):
        log.error("Training data not found at %s", DATA_PATH)
        log.error("Create a CSV with columns: %s, %s", ", ".join(FEATURE_COLS), LABEL_COL)
        sys.exit(1)

    log.info("Loading data from %s", DATA_PATH)
    X, y = load_data(DATA_PATH)
    log.info("Loaded %d samples — class distribution: %s",
             len(y), {lbl: int((y == lbl).sum()) for lbl in LABEL_ORDER})

    # ── Encode labels ─────────────────────────────────────────────
    le = LabelEncoder()
    le.fit(LABEL_ORDER)
    y_enc = le.transform(y)

    # ── Train / test split ────────────────────────────────────────
    X_train, X_test, y_train, y_test = train_test_split(
        X, y_enc, test_size=0.2, random_state=42, stratify=y_enc
    )
    log.info("Train: %d  |  Test: %d", len(X_train), len(X_test))

    # ── Model pipeline ────────────────────────────────────────────
    pipeline = Pipeline([
        ("scaler", StandardScaler()),
        ("clf",    GradientBoostingClassifier(random_state=42)),
    ])

    # ── Hyperparameter tuning ─────────────────────────────────────
    param_grid = {
        "clf__n_estimators":   [100, 200],
        "clf__max_depth":      [3, 5],
        "clf__learning_rate":  [0.05, 0.1],
        "clf__subsample":      [0.8, 1.0],
    }
    cv = StratifiedKFold(n_splits=5, shuffle=True, random_state=42)
    log.info("Running GridSearchCV (this may take a few minutes)…")
    search = GridSearchCV(
        pipeline, param_grid,
        cv=cv, scoring="f1_macro", n_jobs=-1, verbose=1
    )
    search.fit(X_train, y_train)

    best_model = search.best_estimator_
    log.info("Best params : %s", search.best_params_)
    log.info("Best CV F1  : %.4f", search.best_score_)

    # ── Evaluate ──────────────────────────────────────────────────
    y_pred    = best_model.predict(X_test)
    accuracy  = accuracy_score(y_test, y_pred)
    report    = classification_report(y_test, y_pred, target_names=LABEL_ORDER, output_dict=True)
    cm        = confusion_matrix(y_test, y_pred).tolist()

    log.info("Test Accuracy : %.4f", accuracy)
    log.info("\n%s", classification_report(y_test, y_pred, target_names=LABEL_ORDER))

    # ── Save model + label encoder together ───────────────────────
    artifact = {"model": best_model, "label_encoder": le}
    joblib.dump(artifact, MODEL_PATH)
    log.info("Model saved → %s", MODEL_PATH)

    # ── Save metrics ──────────────────────────────────────────────
    metrics = {
        "accuracy":    accuracy,
        "best_params": search.best_params_,
        "cv_f1_macro": search.best_score_,
        "report":      report,
        "confusion_matrix": cm,
        "feature_columns":  FEATURE_COLS,
        "label_order":      LABEL_ORDER,
    }
    with open(METRICS_PATH, "w") as f:
        json.dump(metrics, f, indent=2)
    log.info("Metrics saved → %s", METRICS_PATH)


if __name__ == "__main__":
    train()

