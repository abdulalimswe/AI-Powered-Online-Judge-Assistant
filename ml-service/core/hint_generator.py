"""
Smart Hint Generator.

Strategy:
  1. Compare failed code against accepted solutions using TF-IDF similarity.
  2. Identify structural patterns missing in the failed code.
  3. Emit conceptual hints (never reveals full solution).

Hints are ranked by relevance: missing patterns → algorithmic approach → general advice.
"""
import re
from typing import List, Optional, Tuple

from core.plagiarism_engine import normalise
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.metrics.pairwise import cosine_similarity
import numpy as np


# ─── Algorithm pattern library ────────────────────────────────────────────────

PATTERN_HINTS = {
    "binary_search": {
        "patterns": [r'\bmid\b', r'lo\s*\+\s*hi', r'left\s*\+\s*right', r'bisect'],
        "hint": "Consider using Binary Search — the answer space may be monotonic.",
    },
    "dynamic_programming": {
        "patterns": [r'\bdp\b', r'memo', r'cache', r'lru_cache'],
        "hint": "This problem likely has overlapping subproblems. Try Dynamic Programming (memoisation or tabulation).",
    },
    "two_pointers": {
        "patterns": [r'left\b.*right\b', r'start\b.*end\b', r'\bi\b.*\bj\b'],
        "hint": "A two-pointer or sliding window approach could reduce time complexity.",
    },
    "bfs_dfs": {
        "patterns": [r'\bqueue\b', r'\bdeque\b', r'\bbfs\b', r'\bdfs\b', r'\bstack\b', r'visited'],
        "hint": "Consider graph traversal — BFS for shortest path, DFS for connectivity/cycles.",
    },
    "sorting": {
        "patterns": [r'\.sort\b', r'\bsort\(', r'Arrays\.sort', r'sorted\('],
        "hint": "Sorting the input first might simplify the problem significantly.",
    },
    "hash_map": {
        "patterns": [r'HashMap', r'dict\(', r'\{\s*\}', r'Counter\(', r'map\s*<'],
        "hint": "Use a hash map / frequency counter to achieve O(1) lookups.",
    },
    "recursion": {
        "patterns": [r'\brecurs', r'def.*self\(', r'\w+\s*\(\s*\w*\s*-\s*1'],
        "hint": "Think recursively — can you reduce the problem to a smaller instance of itself?",
    },
    "greedy": {
        "patterns": [r'\bgreedy\b', r'\.max\b', r'\.min\b', r'heapq', r'priority'],
        "hint": "A greedy strategy may work — always picking the locally optimal choice.",
    },
}

GENERAL_HINTS = [
    "Re-read the problem constraints — the input size often hints at the required time complexity.",
    "Draw out a few examples by hand to spot the pattern.",
    "Check your edge cases: empty input, single element, maximum values.",
    "Make sure your solution handles integer overflow correctly.",
    "Verify your loop boundaries — off-by-one errors are the most common source of Wrong Answer.",
]


# ─── Public API ───────────────────────────────────────────────────────────────

def generate_hints(
    failed_code: str,
    language: str,
    accepted_solutions: List[str],
    failed_attempts: int,
) -> Tuple[List[str], Optional[str], Optional[str]]:
    """
    Returns:
        hints                  : list of hint strings
        conceptual_approach    : detected algorithm family in accepted solutions
        similar_pattern        : pattern detected but missing in failed code
    """
    hints: List[str] = []
    conceptual_approach    = None
    similar_pattern_name   = None

    # 1. Detect which algorithmic patterns appear in accepted solutions but NOT in failed code
    if accepted_solutions:
        accepted_combined = " ".join(accepted_solutions)
        for name, data in PATTERN_HINTS.items():
            in_accepted = any(re.search(p, accepted_combined, re.IGNORECASE)
                              for p in data["patterns"])
            in_failed   = any(re.search(p, failed_code,        re.IGNORECASE)
                              for p in data["patterns"])
            if in_accepted and not in_failed:
                hints.append(data["hint"])
                if conceptual_approach is None:
                    conceptual_approach  = name.replace("_", " ").title()
                    similar_pattern_name = name

    # 2. Similarity-based hint: find structural patterns in accepted solutions
    if accepted_solutions:
        similarity, most_similar_code = _most_similar(failed_code, accepted_solutions)
        if similarity > 0.3 and most_similar_code:
            algo = _detect_primary_algorithm(most_similar_code)
            if algo and algo not in hints:
                hints.append(f"The most similar accepted solution uses a {algo} pattern.")

    # 3. General advice based on failure count
    if failed_attempts >= 5:
        hints.append(GENERAL_HINTS[0])
        hints.append(GENERAL_HINTS[4])
    elif failed_attempts >= 3:
        hints.append(GENERAL_HINTS[2])
        hints.append(GENERAL_HINTS[1])

    # Deduplicate while preserving order
    seen = set()
    unique_hints = []
    for h in hints:
        if h not in seen:
            seen.add(h)
            unique_hints.append(h)

    return unique_hints[:5], conceptual_approach, similar_pattern_name


# ─── Private helpers ──────────────────────────────────────────────────────────

def _most_similar(failed_code: str, accepted_solutions: List[str]) -> Tuple[float, Optional[str]]:
    try:
        norm_failed   = normalise(failed_code)
        norm_accepted = [normalise(c) for c in accepted_solutions]
        vectoriser    = TfidfVectorizer(analyzer="word", token_pattern=r"\b\w+\b", sublinear_tf=True)
        all_docs      = norm_accepted + [norm_failed]
        matrix        = vectoriser.fit_transform(all_docs)
        sims          = cosine_similarity(matrix[-1], matrix[:-1]).flatten()
        best_idx      = int(np.argmax(sims))
        return float(sims[best_idx]), accepted_solutions[best_idx]
    except Exception:
        return 0.0, None


def _detect_primary_algorithm(code: str) -> Optional[str]:
    for name, data in PATTERN_HINTS.items():
        if any(re.search(p, code, re.IGNORECASE) for p in data["patterns"]):
            return name.replace("_", " ").title()
    return None

