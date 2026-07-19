# IntelliClaim

**AI-augmented loan origination and claims processing platform.**

IntelliClaim is a cloud-native microservices platform built on Spring Boot 3.2 that streamlines loan/insurance claim applications through intelligent automation. It uses **Spring AI + OpenAI** to generate risk narratives on submitted applications, and **Kafka** to orchestrate event-driven workflows across services.

---

## Architecture

```
                                  ┌─────────────────────┐
                                  │   Config Server     │
                                  │   (port 8888)       │
                                  └────────┬────────────┘
                                           │ pulls config from
                                           │ config-repo/ (native fs)
                                           ▼
┌──────────────┐  registers   ┌──────────────────────┐
│  Eureka      │◄────────────►│   API Gateway         │
│  Discovery   │              │   (port 8080)         │
│  (port 8761) │              │   Spring Cloud GW     │
└──────────────┘              │   JWT validation      │
                              │   Rate limiting       │
                              └───────┬───────────────┘
                                      │ routes by path
          ┌───────────────────────────┼───────────────────────────┐
          ▼                           ▼                           ▼
┌──────────────────┐     ┌──────────────────────┐     ┌──────────────────┐
│   Auth Service   │     │  Application Service  │     │    AI Service    │
│   (port 8081)    │     │   (port 8082)         │     │   (port 8083)    │
│   PostgreSQL     │     │   PostgreSQL          │     │   PostgreSQL     │
│   Redis          │     │                       │     │   OpenAI LLM     │
│   JWT issuance   │     │   Loan CRUD           │     │   Risk analysis  │
│   Token refresh  │     │   Kafka producer      │     │   Kafka consumer │
└──────────────────┘     └───────────┬───────────┘     └────────┬─────────┘
                                     │                          │
                                     │  Kafka:                  │  Kafka:
                                     │  "application-submitted" │  "risk-assessment-completed"
                                     │                          │
                                     ▼                          ▼
                              ┌──────────────────┐
                              │ Notification Srv │
                              │   (port 8084)    │
                              │   Kafka consumer │
                              │   Logs only      │
                              └──────────────────┘
```

### Service Matrix

| Service | Port | Tech | Purpose |
|---|---|---|---|
| **discovery-server** | `8761` | Eureka | Service registry |
| **config-server** | `8888` | Spring Cloud Config | Centralized config (native FS backend) |
| **gateway-service** | `8080` | Spring Cloud Gateway + Redis | Routing, JWT validation, rate limiting |
| **auth-service** | `8081` | Spring Security, JPA, Redis | Registration, login, JWT/refresh tokens |
| **application-service** | `8082` | JPA, Kafka Producer | Loan/claim application CRUD |
| **ai-service** | `8083` | Spring AI (OpenAI), Kafka | Risk narrative generation via LLM |
| **notification-service** | `8084` | Kafka Consumer | Simulated email/SMS notifications |

---

## Quick Start

### Prerequisites

- **Java 17+**
- **Docker Desktop** (for infrastructure services)
- **Maven** (or use the wrapper)
- **OpenAI API key** (for AI Service — optional, service starts without it)

### 1. Start Infrastructure

```bash
# Start all backing services: PostgreSQL, MongoDB, Redis, Kafka (KRaft mode)
docker compose up -d

# Verify all services are healthy
docker compose ps
```

This starts:
- **PostgreSQL 16** with 3 databases: `intelliclaim_auth`, `intelliclaim_applications`, `intelliclaim_ai`
- **MongoDB 7** (available for future use)
- **Redis 7-alpine** (gateway rate limiting + auth token blacklist)
- **Kafka 3.7** (KRaft mode — no Zookeeper), topics auto-created

### 2. Start Config Server & Discovery

```bash
# Start these first — other services depend on them
cd config-server && mvn spring-boot:run
cd discovery-server && mvn spring-boot:run
```

### 3. Start Microservices (in any order)

