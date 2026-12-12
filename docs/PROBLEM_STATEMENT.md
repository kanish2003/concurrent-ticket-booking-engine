# Concurrent Ticket Booking Engine: Problem Statement

## Summary

A ticket-booking backend that stays correct under flash-sale load: 1,000 concurrent users racing for the same seats, retried payments, crashing application instances, and failing external dependencies. Correctness comes from database-enforced constraints, row-level locking, idempotent APIs, and payment reconciliation. The service runs as multiple stateless instances behind a load balancer, and its guarantees are verified with Testcontainers, failure-injection tests, and a published k6 load test.

---

## Background

When a popular show or match opens for booking, thousands of people try to grab the same seats in the same few seconds. A naive "check if free, then save" backend fails under that load. Two users both see seat A1 as free and both get it. A user who taps **Pay** twice on a slow network is charged twice. A payment gateway that times out leaves the system unsure whether money moved. An application instance that crashes mid-payment strands seats in a held state.

This project builds the backend that handles these cases correctly.

---

## Goals

| # | Goal | How it is verified |
|---|---|---|
| G1 | **Never double-book.** One seat belongs to at most one active booking. | Database constraint plus a 100-way race test and a 1,000-VU load test with zero double-bookings. |
| G2 | **Never double-charge.** A retried request returns the original outcome. | Idempotency tests and a payment-timeout reconciliation test. |
| G3 | **No stranded inventory.** Every held seat is converted or released in time, including after crashes. | Expiry SLA test and crash-recovery tests. |
| G4 | **Correct across instances.** Multiple replicas run without duplicate work or lost updates. | Two-instance integration test and a k6 run against both instances. |
| G5 | **Degrade safely.** Dependency failures return clear errors and never corrupt state. | Failure-injection tests (gateway timeout, Redis down, broker down). |
| G6 | **Measured performance.** Latency and throughput at 1,000 concurrent users are published with the environment. | k6 results in the README. |

---

## Scope

**In scope**
- Event catalogue, seat map, and live availability
- Hold, pay, confirm, expire, cancel, and waitlist flows
- Idempotent writes, payment reconciliation, and a transactional outbox
- Distributed rate limiting, observability, and multi-instance deployment
- Testing (unit, integration, failure injection, load) and CI/CD
- Live deployment with Swagger UI

**Out of scope**
- Real payment providers (a mock gateway is used)
- Sign-up and authentication (the `X-User-Id` header identifies the user)
- A frontend application
- Seat recommendations
- Multiple venues per event
- Email or SMS delivery (notifications are logged by a consumer)

---

## Domain model and state machines

### Seat

```mermaid
stateDiagram-v2
    [*] --> AVAILABLE
    AVAILABLE --> HELD: hold created
    HELD --> BOOKED: payment confirmed
    HELD --> AVAILABLE: hold expired or released
    BOOKED --> AVAILABLE: booking cancelled
```

No other transitions are allowed. Any attempt to make one is rejected and logged.

### Hold

`ACTIVE` → `PAYMENT_PENDING` → `CONFIRMED`, or `ACTIVE` → `EXPIRED`, or `PAYMENT_PENDING` → `EXPIRED` (after reconciliation or grace period).

### Payment

`PENDING` → `SUCCEEDED` or `FAILED`. `SUCCEEDED` → `REFUNDED` on cancellation or late success.

### Booking

`CONFIRMED` → `CANCELLED`.

---

## Functional requirements

### Catalogue and availability (Phase 1)

- **FR-1** `GET /api/events` lists events with `starts_at` in the future. Results are paginated (default size 20).
- **FR-2** `GET /api/events/{id}/seats` returns the seat map with each seat's status (`AVAILABLE`, `HELD`, `BOOKED`) and price.
- **FR-3** A hold past its `expires_at` counts as `AVAILABLE` in all reads immediately, even before the expiry sweeper runs.
- **FR-4** Availability is served by polling. Server-sent events are a stretch goal.

### Hold (Phase 1)

