"""
TF-IDF Vectoriser Training Script
===================================
Pre-fits a TF-IDF vectoriser on a large corpus of code submissions.
Persists the fitted vectoriser so the plagiarism engine can use it
for fast inference without re-fitting on every request.

Usage:
    cd ml-service
    python training/train_tfidf.py

Output:
    models/tfidf_vectorizer.pkl

Dataset format:
    training/dataset/submissions.csv
    Columns: submission_id, source_code, language, verdict

Note: Only ACCEPTED submissions are used for the corpus by default.
"""
import os
import sys
import csv
import logging

import joblib
from sklearn.feature_extraction.text import TfidfVectorizer

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
from core.plagiarism_engine import normalise

# ── Paths ─────────────────────────────────────────────────────────
ROOT       = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DATA_PATH  = os.path.join(ROOT, "training", "dataset", "submissions.csv")
MODEL_DIR  = os.path.join(ROOT, "models")
MODEL_PATH = os.path.join(MODEL_DIR, "tfidf_vectorizer.pkl")

logging.basicConfig(level=logging.INFO, format="%(levelname)s  %(message)s")
log = logging.getLogger(__name__)


def load_corpus(path: str, accepted_only: bool = True):
    corpus = []
    with open(path, newline="", encoding="utf-8") as f:
        reader = csv.DictReader(f)
        for row in reader:
            if accepted_only and row.get("verdict", "").upper() != "ACCEPTED":
                continue
            code = row.get("source_code", "").strip()
            if code:
                corpus.append(code)
    return corpus


def train():
    os.makedirs(MODEL_DIR, exist_ok=True)

    if not os.path.exists(DATA_PATH):
        log.error("Submissions data not found at %s", DATA_PATH)
        log.error("Expected CSV columns: submission_id, source_code, language, verdict")
        sys.exit(1)

    log.info("Loading submissions corpus from %s", DATA_PATH)
    raw_corpus = load_corpus(DATA_PATH)
    log.info("Loaded %d accepted submissions", len(raw_corpus))

    if not raw_corpus:
        log.error("No accepted submissions found. Check your dataset.")
        sys.exit(1)

    log.info("Normalising code (stripping comments, renaming identifiers)…")
    norm_corpus = [normalise(code) for code in raw_corpus]
    log.info("Normalisation complete.")

    log.info("Fitting TF-IDF vectoriser…")
    vectoriser = TfidfVectorizer(
        analyzer     = "word",
        token_pattern= r"\b\w+\b",
        ngram_range  = (1, 2),
        sublinear_tf = True,
        max_features = 50_000,    # cap vocab size for memory efficiency
        min_df       = 2,         # ignore tokens appearing in < 2 docs
    )
    vectoriser.fit(norm_corpus)
    log.info("Vocabulary size: %d terms", len(vectoriser.vocabulary_))

    joblib.dump(vectoriser, MODEL_PATH)
    log.info("TF-IDF vectoriser saved → %s", MODEL_PATH)


if __name__ == "__main__":
    train()

