# StockFlow AI - Smart Inventory System

A comprehensive inventory, billing, and AI-driven predictive supply chain platform designed for modern retail environments.

## Architecture & Tech Stack

This project is a modular, scalable application composed of three distinct services:

1. **Backend (Java / Spring Boot)**
   - **Framework:** Spring Boot 3.2.4 (Java 21)
   - **Database:** PostgreSQL (with Flyway for migrations)
   - **Cache & Async:** Redis, RabbitMQ
   - **Auth:** JWT authentication with role-based access control (RBAC). Tokens are stored in `localStorage` in the frontend.
   - **Features:** Inventory management, PO processing, role-based OTP auth, PDF invoice generation, and WebSocket/STOMP alerts.

2. **Frontend (React / TypeScript)**
   - **Framework:** React 18 + Vite
   - **Styling:** Tailwind CSS + Lucide Icons
   - **State Management & Routing:** React hooks and standard props.
   - **Features:** Real-time dashboards, barcode scanning using `html5-qrcode`, POS checkout interface, responsive analytics UI.

3. **AI Engine (Python / FastAPI)**
   - **Framework:** FastAPI (Python 3.11)
   - **Libraries:** scikit-learn, pandas
   - **Features:** Demand forecasting, auto-restock predictions. Connected to backend via HTTP and RabbitMQ.

## Features

- **Real-Time Point of Sale (POS):** Barcode scanner integration for rapid checkout.
- **AI Forecasting:** Predicts future sales based on historical data using scikit-learn models.
- **Smart Re-ordering:** Automatically triggers purchase order drafts when stock hits minimum thresholds.
- **Multi-Role Support:** Isolated roles for Admin, Manager, Staff, and Cashier.
- **Containerized Infrastructure:** All services run securely on isolated Docker networks without exposing internal database ports.

## Getting Started

### Prerequisites

- Docker and Docker Compose
- Java 21 (for backend development)
- Node.js 18+ (for frontend development)

### Running with Docker (Recommended)

1. Rename or copy `.env.example` to `.env` (already provided in the repository).
2. Build and start the cluster:

   ```bash
   docker-compose up -d --build
   ```

3. The system relies on built-in Docker healthchecks to ensure correct startup order.

### Accessing the System

- **Frontend Dashboard:** <http://localhost:3000>
- **Backend API:** <http://localhost:8080/api>
- **MailHog (SMTP UI):** <http://localhost:8025> (to view OTP emails)
- **RabbitMQ Management:** <http://localhost:15672> (Not exposed to host by default for security, modify compose file if needed)

---

## 🛠 Tech Stack

| Domain | Technology | Description |
|---|---|---|
| **Backend Core** | Java 21, Spring Boot 3, Hibernate / JPA | Modular backend architecture |
| **Security** | Spring Security, JWT (JSON Web Tokens), BCrypt | Secured APIs and Session validation |
| **Messaging & Cache** | RabbitMQ, Redis Cache | Event-driven architecture and query performance caching |
| **Database** | PostgreSQL (Relational DB), Flyway Migrations | Robust transactions, indexes, and schema auditing |
| **Frontend UI** | React.js, TypeScript, Tailwind CSS | Futuristic, responsive administration dashboard |
| **State & Fetch** | React Hooks, Axios | Application state management and REST API client |
| **AI Engine** | Python 3.11, FastAPI, Scikit-Learn | Real-time demand forecasting microservice |
| **Orchestration** | Docker, Docker Compose | Fully containerized environment for instant bootup |
| **CI/CD** | GitHub Actions | Automated build, lint, and verification tests |

---

## 🏗 System Architecture

StockFlow AI follows a **Modular Monolith** pattern in Spring Boot 3, communicating with the AI microservice via REST APIs and exchanging messages asynchronously through RabbitMQ queues:

```
[React Frontend] <--- WebSocket / REST ---> [Spring Boot Backend] <---> [PostgreSQL DB]
                                                     |
                                            RabbitMQ / REST
                                                     v
                                            [FastAPI AI Service]
```

---

## 🚀 Getting Started

### Prerequisites

- [Docker & Docker Compose](https://www.docker.com/products/docker-desktop/) installed on your machine.
- Java 21 JDK (if running backend locally without Docker).
- Node.js v20+ (if running frontend locally).
- Python 3.11 (if running AI model locally).

### Running the Entire Stack (Recommended)

You can launch the complete ecosystem with a single command:

```bash
docker-compose up --build -d
```

This starts all services:

- **Postgres Database:** Internal network only
- **Redis Cache:** Internal network only
- **RabbitMQ Manager:** Internal network only (User: `stockflow_user`, Pass: `stockflow_password`)
- **MailHog (SMTP Web UI):** Internal network only
- **FastAPI AI Server:** `localhost:8000`
- **Spring Boot Backend:** `localhost:8080` (Swagger UI: `http://localhost:8080/swagger-ui/index.html`)
- **React Frontend Dashboard:** `http://localhost:3000`

---

## 📂 Project Structure

```
smart-inventory-system/
├── stockflow-backend/         # Java 21 Spring Boot 3 Engine
├── stockflow-frontend/        # React, TS, Tailwind POS & Dashboard
├── stockflow-ai/              # Python FastAPI AI predictions
├── docker-compose.yml         # Container configuration
└── .github/workflows/         # Automation workflows
```

---

## 🔒 Security Practices

- **Password Hashing:** BCrypt hashing with custom rounds.
- **SQL Injection Prevention:** Structured Query Language queries are fully parameterized via Spring Data JPA.
- **XSS & CSRF Mitigation:** Security Headers enabled via Spring Security. Note: JWTs are currently stored in `localStorage` which exposes them to XSS risks. In a production environment, HTTP-only cookies should be used.
- **CORS Configuration:** Explicit origin-restricted CORS mappings.
- **Auditing:** Spring Data JPA `@CreatedDate` and `@LastModifiedDate` audit logging for key entities.

---

## 📄 License

This project is open-source and available under the [MIT License](LICENSE).
