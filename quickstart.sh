#!/bin/bash
# ═══════════════════════════════════════════════════════════════════════
# AI-Powered Online Judge Assistant — Quick Start Script
# ═══════════════════════════════════════════════════════════════════════

set -e

echo "🚀 AI-POJ Quick Start"
echo "═══════════════════════════════════════════════════════════════════"
echo ""

# ─── Check prerequisites ─────────────────────────────────────────────
echo "📋 Checking prerequisites..."

if ! command -v docker &> /dev/null; then
    echo "❌ Docker not found. Please install Docker Desktop."
    exit 1
fi

if ! command -v docker-compose &> /dev/null; then
    echo "❌ docker-compose not found. Please install docker-compose."
    exit 1
fi

echo "✅ Docker found: $(docker --version)"
echo "✅ Docker Compose found: $(docker-compose --version)"
echo ""

# ─── Setup environment ───────────────────────────────────────────────
echo "⚙️  Setting up environment..."

if [ ! -f .env ]; then
    echo "📝 Creating .env from .env.example..."
    cp .env.example .env

    # Generate random JWT secret
    JWT_SECRET=$(openssl rand -base64 32 2>/dev/null || echo "please_change_this_to_a_random_256bit_key")

    # Update .env with generated secret
    if [[ "$OSTYPE" == "darwin"* ]]; then
        sed -i '' "s|change_me_to_a_long_random_256bit_secret_key_here|$JWT_SECRET|" .env
    else
        sed -i "s|change_me_to_a_long_random_256bit_secret_key_here|$JWT_SECRET|" .env
    fi

    echo "✅ .env created with random JWT secret"
else
    echo "✅ .env already exists"
fi

echo ""

# ─── Generate sample ML training data ────────────────────────────────
echo "🤖 Generating ML training data..."
cd ml-service

if [ ! -f training/dataset/problems.csv ]; then
    python3 training/generate_sample_data.py
    echo "✅ Sample datasets created"
else
    echo "✅ Training datasets already exist"
fi

cd ..
echo ""

# ─── Start services ──────────────────────────────────────────────────
echo "🐳 Starting Docker services..."
echo "   This may take a few minutes on first run..."
echo ""

docker-compose up -d --build

echo ""
echo "⏳ Waiting for services to be ready..."
sleep 10

# ─── Health checks ───────────────────────────────────────────────────
echo ""
echo "🏥 Checking service health..."

# MySQL
if docker-compose exec -T mysql mysqladmin ping -h localhost -u root -prootpassword &> /dev/null; then
    echo "✅ MySQL is ready"
else
    echo "⚠️  MySQL not responding (may still be initializing)"
fi

# Backend
if curl -f http://localhost:8080/actuator/health &> /dev/null; then
    echo "✅ Backend API is ready"
else
    echo "⚠️  Backend API not responding yet"
fi

# ML Service
if curl -f http://localhost:8000/health &> /dev/null; then
    echo "✅ ML Service is ready"
else
    echo "⚠️  ML Service not responding yet"
fi

echo ""

# ─── Success message ─────────────────────────────────────────────────
echo "═══════════════════════════════════════════════════════════════════"
echo "🎉 AI-POJ is starting!"
echo "═══════════════════════════════════════════════════════════════════"
echo ""
echo "📍 Service URLs:"
echo "   Backend API:  http://localhost:8080"
echo "   ML Service:   http://localhost:8000"
echo "   MySQL:        localhost:3306"
echo ""
echo "📖 Quick API Test:"
echo "   # Health check"
echo "   curl http://localhost:8080/actuator/health"
echo ""
echo "   # Register user"
echo "   curl -X POST http://localhost:8080/api/auth/register \\"
echo "     -H 'Content-Type: application/json' \\"
echo "     -d '{\"username\":\"demo\",\"email\":\"demo@test.com\",\"password\":\"password123\"}'"
echo ""
echo "📱 JavaFX Client:"
echo "   cd javafx-client && mvn javafx:run"
echo ""
echo "📊 View logs:"
echo "   docker-compose logs -f"
echo ""
echo "🛑 Stop services:"
echo "   docker-compose down"
echo ""
echo "📚 Documentation:"
echo "   - README.md              - Project overview"
echo "   - ARCHITECTURE.md        - System design"
echo "   - DEVELOPMENT_GUIDE.md   - Implementation roadmap"
echo "   - docs/api-spec.yaml     - OpenAPI specification"
echo ""
echo "═══════════════════════════════════════════════════════════════════"

