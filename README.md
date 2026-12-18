# Task API

[![CI](https://github.com/osamaalkhteeb/task-api/actions/workflows/ci.yml/badge.svg)](https://github.com/osamaalkhteeb/task-api/actions/workflows/ci.yml)

A REST API for personal task management, built the way a client project should be built: JWT login, per-user data isolation, database migrations, validation, consistent error responses, integration tests against a real PostgreSQL, and a one-command Docker setup.

**Stack:** Java 21, Spring Boot 4, Spring Security (JWT), Spring Data JPA, PostgreSQL 17, Flyway, springdoc OpenAPI, Testcontainers, Docker.

## Run it

You need Docker. Nothing else.

```bash
cp .env.example .env
# edit .env: set DB_PASSWORD and JWT_SECRET (the file explains how to generate one)
docker compose up --build
```

- API: http://localhost:8080
- Interactive docs (Swagger UI): http://localhost:8080/swagger-ui.html
- Health: http://localhost:8080/actuator/health

The app refuses to start if `JWT_SECRET` or `DB_PASSWORD` is missing. There are no secrets in the code or in the image.

## Try it

```bash
# 1. Create an account (returns a token)
curl -s -X POST localhost:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"email":"sara@example.com","password":"correct-horse-battery"}'

# 2. Use the token
TOKEN=<paste accessToken here>
curl -s -X POST localhost:8080/api/tasks \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"title":"Send the invoice","dueDate":"2027-02-01"}'

curl -s "localhost:8080/api/tasks?status=TODO&size=10" -H "Authorization: Bearer $TOKEN"
```

## Endpoints

| Method | Path | Auth | What it does |
|---|---|---|---|
| POST | `/api/auth/register` | no | Create an account, returns a token (201) |
| POST | `/api/auth/login` | no | Email and password for a token |
| GET | `/api/tasks` | yes | Your tasks. `?status=`, `?page=`, `?size=` (max 100), `?sort=field,asc` |
| POST | `/api/tasks` | yes | Create a task (201 with `Location`) |
| GET | `/api/tasks/{id}` | yes | One task |
| PUT | `/api/tasks/{id}` | yes | Update a task. A missing `status` keeps the current one |
| DELETE | `/api/tasks/{id}` | yes | Delete a task (204) |

Errors are RFC 9457 problem documents. A validation failure looks like:

```json
{
  "status": 400,
  "detail": "Validation failed",
  "errors": { "title": "must not be blank" }
}
```

## Design decisions

- **Data isolation.** Every task query is scoped to the token's user. Asking for someone else's task returns 404, not 403, so the API never confirms that it exists. This is covered by a test.
- **Auth without extra libraries.** Tokens are HS256 JWTs issued and verified with Spring Security's own Nimbus support. Expiry and issuer are checked on every request. Sessions are stateless, so CSRF protection is off by design.
- **Login does not leak accounts.** Wrong password and unknown email return the identical response, and the unknown-email path still does a BCrypt comparison so response time does not give it away.
- **Emails are normalized** (trimmed, lower-cased) and protected by a unique index, so two simultaneous sign-ups cannot create duplicates.
- **Schema is owned by Flyway.** Hibernate only validates (`ddl-auto: validate`), so a mismatch between code and database fails at startup, not in production.
- **Paging is capped** at 100 per page, and unknown sort fields return 400 instead of a stack trace.
- **Configuration comes from the environment.** See `application.yml` and `.env.example`.
- **Docker image** is multi-stage (JDK to build, JRE to run) and runs as a non-root user.

## Tests

```bash
./mvnw test
```

16 integration tests run the full application against a throwaway PostgreSQL 17 container (Testcontainers), so they need Docker running. They cover registration, login, token checks, validation errors, the full task lifecycle, per-user isolation, filtering, paging and the size cap.

## Project layout

```
src/main/java/dev/osama/taskapi
├── auth/      register, login, JWT issuing
├── user/      account entity and repository
├── task/      task entity, service, controller, DTOs
├── config/    security, JWT settings, OpenAPI
└── common/    error handling, paged response
src/main/resources/db/migration/   Flyway SQL migrations
```
