# StockFlow AI — Deployment Guide

This guide details instructions for launching the StockFlow AI ecosystem in development, staging, or production environments.

---

## 1. Multi-Container Orchestration (Docker Compose)

StockFlow AI provides a comprehensive `docker-compose.yml` file located in the project root. This orchestrates all 7 subsystems, setting up internal networking and volume mounts.

### Subsystems Stack
1.  **PostgreSQL (`postgres:16`)**: Data persistence layer. Port `5432`.
2.  **Redis (`redis:7-alpine`)**: Caching layer. Port `6379`.
3.  **RabbitMQ (`rabbitmq:3-management`)**: Message broker. Ports `5672` (AMQP) & `15672` (Mgmt Console).
4.  **MailHog (`mailhog/mailhog`)**: SMTP capture console for test receipts. Ports `1025` (SMTP) & `8025` (Web GUI).
5.  **FastAPI AI Service (`stockflow-ai`)**: Port `8000`.
6.  **Spring Boot Backend (`stockflow-backend`)**: Port `8080`.
7.  **React Frontend (`stockflow-frontend`)**: Port `3000`.

### Orchestration Commands

To build and run the entire stack in the background:
```bash
docker compose up --build -d
```

To view rolling logs:
```bash
docker compose logs -f
```

To stop all containers and retain data volumes:
```bash
docker compose down
```

To stop containers and wipe volumes (hard reset):
```bash
docker compose down -v
```

---

## 2. Cloud Deployment (AWS EC2 / VPS)

### Prerequisites
*   Ubuntu 22.04 LTS instance with at least 4GB RAM (recommended).
*   Docker & Docker Compose installed.
*   Domain name pointing to your EC2 elastic IP.

### Deployment Walkthrough
1.  **Clone the Repository**:
    ```bash
    git clone https://github.com/yourusername/stockflow-ai.git /var/www/stockflow-ai
    cd /var/www/stockflow-ai
    ```
2.  **Generate Production Secrets**:
    *   Create a `.env` file containing database passwords and JWT secrets:
    ```env
    DB_PASSWORD=prod_secure_pass_99
    JWT_SECRET=super_secret_signing_key_at_least_512_bits_long...
    SPRING_PROFILES_ACTIVE=prod
    ```
3.  **Spin up containers**:
    ```bash
    docker compose -f docker-compose.yml -f docker-compose.prod.yml up -d --build
    ```
4.  **Install NGINX & SSL Certificates (Certbot)**:
    Configure Nginx on the host system to route traffic from port `80` / `443` into frontend (port `3000`) and backend (port `8080`).

---

## 3. Serverless Deployment (Render / Railway)

If deploying to serverless platforms instead of Docker Compose:

### Backend (Spring Boot)
*   **Service Type**: Web Service
*   **Build Command**: `./mvnw clean package -DskipTests`
*   **Start Command**: `java -jar target/stockflow-backend-0.0.1-SNAPSHOT.jar`
*   **Environment Variables**:
    *   `SPRING_DATASOURCE_URL`: Points to your production PostgreSQL connection string.
    *   `SPRING_RABBITMQ_HOST`: URL of your managed RabbitMQ instance (e.g. CloudAMQP).
    *   `SPRING_DATA_REDIS_HOST`: URL of your managed Redis instance.

### AI Service (FastAPI)
*   **Service Type**: Web Service
*   **Build Command**: `pip install -r requirements.txt`
*   **Start Command**: `uvicorn main:app --host 0.0.0.0 --port $PORT`

### Frontend (React)
*   **Service Type**: Static Site (or Web Service if deploying containerized Nginx)
*   **Build Command**: `npm run build`
*   **Publish Directory**: `dist`
*   **Rewrite Rules**: Set all fallback routes to redirect to `index.html` to support client-side React Router.
