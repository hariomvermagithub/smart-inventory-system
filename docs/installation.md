# StockFlow AI — Local Development Setup Guide

Follow these steps to set up the StockFlow AI ecosystem on your local machine for active development.

---

## Prerequisites
Before starting, ensure you have the following installed:
*   **Java Development Kit (JDK) 21**
*   **Maven 3.8+**
*   **Node.js 18+ & npm**
*   **Python 3.10+ & pip**
*   **Docker Desktop** (used to host local backing infrastructure like Postgres, Redis, and RabbitMQ)

---

## 1. Backing Infrastructure Setup

Instead of running all 7 services in containers (which can be heavy), you can run just the backing infrastructure (databases and message brokers) in Docker, and run your code locally in your IDEs.

1.  **Start Infrastructure Services**:
    In the project root folder, run:
    ```bash
    docker compose up postgres redis rabbitmq mailhog -d
    ```
    This launches:
    *   **PostgreSQL** at `localhost:5432`
    *   **Redis** at `localhost:6379`
    *   **RabbitMQ** at `localhost:5672` (Console: `http://localhost:15672` - guest/guest)
    *   **MailHog** at `localhost:1025` (Web GUI: `http://localhost:8025`)

---

## 2. Backend Setup (Spring Boot)

1.  **Navigate to backend directory**:
    ```bash
    cd stockflow-backend
    ```
2.  **Verify DB migrations execute successfully**:
    When the backend starts, Flyway will automatically run migrations in `src/main/resources/db/migration` against the PostgreSQL database container.
3.  **Compile & Run Unit Tests**:
    ```bash
    mvn clean test
    ```
4.  **Run Spring Boot**:
    ```bash
    mvn spring-boot:run
    ```
    The server will start at `http://localhost:8080`.
    *   **Swagger API Docs**: `http://localhost:8080/swagger-ui.html`

---

## 3. AI Service Setup (Python FastAPI)

1.  **Navigate to AI directory**:
    ```bash
    cd stockflow-ai
    ```
2.  **Create a Virtual Environment**:
    ```bash
    python -m venv venv
    # Activate on Windows:
    .\venv\Scripts\activate
    # Activate on Mac/Linux:
    source venv/bin/activate
    ```
3.  **Install Dependencies**:
    ```bash
    pip install -r requirements.txt
    ```
4.  **Run FastAPI**:
    ```bash
    uvicorn main:app --reload --port 8000
    ```
    The AI microservice will start at `http://localhost:8000`.

---

## 4. Frontend Setup (React & Vite)

1.  **Navigate to frontend directory**:
    ```bash
    cd stockflow-frontend
    ```
2.  **Install dependencies**:
    ```bash
    npm install
    ```
3.  **Run Development Server**:
    ```bash
    npm run dev
    ```
    The React UI will launch at `http://localhost:3000`.

---

## Verification checklist
1.  Open `http://localhost:3000` in your web browser.
2.  Register a new user (default role is Cashier).
3.  Log in. You should see the executive dashboard (populating with simulated data).
4.  Click on the **POS Billing** screen. Try scanning a barcode or typing a product ID to process a checkout.
5.  Check MailHog at `http://localhost:8025` to verify the generated GST PDF invoice has been emailed successfully.