- **FR-5** `POST /api/holds` with `{ eventId, seatIds[] }` holds 1 to 6 unique seats from one event. The hold is all-or-nothing: either every seat is held or none is.
- **FR-6** A hold lasts 5 minutes from creation (`expires_at = created_at + 5 min`). The response contains `holdId`, `expiresAt`, the seats, the price snapshot per seat, and the total.
- **FR-7** A user may have at most one active hold per event. A second attempt returns `409` with the existing `holdId`.

### Payment (Phase 1)

- **FR-8** `POST /api/holds/{id}/payment` charges the hold through a gateway port. A mock implementation supports `SUCCESS`, `DECLINE`, and `TIMEOUT` modes, set by configuration and overridable per request in tests.
- **FR-9** On success, the hold, booking, and seats are updated in one database transaction. The booking gets a unique reference (8 alphanumeric characters) and the response is `201`.
- **FR-10** On decline, the response is `402`. The hold stays `ACTIVE` until it expires, so the user can retry with a new `Idempotency-Key`.
- **FR-11** On gateway timeout, the payment is recorded as `PENDING` and the response is `202` with the payment status. Reconciliation resolves it (see Reliability).
- **FR-12** A payment attempted after `expires_at` returns `410`.
- **FR-13** No database transaction or row lock is held while the gateway is called.

### Bookings (Phase 1)

- **FR-14** `GET /api/bookings/{reference}` returns booking details to the owner. For any other user it returns `404`.
- **FR-15** `POST /api/bookings/{reference}/cancel` is allowed only for `CONFIRMED` bookings before `starts_at`. It releases the seats, calls the mock refund, and marks the payment `REFUNDED`.
- **FR-16** Cancelling after the event has started returns `409`. Cancelling an already-cancelled booking returns `409`, unless it is a replay of the same `Idempotency-Key`.

### Expiry (Phase 1)

- **FR-17** A scheduled sweeper releases expired holds within 30 seconds of `expires_at`.
- **FR-18** The sweeper does not release a hold whose payment is `PENDING` until reconciliation resolves it or a 2-minute grace period passes.
- **FR-19** A payment that succeeds after its hold has been released is refunded automatically and no booking is created. The user is notified through an event.

### Idempotency (Phase 1)

- **FR-20** `POST /api/holds`, `POST /api/holds/{id}/payment`, and cancel require an `Idempotency-Key` header (a UUID, 1 to 255 characters). A missing key returns `400`.
- **FR-21** The key is scoped to (user, endpoint, key). The stored response is kept for 24 hours in Redis and replayed with the original status and body.
- **FR-22** Reusing a key with a different request body returns `422`.
- **FR-23** A key whose first request is still in progress returns `409` with `Retry-After`.
- **FR-24** Only final outcomes are stored: `2xx`, `402`, `409`, and `410`. `5xx` and `429` are not stored, so the client can retry.

### Observability and events (Phase 2)

- **FR-25** Domain events (`HOLD_CREATED`, `BOOKING_CONFIRMED`, `SEATS_RELEASED`, `BOOKING_CANCELLED`, `PAYMENT_REFUNDED`) are written to an `outbox_event` table in the same transaction as the state change.
- **FR-26** A relay reads the outbox with `SKIP LOCKED` and publishes to the broker (Kafka or RabbitMQ, decided in Phase 2). Delivery is at-least-once.
- **FR-27** Consumers are idempotent. Each processed event ID is recorded in a `processed_event` table, and duplicates are ignored.

### Waitlist (Phase 2)

- **FR-28** A user can join a FIFO waitlist for an event.
- **FR-29** When seats are released by expiry or cancellation, the first waiting user receives an offer for the released seats with a 2-minute claim window. If they don't claim, the offer moves to the next user.
- **FR-30** Claiming an offer creates a hold through the same path as FR-5 and respects the one-active-hold rule (FR-7).

### Rate limiting (Phase 2)

- **FR-31** `POST /api/holds` is limited per user with a token bucket in Redis (10 requests per minute, burst of 10). The check is one atomic Lua script.
- **FR-32** Requests over the limit return `429` with `Retry-After`.

### Identity and access

- **FR-33** Every `/api/**` request requires `X-User-Id`. A missing or non-numeric value returns `400`.
- **FR-34** Ownership is enforced for holds, bookings, and waitlist entries. Access to another user's resource returns `404`.