```bash
# Each in its own terminal, or use IntelliJ run configurations
cd gateway-service && mvn spring-boot:run
cd auth-service   && mvn spring-boot:run
cd application-service && mvn spring-boot:run
cd ai-service     && mvn spring-boot:run
cd notification-service && mvn spring-boot:run
```

> **Tip:** If you don't have an OpenAI API key, the AI Service will still start. It simply won't process risk assessments until you set `OPENAI_API_KEY`.

### 4. Set OpenAI API Key (Required for AI features)

```bash
export OPENAI_API_KEY="sk-your-key-here"
# Then restart the AI Service
```

---

## API Endpoints

### Auth Service (`/api/auth`)

| Method | Path | Auth | Description |
|---|---|---|---|
| **POST** | `/register` | No | Create account (`email`, `password`, `role`) |
| **POST** | `/login` | No | Login → returns access + refresh tokens |
| **POST** | `/refresh` | No | Exchange refresh token for new access token |
| **POST** | `/logout` | No | Blacklist refresh token |
| **GET** | `/me` | JWT | Verify token is valid |

**Roles:** `CUSTOMER`, `AGENT`, `UNDERWRITER`, `ADMIN`

**Example:**
```bash
# Register
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"customer@example.com","password":"securePass123","role":"CUSTOMER"}'

# Login
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"customer@example.com","password":"securePass123"}'

# Use the returned accessToken for authenticated requests
curl -X GET http://localhost:8080/api/auth/me \
  -H "Authorization: Bearer <accessToken>"
```

### Application Service (`/api/applications`)

| Method | Path | Auth | Role | Description |
|---|---|---|---|---|
| **POST** | `/` | JWT | `CUSTOMER` | Submit a loan application |
| **GET** | `/{id}` | JWT | Any | View application details |
| **GET** | `/` | JWT | Any | List applications (paginated) |
| **PUT** | `/{id}/status` | JWT | `AGENT`, `UNDERWRITER`, `ADMIN` | Update application status |

**Loan Types:** `PERSONAL`, `HOME`, `AUTO`, `INSURANCE_CLAIM`

**Status Lifecycle:** `SUBMITTED → UNDER_REVIEW → APPROVED | REJECTED`

**Example:**
```bash
# Create application
curl -X POST http://localhost:8080/api/applications \
  -H "Authorization: Bearer <accessToken>" \
  -H "Content-Type: application/json" \
  -d '{"applicantName":"John Doe","loanAmount":50000,"loanType":"PERSONAL"}'
```

### AI Service (`/ai/risk-assessments`)

| Method | Path | Auth | Description |
|---|---|---|---|
| **GET** | `/{applicationId}` | JWT | Fetch risk assessment for an application |

The AI Service **automatically** processes applications when they're submitted:
1. Listens to `application-submitted` Kafka topic
2. Sends loan details to OpenAI (`gpt-4o`, temperature 0.3)
3. Persists risk assessment (narrative + risk level) to PostgreSQL
4. Publishes `risk-assessment-completed` event to Kafka
5. Exposes result via REST API

**Risk Levels:** `LOW`, `MEDIUM`, `HIGH`

**Example:**
```bash
curl -X GET http://localhost:8080/api/ai/risk-assessments/1 \
  -H "Authorization: Bearer <accessToken>"
```

### Gateway

All external requests go through the API Gateway at **`http://localhost:8080`**. The gateway:
- Validates JWT tokens on every request (except `/api/auth/**`)
- Forwards `X-User-Id` and `X-User-Role` headers to downstream services
- Applies Redis-backed rate limiting (10 req/s, burst 20)

---

## Event Flow (Kafka)

```
Application Service                     AI Service
   POST /applications                       │
       │                                    │
       ▼                                    │
   Kafka: "application-submitted" ─────────►│
       │                                    ▼
       │                    RiskAssessmentService
       │                    calls OpenAI → persists result
       │                                    │
       │                                    ▼
       │                    Kafka: "risk-assessment-completed"
       │
       ▼
   Kafka: "application-submitted"
       │
       ▼
   Notification Service
   Logs simulated notification
```

---

## Configuration

