# 🤖 AI-Powered Online Judge Assistant

> A production-grade competitive programming judge extended with AI/ML capabilities — code analysis, plagiarism detection, difficulty prediction, and smart hints.

![Architecture](docs/diagrams/architecture.png)

---

## 📐 System Architecture

```
┌──────────────────────────────────────────────────────────────────┐
│                    JavaFX Desktop Client                          │
│  Login | Problems | Code Editor | Results | AI Feedback Panel    │
└──────────────────────┬───────────────────────────────────────────┘
                       │  REST/JSON  (HTTP :8080)
┌──────────────────────▼───────────────────────────────────────────┐
│               Spring Boot Backend  (:8080)                        │
│  ┌─────────────┐ ┌──────────────┐ ┌───────────┐ ┌────────────┐  │
│  │User Module  │ │Problem Module│ │Submission │ │AI Gateway  │  │
│  │JWT Auth     │ │CRUD + Tags   │ │+ Execution│ │(ML Proxy)  │  │
│  └─────────────┘ └──────────────┘ └─────┬─────┘ └─────┬──────┘  │
└──────────────────────────────────────────┼─────────────┼─────────┘
                       │  JDBC            │             │  REST/JSON (:8000)
            ┌──────────▼──────────┐        │  ┌──────────▼─────────────────┐
            │   MySQL  (:3306)    │        │  │  Python FastAPI ML Service  │
            │  users, problems,   │        │  │  /analyze  /plagiarism      │
            │  submissions,       │  Docker│  │  /difficulty  /hint         │
            │  ai_analysis        │  Sandbox  │  Scikit-learn | NLTK | TF-IDF│
            └─────────────────────┘        │  └────────────────────────────┘
                                   ┌───────▼──────┐
                                   │ Docker Sandbox│
                                   │ (code exec)  │
                                   └──────────────┘
```

---

## 🧩 Core Modules

| Module | Description |
|--------|-------------|
| **User Management** | Registration, JWT login, ADMIN/USER roles |
| **Problem Management** | CRUD problems, test cases, difficulty labels |
| **Submission System** | Submit code, store results, link to AI analysis |
| **Code Execution Engine** | Compile + run Java/C++/Python in Docker sandbox; return verdict |
| **AI Code Analysis** | Extract features (LOC, loops, depth, complexity) → ML service |
| **Plagiarism Detection** | TF-IDF + cosine similarity across submissions |
| **Difficulty Predictor** | Random Forest on submission stats + code features |
| **Smart Hint Generator** | Analyze failed submissions → conceptual hints |

---

## 🚀 Quick Start

### Prerequisites
- Docker & Docker Compose
- Java 21+, Maven 3.9+ (for local dev)
- Python 3.11+ (for local ML dev)

### Run with Docker Compose
```bash
cp .env.example .env
# Edit .env with your secrets
docker-compose up --build
```

Services:
- Spring Boot API → http://localhost:8080
- ML Service → http://localhost:8000
- MySQL → localhost:3306

### Run Backend Locally
```bash
cd backend
mvn spring-boot:run
```

### Run ML Service Locally
```bash
cd ml-service
pip install -r requirements.txt
uvicorn main:app --reload --port 8000
```

### Run JavaFX Client Locally
```bash
cd javafx-client
mvn javafx:run
```

---

## 📁 Project Structure

