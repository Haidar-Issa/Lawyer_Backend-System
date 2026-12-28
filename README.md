# Lawyer Backend System

[![CI/CD Pipeline](https://github.com/Haidar-Issa/Lawyer_Backend-System/actions/workflows/ci-cd.yml/badge.svg)](https://github.com/Haidar-Issa/Lawyer_Backend-System/actions/workflows/ci-cd.yml)

Backend system built with Spring Boot for managing legal office operations, including clients, cases, appointments, tasks, court sessions, documents, and billing.

---

## Overview

This project provides a REST API for a law firm or legal department to manage:

- **Clients & Opposing Parties**
- **Legal Cases & Case Notes** (with audit history)
- **Appointments & Court Sessions**
- **Tasks & Workflow Management**
- **Financial Flows** (Invoices and Payments)
- **Documents & Signed Files** using AWS S3-compatible cloud object storage (Presigned URLs)
- **Authentication & Authorization** using HttpOnly Cookies & JWT
- **Optional Messaging / Caching Stack** (RabbitMQ and Redis via Docker Compose)

---

## Tech Stack

- **Java**: 17+ (Docker builds with Java 21)
- **Framework**: Spring Boot 4.1.0
- **Persistence**: Spring Data JPA, PostgreSQL (H2 supported for local testing)
- **Object Storage**: MinIO / AWS S3 (AWS SDK v2 Presigner)
- **Security**: Spring Security, JWT (HttpOnly Cookies + CSRF Cookie repository)
- **Build & DevOps**: Maven, Docker & Docker Compose

---

## Project Structure

```text
Lawyer_BackEnd_System/
├── src/
│   ├── main/
│   │   ├── java/com/web/lawyer_backend_system/
│   │   │   ├── analyzer/
│   │   │   ├── config/
│   │   │   ├── controller/
│   │   │   ├── dto/
│   │   │   ├── entity/
│   │   │   ├── enums/
│   │   │   ├── exception/
│   │   │   ├── mapper/
│   │   │   ├── repository/
│   │   │   ├── security/
│   │   │   └── service/
│   │   └── resources/
│   │       └── application.properties
│   └── test/
├── Dockerfile
├── compose.yaml
├── pom.xml
├── mvnw
├── .gitignore
└── README.md
```

---

## Prerequisites

- Java 17+ (or Java 21)
- Maven 3.9+ (or use `./mvnw`)
- Docker & Docker Compose (for full local stack)
- Git

---

## Configuration

The main configuration is located in `src/main/resources/application.properties` and reads sensitive values from environment variables (never commit real passwords or production secrets).

| Environment Variable | Default (local dev) | Description |
| --- | --- | --- |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5432/lawyer` | JDBC URL |
| `SPRING_DATASOURCE_USERNAME` | `lawyer` | Database username |
| `SPRING_DATASOURCE_PASSWORD` | _(empty)_ | Database password |
| `SPRING_DATASOURCE_DRIVER_CLASS_NAME` | `org.postgresql.Driver` | JDBC driver |
| `JWT_SECRET` | _(dev placeholder — must override in prod)_ | Signing key (>= 32 bytes for HS256) |
| `JWT_EXPIRATION` | `86400000` | JWT & cookie lifetime in milliseconds |
| `JWT_COOKIE_NAME` | `lawyer_auth_token` | Name of the HttpOnly auth cookie |
| `JWT_COOKIE_SECURE` | `false` | Set `true` behind HTTPS in production |
| `AWS_S3_ENDPOINT` | `http://localhost:9000` | S3 / MinIO endpoint |
| `AWS_S3_ACCESS_KEY` | `minioadmin` | S3 access key |
| `AWS_S3_SECRET_KEY` | `minioadmin` | S3 secret key |
| `AWS_S3_REGION` | `us-east-1` | AWS region |
| `AWS_S3_BUCKET_NAME` | `lawyer-documents-bucket` | Target bucket name |
| `RABBIT_HEALTH_ENABLED` | `false` | Enable RabbitMQ actuator health check |
| `REDIS_HEALTH_ENABLED` | `false` | Enable Redis actuator health check |
| `REDIS_REPOSITORIES_ENABLED` | `false` | Enable Spring Data Redis repository scan |

---

## Authentication Flow (HttpOnly Cookie-based JWT)

1. **Register (`POST /api/auth/register`)**:
   - Registers a new user account (default role: `USER`) and sets an HttpOnly JWT cookie.
2. **Login (`POST /api/auth/login`)**:
   - Authenticates credentials and sets:
     `Set-Cookie: lawyer_auth_token=<token>; Path=/api; Max-Age=86400; HttpOnly; SameSite=Lax`
   - Frontend clients must enable credentials (`withCredentials: true` in Axios or `credentials: 'include'` in Fetch).
   - For state-changing requests to protected endpoints, include the `X-XSRF-TOKEN` header matching the `XSRF-TOKEN` cookie.
3. **Logout (`POST /api/auth/logout`)**:
   - Clears the auth cookie (`Max-Age=0`) and clears the security context.

> Note: There is no hardcoded default admin account. Create users via `POST /api/auth/register` or provision an `ADMIN` user directly in your database.

---

## Document Management (S3 Presigned URL Flow)

```text
[ Frontend ] --(1) POST /api/documents/presigned-url--> [ Backend ]
[ Frontend ] <--(2) Return uploadUrl & fileUrl--------- [ Backend ]
[ Frontend ] --(3) Direct PUT Upload------------------> [ MinIO / AWS S3 ]
[ Frontend ] --(4) POST /api/documents (Metadata)-----> [ Backend DB ]
```

---

## Run with Docker

```bash
docker compose up --build -d
```

Services:
- **Spring Boot application**: http://localhost:8080
- **PostgreSQL**: localhost:5432
- **Redis**: localhost:6379
- **RabbitMQ**: localhost:5672 (Management UI: http://localhost:15672)
- **MinIO**: http://localhost:9000 (Console UI: http://localhost:9001)

Stop services / view logs:

```bash
docker compose down
docker compose logs -f app
```

---

## Run Tests & Build Locally

Automated tests run against an isolated in-memory H2 database:

```bash
./mvnw clean test
./mvnw package -DskipTests
```

Run against local H2 without PostgreSQL:

```bash
SPRING_DATASOURCE_URL=jdbc:h2:mem:lawyerdb \
SPRING_DATASOURCE_USERNAME=sa \
SPRING_DATASOURCE_PASSWORD= \
SPRING_DATASOURCE_DRIVER_CLASS_NAME=org.h2.Driver \
./mvnw spring-boot:run
```

---

## Run with Local MySQL (Optional Secondary Profile)

PostgreSQL remains the default configuration (`application.properties` and `compose.yaml` are unchanged). To run against a local MySQL 8+ server using the `mysql` profile:

1. Create the database in **MySQL Workbench** (or let JDBC auto-create it via `createDatabaseIfNotExist=true`):

```sql
CREATE DATABASE IF NOT EXISTS lawyer_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
```

2. Run with environment variables (never commit real passwords):

```powershell
$env:SPRING_PROFILES_ACTIVE = "mysql"
$env:SPRING_DATASOURCE_USERNAME = "root"
$env:SPRING_DATASOURCE_PASSWORD = "<your-local-mysql-password>"
.\mvnw.cmd spring-boot:run
```

Or configure the same values inside **IntelliJ IDEA → Edit Configurations** (`Active profiles: mysql`, and `Environment variables: SPRING_DATASOURCE_USERNAME=...;SPRING_DATASOURCE_PASSWORD=...`).
For convenience, `src/main/resources/application-local.properties` is ignored by `.gitignore` so you can store local-only credentials safely without committing them.

---

## License

Internal or educational use unless an explicit separate license is granted by the repository owner.

---

## CI/CD (GitHub Actions)

The repository includes an automated pipeline in `.github/workflows/ci-cd.yml` plus weekly dependency updates in `.github/dependabot.yml`:

1. **`build-and-test`**: Compiles with Temurin JDK 21, runs `./mvnw -B clean verify` against in-memory H2, and uploads the JAR artifact (plus Surefire reports on failure).
2. **`mysql-integration-test`**: Spins up a `mysql:8.0` service container and runs `./mvnw -B test` to verify full MySQL compatibility.
3. **`docker`**: Builds the multi-stage non-root Docker image (excluding local secrets via `.dockerignore`) and pushes it to **GitHub Container Registry (`ghcr.io/haidar-issa/lawyer_backend-system`)** on pushes to `main` or `v*.*.*` tags.
