# QFlow Backend

Spring Boot backend service for **QFlow** (`tech.ztsolutions.qflow`), built with Java 21, Spring Boot 4.2, PostgreSQL, and Flyway.

## Tech Stack

- **Java** 21
- **Spring Boot** 4.2.1 (Web MVC, WebSocket, Data JPA, Security, Validation, Actuator)
- **Database** PostgreSQL + Flyway migrations
- **API Docs** Springdoc OpenAPI / Swagger UI (enabled in `dev`, disabled in `prod`)
- **Vector Store** Spring AI Redis starter (Redis service to be added separately)
- **Deployment** Docker & Docker Compose on VPS

## Branch Strategy

- `main`: Production-ready branch deployed to the VPS.
- `dev`: Active development branch configured for local and staging workflows.

## Environment Variables

Create a `.env` file in the project root (gitignored) with the following variables:

| Variable | Description | Default |
| --- | --- | --- |
| `SERVER_PORT` | HTTP server port | `8080` |
| `SPRING_PROFILES_ACTIVE` | Active Spring profile (`prod` / `dev`) | `prod` |
| `DB_HOST` | PostgreSQL host (e.g., Tailscale IP or VPS host) | `localhost` |
| `DB_PORT` | PostgreSQL port | `5432` |
| `DB_NAME` | PostgreSQL database name | `qflow` |
| `DB_USER` | PostgreSQL username | `app_admin` |
| `DB_PASSWORD` | PostgreSQL password | _(required)_ |
| `JWT_SECRET` | Secret key for signing JWT tokens | _(required)_ |
| `API_KEY_PEPPER` | Pepper used for hashing agent API keys | _(required)_ |
| `CORS_ALLOWED_ORIGINS` | Comma-separated allowed CORS origins | _(empty)_ |
| `LOG_LEVEL_ROOT` | Root logging level | `INFO` |
| `LOG_LEVEL_APP` | Application package logging level | `INFO` |

## Local Development (via Tailscale)

1. Ensure Tailscale is connected and PostgreSQL is reachable.
2. Create a local `.env` file with `SPRING_PROFILES_ACTIVE=dev` and your dev database credentials.
3. Run the application:

   ```bash
   ./mvnw spring-boot:run
   ```

   On Windows PowerShell:

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

Spring Boot automatically loads `.env` via `spring.config.import: optional:file:.env[.properties]`.

## VPS Deployment (Docker Compose)

1. Ensure `.env` is configured on the VPS with production values (`SPRING_PROFILES_ACTIVE=prod`).
2. Build and start the container:

   ```bash
   docker compose up -d --build
   ```

3. Check logs and health:

   ```bash
   docker compose logs -f qflow-backend
   curl http://localhost:8080/actuator/health
   ```