```
AI-Powered-Online-Judge-Assistant/
├── README.md
├── ARCHITECTURE.md
├── docker-compose.yml
├── .env.example
├── backend/                    ← Spring Boot (Java 21, Maven)
│   ├── src/main/java/com/aipoj/
│   │   ├── AiPojApplication.java
│   │   ├── config/             ← Security, CORS, beans
│   │   ├── user/               ← Auth + user management
│   │   ├── problem/            ← Problem + test case CRUD
│   │   ├── submission/         ← Submissions + verdict
│   │   ├── execution/          ← Docker sandbox execution
│   │   ├── ai/                 ← AI gateway (proxy to ML)
│   │   └── common/             ← JWT, exceptions, responses
│   └── src/main/resources/
│       ├── application.yml
│       └── db/migration/       ← Flyway SQL migrations
├── javafx-client/              ← JavaFX Desktop App (Maven)
│   └── src/main/java/com/aipoj/client/
│       ├── controller/         ← FXML controllers
│       ├── service/            ← API HTTP clients
│       └── model/              ← DTOs
├── ml-service/                 ← Python FastAPI ML microservice
│   ├── main.py
│   ├── routers/                ← analyze, plagiarism, difficulty, hint
│   ├── core/                   ← feature extractor, plagiarism engine
│   ├── training/               ← model training scripts
│   └── schemas/                ← Pydantic models
├── docs/
│   ├── api-spec.yaml           ← OpenAPI 3 specification
│   └── db-schema.sql
└── .github/workflows/          ← CI/CD pipelines
```

---

## 🗄️ Database Schema

See [`docs/db-schema.sql`](docs/db-schema.sql) for full schema.

Key tables: `users` · `problems` · `test_cases` · `submissions` · `ai_analysis` · `user_problem_stats`

---

## 🌐 REST API

See [`docs/api-spec.yaml`](docs/api-spec.yaml) for full OpenAPI spec.

| Group | Endpoints |
|-------|-----------|
| Auth | `POST /api/auth/register` · `POST /api/auth/login` |
| Problems | `GET/POST /api/problems` · `GET/PUT/DELETE /api/problems/{id}` |
| Submissions | `POST /api/submissions` · `GET /api/submissions/{id}` |
| AI | `GET /api/ai/analysis/{id}` · `GET /api/ai/plagiarism/{id}` · `GET /api/ai/hint/{id}` |

---

## 🤖 ML Service Endpoints

| Endpoint | Description |
|----------|-------------|
| `POST /analyze` | Code feature extraction + quality scoring |
| `POST /plagiarism` | TF-IDF cosine similarity check |
| `POST /difficulty` | Predict difficulty label |
| `POST /hint` | Generate smart hints |

---

## 🧠 ML Pipeline

1. **Feature Extraction** — LOC, nesting depth, cyclomatic complexity, keyword frequency
2. **TF-IDF Vectorization** — tokenize code, build term-document matrix
3. **Cosine Similarity** — pairwise similarity for plagiarism detection
4. **Random Forest Classifier** — predict difficulty from feature vectors
5. **Hint Generation** — rule-based + similarity search against accepted solutions

Train models:
```bash
cd ml-service/training
python train_difficulty.py
python train_tfidf.py
```

---

## 🐳 Docker Services

| Service | Image | Port |
|---------|-------|------|
| `mysql` | mysql:8 | 3306 |
| `backend` | custom (OpenJDK 21) | 8080 |
| `ml-service` | custom (Python 3.11) | 8000 |

---

## 🗺️ Development Roadmap

| Phase | Focus | Status |
|-------|-------|--------|
| Phase 1 | DB schema + JWT auth | ✅ Scaffolded |
| Phase 2 | Problem CRUD + Execution Engine | ✅ Scaffolded |
| Phase 3 | ML Service + Training | ✅ Scaffolded |
| Phase 4 | AI Gateway Integration | ✅ Scaffolded |
| Phase 5 | JavaFX Client | ✅ Scaffolded |
| Phase 6 | DevOps + CI/CD | ✅ Scaffolded |

---

## 🛠️ Tech Stack

| Layer | Technology |
|-------|-----------|
| Backend | Java 21, Spring Boot 3, Spring Security, Spring Data JPA |
| Database | MySQL 8, Flyway migrations |
| ML Service | Python 3.11, FastAPI, Scikit-learn, NLTK, TF-IDF |
| Desktop Client | JavaFX 21 |
| Auth | JWT (jjwt) |
| DevOps | Docker, Docker Compose, GitHub Actions |
| Build | Maven (Java), pip/requirements.txt (Python) |

---

## 👤 Author

Built as a portfolio project demonstrating full-stack + ML engineering skills.

