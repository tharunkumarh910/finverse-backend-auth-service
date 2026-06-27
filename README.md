# FinVerse Authentication Service

This service handles authentication, token management, and user service logic for the FinVerse system.

## Getting Started

### Prerequisites
- Java 17 or higher
- PostgreSQL
- Maven (or use the included Maven wrapper `./mvnw`)

### Configuration & Environment Variables

The application is configured using Spring Boot property placeholders, allowing it to run locally out-of-the-box or be configured via environment variables.

| Environment Variable | Description | Local Default |
| :--- | :--- | :--- |
| `DB_HOST` | Database host | `localhost` |
| `DB_PORT` | Database port | `5432` |
| `DB_NAME` | Database schema name | `finverse-auth-service` |
| `DB_USERNAME` | Database connection username | `postgres` |
| `DB_PASSWORD` | Database connection password | `tharun` |
| `JWT_SECRET` | Secret key used for signing JWTs | `9a4f2c8d3e7b1a5c6d8e0f1a2b3c4d5e6f7g8h9i0j1k2l3m4n5o6p7q8r9s0t1u2v3w4x5y6z` |
| `EUREKA_HOST` | Eureka service registry host | `localhost` |

### Running the Application

To run the application locally, use the Maven wrapper:

```bash
# Windows
mvnw.cmd spring-boot:run

# Linux / macOS
./mvnw spring-boot:run
```