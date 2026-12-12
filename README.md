# concurrent-ticket-booking-engine

A ticket booking backend that stays correct when thousands of users race for the same seats.

- **Never double-book:** one seat belongs to at most one confirmed booking, enforced in PostgreSQL.
- **Never charge twice:** `Idempotency-Key` on every write, stored in Redis for 24 hours.
- **Release abandoned seats:** holds expire after 5 minutes and are released automatically.

## Tech stack

Java 21 · Spring Boot 3.5 · Spring Data JPA · PostgreSQL 16 · Redis 7 · Flyway · Testcontainers · k6 · Docker Compose · GitHub Actions

## Run locally

Prerequisites: Docker (with Compose) and JDK 21. Maven is not needed because the project ships `./mvnw`.

```bash
# Start PostgreSQL, Redis and the app
docker compose up --build

# Health check
curl http://localhost:8080/actuator/health
```

To run the app against containers you started yourself, copy `.env.example` to `.env` and export the variables, or pass them on the command line.

## Build and test

```bash
./mvnw verify
```

Integration tests use Testcontainers, so Docker must be running. They start real PostgreSQL and Redis containers.

## Project status

This repository is being built milestone by milestone. Sections marked TBD are filled in as each part lands.

| Area | Status |
|---|---|
| Project setup, CI, Docker Compose | Done |
| Events and seat map | TBD |
| Hold with pessimistic locking | TBD |
| Payment with mock gateway and idempotency | TBD |
| Hold expiry job | TBD |
| Cancellation and refund | TBD |
| k6 load test and published results | TBD |
| Live deployment and Swagger UI | TBD |

## Architecture

TBD (diagram added with the booking flow).

## Concurrency strategy

TBD. Will explain why `SELECT ... FOR UPDATE` is used for holds and why a `@Version` column is used for booking state.

## Load-test results

TBD. Real k6 results at 1,000 concurrent users will be recorded here.

## API documentation

Swagger UI is served at `/swagger-ui.html` when the app is running locally. The live link will be added after deployment.
