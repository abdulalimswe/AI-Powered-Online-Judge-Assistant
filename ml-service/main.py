"""
AI-Powered Online Judge Assistant — Python FastAPI ML Service
Entry point: registers all routers and exposes /health endpoint.
"""
from fastapi import FastAPI
from routers import analyze, plagiarism, difficulty, hint

app = FastAPI(
    title="AI-POJ ML Service",
    description="Machine learning microservice for code analysis, plagiarism detection, "
                "difficulty prediction, and smart hint generation.",
    version="1.0.0",
)

# Register route modules
app.include_router(analyze.router,     prefix="", tags=["Code Analysis"])
app.include_router(plagiarism.router,  prefix="", tags=["Plagiarism Detection"])
app.include_router(difficulty.router,  prefix="", tags=["Difficulty Prediction"])
app.include_router(hint.router,        prefix="", tags=["Smart Hints"])


@app.get("/health", tags=["Health"])
def health_check():
    return {"status": "ok", "service": "aipoj-ml-service"}

