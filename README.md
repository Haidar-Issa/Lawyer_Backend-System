Set-Content -Path "README.md" -Value @"
# Lawyer Backend System

Backend system built with Spring Boot for managing legal office operations, including clients, cases, appointments, tasks, court sessions, documents, and billing.

---

## Overview

This project provides a robust REST API for a law firm or legal department to manage:

- **Clients & Opposing Parties**
- **Legal Cases & Case Notes** (with audit history)
- **Appointments & Court Sessions**
- **Tasks & Workflow Management**
- **Financial Flows** (Invoices and Payments)
- **Documents & Signed Files** using AWS S3-compatible cloud object storage (Presigned URLs)
- **Authentication & Authorization** using HttpOnly Cookies & JWT
- **Event Processing** via RabbitMQ
- **Session & Caching Management** with Redis

---

## Tech Stack

- **Java**: 17+ (or Java 21)
- **Framework**: Spring Boot
- **Persistence**: Spring Data JPA, PostgreSQL
- **Caching & Broker**: Redis, RabbitMQ
- **Object Storage**: MinIO / AWS S3 (AWS SDK v2 Presigner)
- **Security**: Spring Security, JWT (HttpOnly Cookies)
- **Build & DevOps**: Maven, Docker & Docker Compose

---

## Project Structure

Lawyer_BackEnd_System/
├── src/
│   ├── main/
│   │   ├── java/com/web/lawyer_backend_system/
│   │   │   ├── controller/
│   │   │   ├── service/
│   │   │   ├── repository/
│   │   │   ├── entity/
│   │   │   ├── dto/
│   │   │   ├── config/
│   │   │   └── security/
│   │   └── resources/
│   │       └── application.properties
│   └── test/
├── Dockerfile
├── compose.yaml
├── pom.xml
├── mvnw
├── .gitignore
└── README.md

---

## Prerequisites

Before running the project, make sure you have installed:

- Java 17+ (or Java 21)
- Maven 3.9+
- Docker & Docker Compose
- Git

---

## Configuration

The main configuration is located in:
src/main/resources/application.properties

Default values used by the project:

spring.datasource.url=jdbc:postgresql://localhost:5432/lawyer
spring.datasource.username=lawyer
spring.datasource.password=lawyerpass
jwt.secret=lawyer-local-secret-change-me
aws.s3.endpoint=http://localhost:9000
aws.s3.access-key=minioadmin
aws.s3.secret-key=minioadmin
aws.s3.region=us-east-1
aws.s3.bucket-name=lawyer-documents-bucket

---

## 🔐 Authentication Flow (HttpOnly Cookie-based JWT)

This project uses secure **HttpOnly Cookies** for JWT storage to prevent Cross-Site Scripting (XSS) attacks.

1. **Login & Register**:
    * Send user credentials to POST /api/auth/login or POST /api/auth/register.
    * On successful verification, the server automatically sets an HTTP response header:
      Set-Cookie: jwt_token=<token>; HttpOnly; Path=/; SameSite=Lax
2. **Subsequent API Requests**:
    * The browser or HTTP client automatically attaches the cookie to requests.
    * **Frontend Configuration**: Ensure credentials transfer is enabled (e.g., withCredentials: true in Axios or credentials: 'include' in Fetch).
3. **Logout**:
    * Send a request to POST /api/auth/logout.
    * The server clears the cookie by setting Max-Age=0 and invalidates the security context.

---

## 📡 Document Management (S3 Presigned URL Flow)

To offload server bandwidth, file uploads are processed directly from the client to AWS S3 / MinIO:

[ Frontend ] --(1) POST /api/documents/presigned-url--> [ Backend ]
[ Frontend ] <--(2) Return uploadUrl & fileUrl---------- [ Backend ]
[ Frontend ] --(3) Direct PUT Upload------------------> [ MinIO / AWS S3 ]
[ Frontend ] --(4) POST /api/documents (Metadata)-----> [ Backend DB ]

---

## Run with Docker

From the project root directory:

docker compose up --build -d

This starts:
- **Spring Boot application**: http://localhost:8080
- **PostgreSQL**: localhost:5432
- **Redis**: localhost:6379
- **RabbitMQ**: localhost:5672 (Management UI: http://localhost:15672)
- **MinIO**: http://localhost:9000 (Console UI: http://localhost:9001)

To stop all services:
docker compose down

To monitor logs:
docker compose logs -f app

---

## Run Locally (without Docker)

1. Start PostgreSQL, Redis, RabbitMQ, and MinIO manually.
2. Update configuration values in application.properties or provide environment variables.
3. Build and run:

./mvnw clean install
./mvnw spring-boot:run

Or build the packaged JAR:

./mvnw clean package
java -jar target/Lawyer_BackEnd_System-0.0.1-SNAPSHOT.jar

---

## Default Credentials

The application includes a pre-configured admin account for local development and testing:
- **Username**: admin
- **Password**: admin123

---

## Environment Variables

You can override runtime configuration using system environment variables:

export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/lawyer
export SPRING_DATASOURCE_USERNAME=lawyer
export SPRING_DATASOURCE_PASSWORD=lawyerpass
export JWT_SECRET=your-secure-256-bit-secret-key
export AWS_S3_ENDPOINT=http://localhost:9000
export AWS_S3_ACCESS_KEY=minioadmin
export AWS_S3_SECRET_KEY=minioadmin
export AWS_S3_BUCKET_NAME=lawyer-documents-bucket
export AWS_S3_REGION=us-east-1

---

## License

This project is for internal or educational use unless an explicit separate license is granted by the repository owner.

## Contributing

Pull requests are welcome. For major architectural changes or new modules, please open an issue first to discuss your proposal.
"@ -Encoding UTF8