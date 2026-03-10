# System Architecture — AI-Powered Online Judge Assistant

## Overview

This system follows a **three-tier + ML sidecar** architecture. A JavaFX desktop client communicates with a Spring Boot REST backend, which stores data in MySQL and delegates AI/ML tasks to a Python FastAPI microservice.

---

## Component Responsibilities

### 1. JavaFX Desktop Client
- Renders all UI screens (login, problem list, code editor, results, admin panel)
- Communicates exclusively via HTTP REST to Spring Boot (`localhost:8080`)
- Displays AI feedback panel after submission: verdict, plagiarism score, difficulty prediction, hints

### 2. Spring Boot Backend
- **User Module**: Registration, JWT authentication, role-based access (ADMIN/USER)
- **Problem Module**: Problem CRUD, test case management, difficulty labels
- **Submission Module**: Accept code submissions, trigger execution, store results
- **Execution Engine**: Spawn Docker sandbox containers per submission (time/memory limited, no network)
- **AI Gateway**: Async proxy to Python ML service; stores results in `ai_analysis` table
- **Common**: Global exception handling, JWT filter, standardized `ApiResponse<T>` wrapper

### 3. MySQL Database
- Single source of truth for all persistent data
- Accessed only by Spring Boot (ML service is stateless, receives data via POST)
- Flyway manages schema migrations

### 4. Python FastAPI ML Service
- Stateless microservice — all state in MySQL, accessed through Spring Boot
- `/analyze`: Extract code features and return quality/complexity metrics
- `/plagiarism`: TF-IDF + cosine similarity against provided corpus of submissions
- `/difficulty`: Load sklearn Random Forest model, predict difficulty from feature vector
- `/hint`: Rule-based + similarity-based conceptual hint generation

---

## Data Flow: Code Submission

```
1. User submits code via JavaFX client
   POST /api/submissions  { problemId, language, sourceCode }

2. Spring Boot – SubmissionService:
   a. Save submission record (status=PENDING)
   b. Launch Docker sandbox → compile + run against test cases
   c. Record verdict (AC/WA/TLE/CE/MLE) and runtime/memory
   d. Trigger async AI analysis (@Async)

3. AI Analysis (async):
   a. Extract basic features in Java (LOC, language)
   b. POST to ml-service /analyze → { bugRisk, qualityScore, complexityScore }
   c. POST to ml-service /plagiarism with [all prior submissions for problem]
   d. POST to ml-service /difficulty with problem stats
   e. POST to ml-service /hint if user has ≥3 failed attempts
   f. Persist all results to ai_analysis table

4. Client polls GET /api/submissions/{id} → verdict + AI report
```

---

## Security Design

- Passwords stored as BCrypt hashes (never plaintext)
- JWT tokens: signed with HS256, 24h expiry, contain userId + role
- All `/api/**` endpoints require valid JWT except `/api/auth/**`
- ADMIN role required for: problem creation/edit/delete, viewing all submissions
- Code execution sandboxes: Docker containers with:
  - CPU quota: 1 core
  - Memory limit: 256MB
  - No network access (`--network none`)
  - Read-only filesystem (except /tmp)
  - Killed after time limit + 2s buffer

---

## Async Strategy

Submission verdict is returned **synchronously** (user waits for execution, typically <5s).
AI analysis results are computed **asynchronously** after verdict.
Client polls `GET /api/ai/analysis/{submissionId}` — returns `{ status: "PENDING" | "COMPLETE", ... }`.

This keeps P99 submission latency low while enabling rich AI feedback.

---

## ML Model Details

### Difficulty Predictor
- **Algorithm**: `GradientBoostingClassifier` (Scikit-learn)
- **Features**: avg_runtime_ms, acceptance_rate, avg_loc, avg_nesting_depth, avg_cyclomatic_complexity, avg_loop_count
- **Labels**: EASY / MEDIUM / HARD
- **Training**: ~10k labeled problems from public datasets
- **Serialized**: `models/difficulty_classifier.pkl`

### Plagiarism Engine
- **Algorithm**: TF-IDF vectorization + cosine similarity
- **Normalization**: strip comments → normalize whitespace → rename variables → lowercase
- **Vectorizer**: `TfidfVectorizer(analyzer='word', ngram_range=(1,2), sublinear_tf=True)`
- **Threshold**: flag if similarity > 0.85
- **Enhancement**: AST-level token sequence comparison for deeper structural analysis

### Code Feature Extractor
- Lines of code (LOC / SLOC)
- Cyclomatic complexity (branch count + 1)
- Max nesting depth (track indentation / brace depth)
- Loop count (for/while/do-while)
- Condition count (if/elif/else/switch/ternary)
- Function/method count
- Unique identifier count
- Keyword frequency vector

---

## Scalability Notes

| Concern | Current Design | Production Upgrade |
|---------|---------------|-------------------|
| Execution queue | Synchronous per-request | Add RabbitMQ/Kafka submission queue |
| ML service scale | Single instance | Horizontal scale behind nginx load balancer |
| Database | Single MySQL | Read replica + connection pool (HikariCP already in Spring Boot) |
| Auth | JWT stateless | Add Redis token blacklist for logout |
| Code storage | DB LONGTEXT | Move source code to S3/object store |

