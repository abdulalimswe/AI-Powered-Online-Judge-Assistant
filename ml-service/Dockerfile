# ─── Stage 1: Build ───────────────────────────────────────────────
FROM python:3.11-slim AS build
WORKDIR /app
COPY requirements.txt .
RUN pip install --no-cache-dir --upgrade pip \
 && pip install --no-cache-dir -r requirements.txt

# ─── Stage 2: Runtime ─────────────────────────────────────────────
FROM python:3.11-slim
WORKDIR /app
# Non-root user
RUN addgroup --system aipoj && adduser --system --ingroup aipoj aipoj
COPY --from=build /usr/local/lib/python3.11/site-packages /usr/local/lib/python3.11/site-packages
COPY --from=build /usr/local/bin /usr/local/bin
COPY . .
# Models directory (mounted as volume in docker-compose)
RUN mkdir -p /app/models && chown -R aipoj:aipoj /app
USER aipoj
EXPOSE 8000
CMD ["uvicorn", "main:app", "--host", "0.0.0.0", "--port", "8000"]