---

## Non-functional requirements

| Concern | Requirement | Target |
|---|---|---|
| Correctness | No double-bookings, enforced in the database | 0 under all tests and the 1,000-VU k6 run |
| Payments | No double-charges | 0 under retry, timeout, and crash tests |
| Latency | Hold endpoint p95 at 1,000 concurrent users | Under 200 ms, measured and reported |
| Throughput | Sustained requests per second while meeting the latency target | Measured and reported with the environment |
| Hold expiry | Expired holds released | Within 30 s of `expires_at` |
| Deadlocks | No deadlocks under overlapping multi-seat requests | 0 in the concurrency test suite |
| Horizontal scaling | Two or more stateless instances | No duplicate sweeper or reconciler work; no sticky sessions |
| Observability | Logs and metrics for the core flows | See the list below |
| Input safety | Validate all input; no stack traces in responses | Enforced by tests |
| Secrets | Configuration through environment variables | No secrets in the repository |

**Metrics:** hold requests, hold latency, seat conflicts (409), lock wait time, active holds, bookings confirmed, payments by status, payment timeouts, expiries released, reconciliation outcomes, outbox lag, rate-limit rejections.

**Logs:** JSON, with `requestId`, `userId`, `holdId`, `bookingReference`, and `paymentId` where relevant. Every request carries an `X-Request-Id`, which is generated if the client doesn't send one.

---

## Concurrency design (required)

| Mechanism | Where | Why it fits |
|---|---|---|
| **Pessimistic locking**: `SELECT … FOR UPDATE` on seat rows | Hold creation | Seats are a contended, short critical section where a conflict is unacceptable. Postgres releases the lock when the transaction ends or the connection drops, so a crash cannot leave a stuck lock. |
| **Lock ordering**: seats locked in ascending `id` order | Hold creation | Prevents deadlocks when two requests overlap on seats in different orders. |
| **Lock timeout**: `SET LOCAL lock_timeout` (2 s) | Hold creation | Turns a long wait into a fast `409` and protects the latency target. |
| **Optimistic locking**: `@Version` on booking | Payment confirm, cancel | Conflicts between payment and cancellation are rare. Checking the version at update time avoids holding locks across the flow. |
| **Database constraints** | Seat occupancy and holds | Partial unique index on `booking_seat(seat_id) WHERE released_at IS NULL`, and on `hold(user_id, event_id) WHERE status IN ('ACTIVE','PAYMENT_PENDING')`. These hold even if application code has a bug. |
| **Idempotency keys** | All writes | Retries return the stored outcome instead of repeating side effects. |
| **Transactional outbox** | Domain events | Avoids dual writes between the database and the broker. |
| **Reconciliation** | Pending payments | Resolves unknown outcomes instead of guessing. |

The README must explain each choice, including what was considered and rejected (for example, a locked flag in place of row locks, or a distributed lock service in place of database constraints).

---

## Failure modes and required behaviour

| Failure | Required behaviour |
|---|---|
| Two requests race for the same seat | Exactly one succeeds. The other gets `409`. |
| User double-taps Pay | One payment is created. Both requests get the same response. |
| Gateway times out | Payment is `PENDING`, response `202`. Reconciliation polls the gateway and resolves it to `SUCCEEDED` or `FAILED`. A seat is never `HELD` more than 30 s past `expires_at`. |
| Application instance crashes mid-payment | Another instance's reconciler resolves the pending payment. |
| Gateway charged the card but the app crashed before recording it | Reconciliation finds `SUCCEEDED` at the gateway and confirms the booking. |
| Payment succeeds after the hold was released | Automatic refund. No booking is created. The user is notified via an event. |
| Pay and expiry happen at the same moment | The hold row lock decides the winner. The loser gets `410` or `409`. |
| Redis is down | Writes return `503`, since idempotency cannot be guaranteed. Reads keep working. No charge is attempted. |
| Broker is down | Events accumulate in the outbox. None are lost. The relay drains them on recovery. |
| Broker delivers an event twice | The consumer ignores the duplicate. |
| Two instances run the sweeper at once | Each expired hold is processed once (`SKIP LOCKED`). |
| Gateway is slow | Other requests are unaffected. Connection pool and timeouts bound the damage. |

