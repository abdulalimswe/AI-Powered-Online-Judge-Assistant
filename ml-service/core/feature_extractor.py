"""
Code Feature Extractor.

Extracts a rich numeric feature vector from raw source code for use in:
  - ML-based code quality scoring
  - Difficulty prediction
  - Bug risk estimation

Supports: Java, C++, Python (language-agnostic heuristics + regex).
"""
import re
from typing import Dict, Any


# ─── Language-specific keyword sets ──────────────────────────────────────────

LOOP_PATTERNS = {
    "JAVA":   [r'\bfor\b', r'\bwhile\b', r'\bdo\b'],
    "CPP":    [r'\bfor\b', r'\bwhile\b', r'\bdo\b'],
    "PYTHON": [r'\bfor\b', r'\bwhile\b'],
}

CONDITION_PATTERNS = {
    "JAVA":   [r'\bif\b', r'\belse\b', r'\bswitch\b', r'\bcase\b', r'\?\s*\w'],
    "CPP":    [r'\bif\b', r'\belse\b', r'\bswitch\b', r'\bcase\b', r'\?\s*\w'],
    "PYTHON": [r'\bif\b', r'\belif\b', r'\belse\b'],
}

FUNCTION_PATTERNS = {
    "JAVA":   [r'\b(public|private|protected|static).*\w+\s*\('],
    "CPP":    [r'\w+\s+\w+\s*\([^)]*\)\s*\{'],
    "PYTHON": [r'^\s*def\s+\w+\s*\('],
}

RECURSION_INDICATORS = [r'\brecurs', r'self\s*\(', r'\w+\s*\(\s*\w*\s*-\s*1']


def extract_features(source_code: str, language: str) -> Dict[str, Any]:
    """
    Extract numeric features from source code.
    Returns a dictionary suitable for use as an ML feature vector.
    """
    lang = language.upper()
    code = _strip_comments(source_code, lang)
    lines = code.splitlines()

    loc    = len(lines)
    sloc   = sum(1 for l in lines if l.strip())  # non-blank lines

    loop_count      = _count_patterns(code, LOOP_PATTERNS.get(lang, LOOP_PATTERNS["PYTHON"]))
    condition_count = _count_patterns(code, CONDITION_PATTERNS.get(lang, CONDITION_PATTERNS["PYTHON"]))
    function_count  = _count_patterns(code, FUNCTION_PATTERNS.get(lang, FUNCTION_PATTERNS["PYTHON"]))
    nesting_depth   = _compute_max_nesting(code, lang)
    cyclomatic      = _compute_cyclomatic_complexity(code)
    has_recursion   = int(any(re.search(p, code, re.IGNORECASE) for p in RECURSION_INDICATORS))

    # Token-level stats
    tokens          = re.findall(r'\b\w+\b', code)
    unique_ids      = len(set(tokens))
    total_tokens    = len(tokens)

    # Derived quality signals
    avg_line_length = sum(len(l) for l in lines) / max(loc, 1)

    features = {
        "loc":                   loc,
        "sloc":                  sloc,
        "loop_count":            loop_count,
        "condition_count":       condition_count,
        "function_count":        function_count,
        "nesting_depth":         nesting_depth,
        "cyclomatic_complexity": cyclomatic,
        "has_recursion":         has_recursion,
        "unique_identifiers":    unique_ids,
        "total_tokens":          total_tokens,
        "avg_line_length":       round(avg_line_length, 2),
        "language":              lang,
    }
    return features


def compute_scores(features: Dict[str, Any]) -> Dict[str, float]:
    """
    Derive higher-level scores from raw features.
    These are heuristic formulas; in production replace with trained ML model outputs.

    Returns:
        bug_risk_probability : 0.0 – 1.0
        code_quality_score   : 0 – 100
        complexity_score     : 0 – 100
    """
    nesting   = features.get("nesting_depth", 0)
    cyclo     = features.get("cyclomatic_complexity", 1)
    loc       = features.get("loc", 1)
    loops     = features.get("loop_count", 0)
    avg_len   = features.get("avg_line_length", 40)

    # Bug risk: high nesting + high cyclomatic + long lines → higher risk
    bug_risk = min(1.0, (nesting * 0.1 + cyclo * 0.05 + max(0, avg_len - 80) * 0.005))

    # Quality: penalise very long functions, extreme nesting, low SLOC:LOC ratio
    sloc_ratio  = features.get("sloc", loc) / max(loc, 1)
    quality     = 100.0
    quality    -= min(30, nesting * 5)
    quality    -= min(20, max(0, cyclo - 10) * 2)
    quality    -= min(10, max(0, avg_len - 80) * 0.2)
    quality    += min(10, sloc_ratio * 10)
    quality     = max(0.0, min(100.0, quality))

    # Complexity: based on cyclomatic, nesting, loops
    complexity = min(100.0, cyclo * 3 + nesting * 5 + loops * 2)

    return {
        "bug_risk_probability": round(bug_risk, 4),
        "code_quality_score":   round(quality, 2),
        "complexity_score":     round(complexity, 2),
    }


# ─── Private helpers ──────────────────────────────────────────────────────────

def _strip_comments(code: str, lang: str) -> str:
    """Remove single-line and block comments."""
    if lang in ("JAVA", "CPP"):
        code = re.sub(r'/\*.*?\*/', '', code, flags=re.DOTALL)
        code = re.sub(r'//.*', '', code)
    elif lang == "PYTHON":
        code = re.sub(r'#.*', '', code)
        code = re.sub(r'""".*?"""', '', code, flags=re.DOTALL)
        code = re.sub(r"'''.*?'''", '', code, flags=re.DOTALL)
    return code


def _count_patterns(code: str, patterns: list) -> int:
    count = 0
    for p in patterns:
        count += len(re.findall(p, code))
    return count


def _compute_max_nesting(code: str, lang: str) -> int:
    """Estimate maximum nesting depth via brace/indent counting."""
    if lang in ("JAVA", "CPP"):
        max_depth = depth = 0
        for ch in code:
            if ch == '{':
                depth += 1
                max_depth = max(max_depth, depth)
            elif ch == '}':
                depth = max(0, depth - 1)
        return max_depth
    else:  # Python — use indentation
        max_depth = 0
        for line in code.splitlines():
            stripped = line.lstrip()
            if stripped:
                indent = len(line) - len(stripped)
                depth  = indent // 4
                max_depth = max(max_depth, depth)
        return max_depth


def _compute_cyclomatic_complexity(code: str) -> int:
    """
    Cyclomatic complexity = number of branch points + 1.
    Branch points: if, elif, else, for, while, case, catch, &&, ||, ?
    """
    branch_patterns = [
        r'\bif\b', r'\belif\b', r'\belse\b',
        r'\bfor\b', r'\bwhile\b', r'\bdo\b',
        r'\bcase\b', r'\bcatch\b',
        r'&&', r'\|\|', r'\?(?!:)',
    ]
    count = 1  # baseline
    for p in branch_patterns:
        count += len(re.findall(p, code))
    return count

