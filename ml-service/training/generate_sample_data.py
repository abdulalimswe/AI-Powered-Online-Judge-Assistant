"""
Sample Dataset Generator
=========================
Generates synthetic training data for the difficulty predictor when
real labelled data is not yet available.

Usage:
    python training/generate_sample_data.py

Output:
    training/dataset/problems.csv         (difficulty predictor)
    training/dataset/submissions.csv      (TF-IDF corpus)
"""
import os
import csv
import random

DATASET_DIR = os.path.join(os.path.dirname(__file__), "dataset")
os.makedirs(DATASET_DIR, exist_ok=True)

random.seed(42)


def generate_problems(n: int = 500):
    path = os.path.join(DATASET_DIR, "problems.csv")
    fieldnames = [
        "avg_runtime_ms", "acceptance_rate", "avg_loc",
        "avg_nesting_depth", "avg_cyclomatic_complexity",
        "avg_loop_count", "total_submissions", "label",
    ]
    with open(path, "w", newline="") as f:
        w = csv.DictWriter(f, fieldnames=fieldnames)
        w.writeheader()
        for _ in range(n):
            # Simulate easy problems
            if random.random() < 0.33:
                row = dict(
                    avg_runtime_ms           = random.uniform(50, 300),
                    acceptance_rate          = random.uniform(0.55, 0.95),
                    avg_loc                  = random.randint(10, 40),
                    avg_nesting_depth        = random.randint(1, 2),
                    avg_cyclomatic_complexity= random.randint(1, 5),
                    avg_loop_count           = random.randint(0, 2),
                    total_submissions        = random.randint(50, 2000),
                    label                    = "EASY",
                )
            # Simulate medium problems
            elif random.random() < 0.66:
                row = dict(
                    avg_runtime_ms           = random.uniform(200, 800),
                    acceptance_rate          = random.uniform(0.30, 0.60),
                    avg_loc                  = random.randint(30, 100),
                    avg_nesting_depth        = random.randint(2, 4),
                    avg_cyclomatic_complexity= random.randint(5, 15),
                    avg_loop_count           = random.randint(1, 4),
                    total_submissions        = random.randint(100, 5000),
                    label                    = "MEDIUM",
                )
            # Simulate hard problems
            else:
                row = dict(
                    avg_runtime_ms           = random.uniform(600, 2000),
                    acceptance_rate          = random.uniform(0.05, 0.30),
                    avg_loc                  = random.randint(80, 300),
                    avg_nesting_depth        = random.randint(3, 7),
                    avg_cyclomatic_complexity= random.randint(12, 30),
                    avg_loop_count           = random.randint(3, 8),
                    total_submissions        = random.randint(200, 10000),
                    label                    = "HARD",
                )
            w.writerow({k: round(v, 4) if isinstance(v, float) else v
                        for k, v in row.items()})
    print(f"Generated {n} problem rows → {path}")


SAMPLE_SOLUTIONS = [
    # Sorting
    "public static void main(String[] args) {\n  int[] arr = {5,3,1,4,2};\n  Arrays.sort(arr);\n  System.out.println(Arrays.toString(arr));\n}",
    # Binary search
    "def binary_search(arr, target):\n    lo, hi = 0, len(arr) - 1\n    while lo <= hi:\n        mid = (lo + hi) // 2\n        if arr[mid] == target: return mid\n        elif arr[mid] < target: lo = mid + 1\n        else: hi = mid - 1\n    return -1",
    # DP
    "int[] dp = new int[n+1];\ndp[0] = 1;\nfor (int i = 1; i <= n; i++) {\n  for (int j = 0; j < i; j++) {\n    dp[i] += dp[j];\n  }\n}",
    # BFS
    "from collections import deque\ndef bfs(graph, start):\n    visited = set()\n    queue = deque([start])\n    while queue:\n        node = queue.popleft()\n        if node not in visited:\n            visited.add(node)\n            queue.extend(graph[node])",
]


def generate_submissions(n: int = 200):
    path = os.path.join(DATASET_DIR, "submissions.csv")
    fieldnames = ["submission_id", "source_code", "language", "verdict"]
    langs = ["JAVA", "PYTHON", "CPP"]
    with open(path, "w", newline="") as f:
        w = csv.DictWriter(f, fieldnames=fieldnames)
        w.writeheader()
        for i in range(n):
            base = random.choice(SAMPLE_SOLUTIONS)
            # Simple variation: add comment noise
            noise = f"// attempt {i}\n" if random.random() > 0.5 else ""
            w.writerow(dict(
                submission_id = i + 1,
                source_code   = noise + base,
                language      = random.choice(langs),
                verdict       = "ACCEPTED" if random.random() > 0.3 else "WRONG_ANSWER",
            ))
    print(f"Generated {n} submission rows → {path}")


if __name__ == "__main__":
    generate_problems(500)
    generate_submissions(200)
    print("Sample datasets ready. Run train_difficulty.py and train_tfidf.py next.")

