# Keel

[![ci](https://github.com/mackyd1/keel/actions/workflows/ci.yml/badge.svg)](https://github.com/mackyd1/keel/actions/workflows/ci.yml)

Double-entry ledger API for CAD accounts. Transfers lock both rows, write a debit and a matching credit, and honor `Idempotency-Key` so a retried POST cannot move money twice.

Clone and run locally: JWT auth, Postgres, Flyway, OpenAPI, Docker Compose, and integration tests against a real database.

## Stack

- **API:** Java 21, Spring Boot 4, Spring Security (JWT), Spring Data JPA
- **Data:** PostgreSQL 16, Flyway
- **Ops:** Docker Compose, GitHub Actions
- **Docs:** springdoc OpenAPI / Swagger UI

## Quick start

```bash
docker compose up --build
```

- App: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html
- Health: http://localhost:8080/actuator/health

Without the API container (Postgres still in Docker):

```bash
docker compose -f compose.dev.yaml up
./mvnw spring-boot:run
```

On Windows use `.\mvnw.cmd` instead of `./mvnw`.

`./mvnw spring-boot:run` starts Postgres from `compose.dev.yaml` when Docker is already running.

## Walkthrough

Register (password must be at least 10 characters):

```bash
curl -s -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d "{\"email\":\"ada@example.com\",\"password\":\"correct-horse\"}"
```

Copy `accessToken`, then:

```bash
TOKEN=...   # accessToken from register/login

# Open an account
curl -s -X POST http://localhost:8080/api/v1/accounts \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{\"name\":\"Operating\",\"currency\":\"CAD\"}"

# Demo deposit (credits the account, debits the CAD issuance account)
curl -s -X POST http://localhost:8080/api/v1/accounts/$ACCOUNT_ID/deposits \
  -H "Authorization: Bearer $TOKEN" \
  -H "Idempotency-Key: dep-1" \
  -H "Content-Type: application/json" \
  -d "{\"amountCents\":5000}"

# Transfer to another account id
curl -s -X POST http://localhost:8080/api/v1/transfers \
  -H "Authorization: Bearer $TOKEN" \
  -H "Idempotency-Key: pay-1" \
  -H "Content-Type: application/json" \
  -d "{\"fromAccountId\":\"$FROM\",\"toAccountId\":\"$TO\",\"amountCents\":1250,\"currency\":\"CAD\"}"
```

Repeating the same transfer with the same `Idempotency-Key` returns the original transfer. Reusing the key with a different payload returns `409 idempotency_conflict`.

## API

| Method | Path | Auth | Purpose |
|--------|------|------|---------|
| `POST` | `/api/v1/auth/register` | no | Create a user and return a JWT |
| `POST` | `/api/v1/auth/login` | no | Exchange email/password for a JWT |
| `POST` | `/api/v1/accounts` | yes | Open a CAD account |
| `GET` | `/api/v1/accounts` | yes | List the caller's accounts |
| `GET` | `/api/v1/accounts/{id}` | yes | Account balance |
| `GET` | `/api/v1/accounts/{id}/entries` | yes | Ledger lines for that account |
| `POST` | `/api/v1/accounts/{id}/deposits` | yes | Demo funding (`Idempotency-Key` required) |
| `POST` | `/api/v1/transfers` | yes | Move funds (`Idempotency-Key` required) |
| `GET` | `/api/v1/transfers/{id}` | yes | Fetch a transfer the caller posted |
| `GET` | `/actuator/health` | no | Liveness |

Amounts are integer cents. The caller must own the source account. Destination accounts may belong to another user.

## Design notes

- Every movement writes two `ledger_entries`: negative on the source, positive on the destination. Cached `balance_cents` is updated in the same transaction.
- Account rows are locked with `SELECT … FOR UPDATE` in UUID order so concurrent transfers cannot deadlock or overdraw.
- `(requested_by, idempotency_key)` is unique. A retry with the same body is a read of the first result.
- Demo deposits are real double-entry posts against `system:issuance:CAD`. That account is allowed to go negative.

## Tests

Docker must be running. Tests start Postgres 16 with Testcontainers:

```bash
./mvnw test
```

CI runs the same command on every push.

## Configuration

| Variable | Default | Purpose |
|----------|---------|---------|
| `KEEL_DB_URL` | `jdbc:postgresql://localhost:5432/keel` | JDBC URL |
| `KEEL_DB_USER` | `keel` | Database user |
| `KEEL_DB_PASSWORD` | `keel` | Database password |
| `KEEL_JWT_SECRET` | local demo secret | HMAC key, 32+ bytes |
| `KEEL_DOCKER_COMPOSE` | `true` | Set `false` when Postgres is already provided |

The default JWT secret is for local demos only.

## License

MIT
