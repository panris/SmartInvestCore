#!/bin/bash

# SmartInvest Core - Quick Start Script

set -e

echo "=========================================="
echo "SmartInvest Core - Quick Start"
echo "=========================================="

# Colors
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# Check prerequisites
echo -e "${YELLOW}Checking prerequisites...${NC}"

# Check Java
if ! command -v java &> /dev/null; then
    echo -e "${RED}Error: Java not found. Please install JDK 17+${NC}"
    exit 1
fi
echo -e "${GREEN}✓ Java found: $(java -version 2>&1 | head -n 1)${NC}"

# Check Maven
if ! command -v mvn &> /dev/null; then
    echo -e "${RED}Error: Maven not found. Please install Maven 3.8+${NC}"
    exit 1
fi
echo -e "${GREEN}✓ Maven found: $(mvn -version | head -n 1)${NC}"

# Check Python
if ! command -v python3 &> /dev/null; then
    echo -e "${RED}Error: Python3 not found. Please install Python 3.9+${NC}"
    exit 1
fi
echo -e "${GREEN}✓ Python found: $(python3 --version)${NC}"

# Check MySQL
if ! command -v mysql &> /dev/null; then
    echo -e "${YELLOW}Warning: MySQL client not found. Please ensure MySQL server is running.${NC}"
else
    echo -e "${GREEN}✓ MySQL client found${NC}"
fi

# Check Redis
if ! command -v redis-cli &> /dev/null; then
    echo -e "${YELLOW}Warning: Redis client not found. Please ensure Redis server is running.${NC}"
else
    echo -e "${GREEN}✓ Redis client found${NC}"
fi

echo ""
echo -e "${YELLOW}Setting up environment...${NC}"

# Setup Python virtual environment
echo "Setting up Python virtual environment..."
cd ai-service
if [ ! -d "venv" ]; then
    python3 -m venv venv
fi
source venv/bin/activate
pip install -r requirements.txt
deactivate
cd ..
echo -e "${GREEN}✓ Python environment ready${NC}"

# Build backend
echo ""
echo "Building backend..."
cd backend
mvn clean install -DskipTests
cd ..
echo -e "${GREEN}✓ Backend built successfully${NC}"

# Start services
echo ""
echo -e "${YELLOW}Starting services...${NC}"
echo "Choose startup mode:"
echo "1. Docker Compose (Recommended)"
echo "2. Manual startup"
read -p "Enter choice (1 or 2): " choice

if [ "$choice" == "1" ]; then
    if ! command -v docker-compose &> /dev/null && ! command -v docker compose &> /dev/null; then
        echo -e "${RED}Error: Docker Compose not found${NC}"
        exit 1
    fi

    echo "Starting services with Docker Compose..."
    docker-compose up -d

    echo ""
    echo -e "${GREEN}✓ Services started successfully!${NC}"
    echo ""
    echo "Services:"
    echo "  - Backend API: http://localhost:8080/api"
    echo "  - Swagger UI: http://localhost:8080/api/swagger-ui.html"
    echo "  - AI Service: http://localhost:8001"
    echo "  - AI Service Docs: http://localhost:8001/docs"
    echo "  - MySQL: localhost:3306"
    echo "  - Redis: localhost:6379"
    echo "  - RabbitMQ Management: http://localhost:15672"
    echo ""
    echo "View logs: docker-compose logs -f"
    echo "Stop services: docker-compose down"

elif [ "$choice" == "2" ]; then
    echo ""
    echo -e "${YELLOW}Manual startup instructions:${NC}"
    echo ""
    echo "1. Start MySQL server (port 3306)"
    echo "2. Start Redis server (port 6379)"
    echo "3. Initialize database:"
    echo "   mysql -u root -p < backend/src/main/resources/db/schema.sql"
    echo ""
    echo "4. Start AI Service:"
    echo "   cd ai-service"
    echo "   source venv/bin/activate"
    echo "   uvicorn app.main:app --host 0.0.0.0 --port 8001 --reload"
    echo ""
    echo "5. Start Backend (in new terminal):"
    echo "   cd backend"
    echo "   mvn spring-boot:run"
    echo ""
    echo "6. Access services:"
    echo "   - Backend API: http://localhost:8080/api"
    echo "   - Swagger UI: http://localhost:8080/api/swagger-ui.html"
    echo "   - AI Service: http://localhost:8001"
    echo "   - AI Service Docs: http://localhost:8001/docs"
else
    echo -e "${RED}Invalid choice${NC}"
    exit 1
fi

echo ""
echo -e "${GREEN}Setup complete!${NC}"
echo ""
echo -e "${YELLOW}Note: Remember to configure your Tushare API token in backend/src/main/resources/application.yml${NC}"