---

## Design decisions (defaults, changeable)

| Topic | Default | Reason |
|---|---|---|
| Payment declined | Hold stays active until expiry | Lets the user retry with a new key |
| Hold with a pending payment | Not released by the sweeper until reconciled or after 2 min | Avoids releasing seats that may still be sold |
| Price | Snapshot taken at hold creation | Stable total during checkout |
| Ownership mismatch | `404` | Does not reveal that the resource exists |
| Cancel after start | `409` | Clear, documented rule |
| Idempotency storage down | `503` for writes | Fail closed rather than risk a double charge |
| Live availability | Polling | Simpler; SSE is a stretch goal |

---

## API

| Method | Path | Purpose | Notes |
|---|---|---|---|
| `GET` | `/api/events` | List upcoming events | Paginated |
| `GET` | `/api/events/{id}/seats` | Seat map with live availability | Expired holds shown as available |
| `POST` | `/api/holds` | Hold seats `{ eventId, seatIds[] }` | `Idempotency-Key`, rate limited |
| `POST` | `/api/holds/{id}/payment` | Pay for a hold | `Idempotency-Key` |
| `GET` | `/api/bookings/{reference}` | Booking details | Owner only |
| `POST` | `/api/bookings/{reference}/cancel` | Cancel a booking | `Idempotency-Key` |
| `POST` | `/api/events/{id}/waitlist` | Join the waitlist | Phase 2 |
| `GET` | `/actuator/health`, `/actuator/prometheus` | Health and metrics | |
| `GET` | `/swagger-ui.html` | API documentation | |

**Errors** follow RFC 9457 (`application/problem+json`):

| Status | Meaning |
|---|---|
| `400` | Invalid input, missing `Idempotency-Key`, missing `X-User-Id` |
| `402` | Payment declined |
| `404` | Resource not found, or not owned by the caller |
| `409` | Seat taken, duplicate active hold, cancel after start, in-flight idempotency key |
| `410` | Hold expired |
| `422` | Idempotency key reused with a different body |
| `429` | Rate limit exceeded |
| `503` | Dependency unavailable (for example, Redis for writes) |

---

## Data model

| Table | Key columns | Constraints |
|---|---|---|
| `event` | `id`, `name`, `venue`, `starts_at` | |
| `seat` | `id`, `event_id`, `row`, `number`, `category`, `price`, `status`, `version` | Unique `(event_id, row, number)` |
| `hold` | `id`, `user_id`, `event_id`, `status`, `expires_at`, `version` | Partial unique `(user_id, event_id)` where active |
| `hold_seat` | `hold_id`, `seat_id`, `price_snapshot` | Primary key `(hold_id, seat_id)` |
| `booking` | `id`, `reference`, `hold_id`, `user_id`, `amount`, `status`, `version` | Unique `reference` |
| `booking_seat` | `booking_id`, `seat_id`, `released_at` | Partial unique `(seat_id)` where `released_at IS NULL` |
| `payment` | `id`, `booking_id` (nullable until confirmed), `hold_id`, `amount`, `status`, `gateway_reference`, `attempts` | Unique `hold_id` for the active attempt |
| `waitlist_entry` | `id`, `event_id`, `user_id`, `position`, `status` | Unique `(event_id, user_id)` |
| `outbox_event` | `id`, `type`, `payload`, `created_at`, `published_at` | Index on unpublished rows |
| `processed_event` | `event_id`, `consumer`, `processed_at` | Primary key `(event_id, consumer)` |

Idempotency records live in Redis with a 24-hour TTL. Rate-limit buckets also live in Redis.

---

## Acceptance criteria

### Correctness and concurrency
- [ ] 100 parallel hold requests for the same seat: exactly 1 succeeds, 99 receive `409`, and the database shows one active booking seat.
- [ ] Overlapping multi-seat requests in opposite orders produce zero deadlocks over 10,000 iterations.
- [ ] Hold creation rejects seats that belong to another event, duplicate seat IDs, and more than 6 seats.

