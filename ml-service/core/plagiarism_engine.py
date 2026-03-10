"""
Plagiarism Detection Engine.

Algorithm:
  1. Normalise source code (strip comments, rename vars, lowercase)
  2. Tokenise using NLTK word tokeniser
  3. Vectorise with TF-IDF (fitted on the corpus)
  4. Compute cosine similarity between new submission and all corpus docs
  5. Return max similarity score and the most-similar document index

The TF-IDF vectoriser is fitted on-the-fly for small corpora (< 500 docs).
For larger deployments, persist and reload a pre-fitted vectoriser via joblib.
"""
import re
import os
from typing import List, Tuple, Optional

import numpy as np
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.metrics.pairwise import cosine_similarity

# Lazy-load NLTK to avoid startup cost
try:
    import nltk
    nltk.data.path.append("/tmp/nltk_data")
    try:
        nltk.data.find("tokenizers/punkt")
    except LookupError:
        nltk.download("punkt", download_dir="/tmp/nltk_data", quiet=True)
    from nltk.tokenize import word_tokenize
    _USE_NLTK = True
except Exception:
    _USE_NLTK = False

PLAGIARISM_THRESHOLD = float(os.getenv("PLAGIARISM_THRESHOLD", "0.85"))


# ─── Public API ───────────────────────────────────────────────────────────────

def check_plagiarism(
    new_code: str,
    corpus_codes: List[str],
    corpus_ids: Optional[List[int]] = None,
) -> Tuple[float, Optional[int]]:
    """
    Compare new_code against a corpus of existing submissions.

    Returns:
        (max_similarity_score, most_similar_corpus_id)
    """
    if not corpus_codes:
        return 0.0, None

    norm_new    = normalise(new_code)
    norm_corpus = [normalise(c) for c in corpus_codes]

    # Build TF-IDF matrix over corpus + new submission
    vectoriser = TfidfVectorizer(
        analyzer="word",
        token_pattern=r"\b\w+\b",
        ngram_range=(1, 2),
        sublinear_tf=True,
        min_df=1,
    )
    all_docs = norm_corpus + [norm_new]
    tfidf_matrix = vectoriser.fit_transform(all_docs)

    # new_vec is the last row; corpus_matrix is all but last
    new_vec        = tfidf_matrix[-1]
    corpus_matrix  = tfidf_matrix[:-1]

    similarities = cosine_similarity(new_vec, corpus_matrix).flatten()
    max_idx      = int(np.argmax(similarities))
    max_score    = float(similarities[max_idx])

    most_similar_id = corpus_ids[max_idx] if corpus_ids and max_idx < len(corpus_ids) else None
    return round(max_score, 4), most_similar_id


# ─── Normalisation pipeline ───────────────────────────────────────────────────

def normalise(code: str) -> str:
    """
    Normalise source code to defeat simple obfuscation strategies:
      - Strip comments
      - Normalise whitespace
      - Rename variable/identifier tokens to canonical v0, v1, …
      - Lowercase everything
    """
    code = _strip_comments(code)
    code = _normalise_whitespace(code)
    code = _rename_identifiers(code)
    return code.lower()


def _strip_comments(code: str) -> str:
    # C/Java/C++ style
    code = re.sub(r'/\*.*?\*/', ' ', code, flags=re.DOTALL)
    code = re.sub(r'//[^\n]*', ' ', code)
    # Python style
    code = re.sub(r'#[^\n]*', ' ', code)
    code = re.sub(r'""".*?"""', ' ', code, flags=re.DOTALL)
    code = re.sub(r"'''.*?'''", ' ', code, flags=re.DOTALL)
    return code


def _normalise_whitespace(code: str) -> str:
    return re.sub(r'\s+', ' ', code).strip()


def _rename_identifiers(code: str) -> str:
    """
    Rename all user-defined identifiers to canonical names v0, v1, …
    Preserves language keywords and common library names.
    """
    KEYWORDS = {
        # Java
        "public", "private", "protected", "static", "void", "int", "long",
        "double", "float", "boolean", "char", "String", "class", "interface",
        "extends", "implements", "new", "return", "if", "else", "for", "while",
        "do", "switch", "case", "break", "continue", "import", "package",
        "try", "catch", "finally", "throw", "throws", "null", "true", "false",
        # C++
        "cout", "cin", "endl", "namespace", "std", "vector", "include",
        "using", "#include", "struct", "typedef",
        # Python
        "def", "lambda", "pass", "yield", "with", "as", "from", "global",
        "nonlocal", "assert", "del", "print", "len", "range", "list",
        "dict", "set", "tuple", "None", "True", "False", "self", "cls",
        # Common
        "main", "args", "argv", "size", "n", "i", "j", "k",
    }
    mapping: dict = {}
    counter = [0]

    def replace(match):
        token = match.group(0)
        if token in KEYWORDS or token.isdigit():
            return token
        if token not in mapping:
            mapping[token] = f"v{counter[0]}"
            counter[0] += 1
        return mapping[token]

    return re.sub(r'\b[a-zA-Z_][a-zA-Z0-9_]*\b', replace, code)