All service configurations are stored in the [`config-repo/`](config-repo/) directory and served by the Config Server:

| File | Purpose |
|---|---|
| [`auth-service.yml`](config-repo/auth-service.yml) | PostgreSQL, Redis, JWT secrets |
| [`application-service.yml`](config-repo/application-service.yml) | PostgreSQL, Kafka producer |
| [`ai-service.yml`](config-repo/ai-service.yml) | PostgreSQL, Kafka consumer/producer, OpenAI API key |
| [`notification-service.yml`](config-repo/notification-service.yml) | Kafka consumer |
| [`gateway-service.yml`](config-repo/gateway-service.yml) | Redis, JWT secret, skip-paths |

Key configuration values can be overridden via environment variables:

| Variable | Default | Service |
|---|---|---|
| `OPENAI_API_KEY` | `sk-placeholder` | ai-service |
| `SPRING_DATASOURCE_PASSWORD` | `intelliclaim_dev` | All with DB |
| `SERVER_PORT` | (see above) | All |

---

## Infrastructure Details

### Databases

```yaml
PostgreSQL (port 5432):
  - intelliclaim_auth:       Auth service (users, refresh tokens)
  - intelliclaim_applications: Application service (loan applications)
  - intelliclaim_ai:         AI service (risk assessments)

Redis (port 6379):
  - Rate limiting counters (gateway)
  - Refresh token blacklist (auth)

MongoDB (port 27017):
  - Available for future use

Kafka (port 9092):
  - Topics: application-submitted, risk-assessment-completed
  - KRaft mode (no Zookeeper)
```

### Credentials

| Service | Username | Password |
|---|---|---|
| PostgreSQL | `intelliclaim` | `intelliclaim_dev` |
| MongoDB | `intelliclaim` | `intelliclaim_dev` |
| Redis | — | (no auth) |

---

## Project Structure

```
IntelliClaim/
├── pom.xml                         # Parent POM (multi-module)
├── README.md
├── docker-compose.yml              # All infrastructure services
├── docker-init/
│   └── postgres/
│       └── init-dbs.sh             # Creates additional databases
├── config-repo/                    # Centralized configuration
│   ├── auth-service.yml
│   ├── application-service.yml
│   ├── ai-service.yml
│   ├── notification-service.yml
│   └── gateway-service.yml
├── config-server/                  # Spring Cloud Config Server
├── discovery-server/               # Eureka Service Registry
├── gateway-service/                # Spring Cloud Gateway
├── auth-service/                   # Authentication & Authorization
├── application-service/            # Loan/Claim CRUD
├── ai-service/                     # LLM-Powered Risk Analysis
└── notification-service/           # Event Consumer (Logging)
```

---

## Tech Stack

| Category | Technology |
|---|---|
| **Framework** | Spring Boot 3.2.5, Spring Cloud 2023.0.3 |
| **Security** | Spring Security, JWT (jjwt 0.12.5), BCrypt |
| **AI** | Spring AI 1.0.0-M6, OpenAI GPT-4o |
| **Database** | PostgreSQL 16 (JPA/Hibernate), Redis 7 |
| **Messaging** | Apache Kafka 3.7 (KRaft) |
| **Discovery** | Netflix Eureka |
| **Config** | Spring Cloud Config (native FS) |
| **Gateway** | Spring Cloud Gateway (reactive) |
| **Rate Limiting** | Redis-backed (request rate limiter) |
| **Build** | Maven, Java 17 |

---

## Development

### Building the project

```bash
# Build all modules
mvn clean package -DskipTests

# Build a single service
mvn clean package -DskipTests -pl gateway-service
```

### Running in IntelliJ

1. Open the project as a Maven project
2. Start infrastructure: `docker compose up -d`
3. Run `IntelliClaimConfigServerApplication` (Config Server)
4. Run `IntelliClaimDiscoveryServerApplication` (Eureka)
5. Run remaining services in any order

Startup order is only required for **Config Server** (provides config) and **Discovery Server** (provides registry). All other services can start in any order and will retry connecting.

---

## License

Internal project — no license specified.