### Idempotency and payments
- [ ] The same `Idempotency-Key` sent twice to `/payment` creates one payment and returns the same response both times.
- [ ] The same key with a different body returns `422`.
- [ ] A concurrent duplicate request with the same key returns `409` while the first is in progress.
- [ ] A gateway timeout leaves the payment `PENDING`. Reconciliation resolves it to the gateway's final status.
- [ ] No seat stays `HELD` more than 30 s after `expires_at` in any failure test.
- [ ] A payment that succeeds after its hold was released is refunded and creates no booking.

### Expiry and waitlist
- [ ] A hold left unpaid for 5 minutes is released within 30 s, and its seats can be booked again. Tests use an injectable clock rather than real waits.
- [ ] Two instances running the sweeper release each expired hold exactly once.
- [ ] The first waiting user receives the offer when seats are released, and the offer moves on after 2 minutes without a claim.

### Failure injection
- [ ] Redis down: writes return `503`, reads succeed, and no charge is attempted.
- [ ] Broker down: outbox events are retained and delivered after recovery, with no loss.
- [ ] Application instance killed mid-payment: the other instance completes reconciliation.

### Performance and scale
- [ ] k6 run with 1,000 virtual users on random seats: zero double-bookings, zero double-charges, p95 and throughput recorded.
- [ ] k6 run with 1,000 virtual users on a hot set of 20 seats: zero double-bookings, p95 and conflict rate recorded.
- [ ] The same k6 runs pass against two instances behind Nginx.
- [ ] Results include the environment (CPU, memory, instance count, database and Redis versions, and whether the test ran locally or deployed).

### Quality and delivery
- [ ] Integration tests run against real PostgreSQL, Redis, and the broker via Testcontainers.
- [ ] CI builds, tests, and runs static analysis on every push and pull request.
- [ ] The service is deployed, and the README links to the live API and Swagger UI.
- [ ] The README includes an architecture diagram, the concurrency design and rationale, local run instructions, load-test results, and a dashboard screenshot from the k6 run.

---

## Deliverables

1. Public GitHub repository with source, tests, Docker Compose, Nginx configuration, and the k6 scripts.
2. README with:
   - An architecture diagram
   - The concurrency design and why each choice was made
   - Failure-mode table with test references
   - Local run instructions
   - Load-test results, environment, and methodology
   - Dashboard screenshot
   - Live demo link
3. Live deployment with Swagger UI.

---

## Milestones

| Phase | Scope | Exit criteria |
|---|---|---|
| **Phase 1: Core correctness** | FR-1 to FR-24, FR-33 to FR-34, the Postgres schema and constraints, Redis idempotency, Testcontainers suite | The 100-way race test, idempotency tests, and expiry test pass in CI |
| **Phase 2: Distributed behaviour** | FR-25 to FR-32, the outbox and relay, consumers, waitlist, rate limiting, two instances behind Nginx, Prometheus and Grafana | Failure-injection tests pass; two-instance tests pass |
| **Phase 3: Proof** | k6 suites, chaos runs, deployment, README with measured results | Load-test results published; live demo running |

---

## Stretch goals

- Server-sent events for live seat updates
- Distributed tracing with OpenTelemetry
- Minimal seat-map UI in React
- Circuit breaker around the payment gateway (Resilience4j)

---

## Resume summary (draft)

- Built a concurrent ticket booking backend in Java 21 and Spring Boot 3 that guarantees zero double-bookings and zero double-charges under 1,000 concurrent users, using PostgreSQL row locks with lock ordering, database partial unique constraints, optimistic locking, and Redis-backed idempotency keys.
- Designed a payment flow that never holds database locks during gateway calls, with reconciliation for timeouts and crashes, and a transactional outbox for reliable domain events.
- Ran the service as multiple stateless instances behind Nginx, with safe concurrent background work via `SKIP LOCKED`, atomic Redis rate limiting (Lua), and Prometheus and Grafana metrics.
- Verified correctness with Testcontainers integration tests, failure-injection tests, and k6 load tests, achieving `<measured p95>` ms p95 on the hold endpoint at 1,000 concurrent users (`<environment>`).

Fill the bracketed values only with measured results from the load test.
