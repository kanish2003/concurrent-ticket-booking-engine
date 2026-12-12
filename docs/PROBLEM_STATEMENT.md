# Problem Statement: Concurrent Ticket Booking Engine

## Context

When a popular show or match opens for booking, thousands of people try to grab the same seats in the same few seconds. A naive "check if free, then save" backend breaks under that load: two users both see seat A1 as free and both get it, or a user taps **Pay** twice on a slow network and is charged twice.

Build the backend for a ticket booking platform that stays correct under heavy concurrent load.

## Goals

1. **Never double-book.** One seat belongs to at most one confirmed booking, no matter how many requests race for it.
2. **Never charge twice.** Retrying a request (network timeout, double tap) must return the original result, not create a second booking or payment.
3. **Release abandoned seats.** A seat held by a user who never pays must become available again automatically.
4. **Stay fast under load.** Measure and publish latency and correctness at 1,000 concurrent users.

## Functional requirements

### Events and seats
- An **event** (show, match, concert) has a venue, a start time and a fixed seat map.
- Each **seat** has a row, a number, a category (e.g. Premium, Standard) and a price.
- Users can list events and see live seat availability for one event.

### Booking flow
1. **Hold:** the user selects 1–6 seats. They are held for that user for **5 minutes**. Held seats appear unavailable to everyone else.
2. **Pay:** the user pays for the hold. Payment goes through a **mock payment gateway** that succeeds, fails or times out (configurable), so failure paths can be tested.
3. **Confirm:** on successful payment the hold becomes a confirmed booking with a booking reference.
4. **Expire:** if payment doesn't succeed within 5 minutes, the hold expires and the seats are released.
5. **Cancel:** a user can cancel a confirmed booking before the event starts. The seats are released and the payment is marked refunded.

### Seat state machine

```
AVAILABLE → HELD → BOOKED
              ↓        ↓
          AVAILABLE  AVAILABLE
          (expired)  (cancelled)
```

No other transitions are allowed.

## Non-functional requirements

| Concern | Requirement |
|---|---|
| Correctness | Zero double-bookings under any concurrency. Enforced in the database, not just application code. |
| Idempotency | Every write (`hold`, `pay`, `cancel`) takes an `Idempotency-Key` header. The same key returns the same response for 24 hours. |
| Concurrency strategy | Use **pessimistic locking** (`SELECT … FOR UPDATE`) for the hold, and **optimistic locking** (a `@Version` column) for the booking state. Document why each fits where it's used. |
| Fairness | When two users race for the same seat, exactly one wins and the other gets a clear `409 Conflict`. |
| Latency | p95 under 200 ms for the hold endpoint at 1,000 concurrent users. |
| Hold expiry | Expired holds are released within 30 seconds of expiring. |
| Observability | Structured logs and metrics for holds, confirmations, conflicts and expiries. |

## API

| Method | Path | Purpose |
|---|---|---|
| `GET` | `/api/events` | List upcoming events |
| `GET` | `/api/events/{id}/seats` | Seat map with live availability |
| `POST` | `/api/holds` | Hold seats `{ eventId, seatIds[] }` → `holdId`, `expiresAt` |
| `POST` | `/api/holds/{id}/payment` | Pay for a hold → confirmed booking |
| `GET` | `/api/bookings/{reference}` | Booking details |
| `POST` | `/api/bookings/{reference}/cancel` | Cancel a booking |

Errors follow RFC 9457 (`application/problem+json`): `409` for seats already taken, `410` for an expired hold, `402` for a failed payment, `400` for invalid input.

## Data model (minimum)

- `event` (id, name, venue, starts_at)
- `seat` (id, event_id, row, number, category, price, status, hold_id, version)
- `hold` (id, user_id, event_id, status, expires_at)
- `booking` (id, reference, hold_id, user_id, amount, status, version)
- `payment` (id, booking_id, amount, status, gateway_reference)
- Idempotency keys stored in **Redis** with a 24-hour TTL (key → saved response)

A unique constraint must make a double-booking impossible at the database level, even if application code has a bug.

## Tech stack

- **Java 21**, **Spring Boot 3**, Spring Data JPA
- **PostgreSQL** (row locks, constraints), **Redis** (idempotency keys)
- **Flyway** or **Liquibase** for schema migrations
- **JUnit 5**, **Testcontainers** (real Postgres and Redis in tests)
- **k6** for load testing
- **Docker Compose** for local setup; deployed to a free-tier host (Render, Railway or Fly.io)
- **GitHub Actions** CI: build and test on every push

## Acceptance criteria

- [ ] A concurrency test fires **100 parallel requests for the same seat**: exactly 1 succeeds, 99 get `409`, and the database shows one booking.
- [ ] Sending the same `Idempotency-Key` twice to `/payment` creates **one** payment and returns the same booking both times.
- [ ] A hold left unpaid for 5 minutes is released and its seats can be booked again.
- [ ] A payment timeout from the mock gateway never leaves a seat stuck in `HELD`.
- [ ] A k6 run with **1,000 virtual users** booking random seats finishes with **zero double-bookings**; p95 latency and throughput are recorded in the README.
- [ ] Integration tests run against real PostgreSQL and Redis via Testcontainers; CI is green.
- [ ] The service is deployed and the README links to the live API (Swagger UI).

## Deliverables

1. Public GitHub repo with source, tests, Docker Compose and the k6 script
2. README covering: architecture diagram, the concurrency strategy and why, how to run locally, **real load-test results**, and the live demo link
3. Live deployment with Swagger UI

## Out of scope

Real payment providers, user sign-up and authentication (pass a `X-User-Id` header), a frontend, seat recommendations, and multiple venues per event.

## Stretch goals

- Waitlist: when seats are released, offer them to the next user in line
- Rate limiting per user during a booking rush
- A minimal seat-map UI in React
