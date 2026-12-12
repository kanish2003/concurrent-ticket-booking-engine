# Problem Statement: Concurrent Ticket Booking Engine

## Context

When tickets for a popular concert, match, or show go on sale, thousands of users attempt to book the same seats within a few seconds. Under this kind of flash-sale load, naive booking backends fail in predictable ways:

- Two users see the same seat as available and both receive confirmed bookings.
- A user taps **Pay** twice on a slow network and is charged twice.
- A payment provider times out, leaving the system unsure whether money was collected.
- An application instance crashes mid-checkout, leaving seats stranded and unavailable.
- Background jobs running across multiple server instances step on each other or duplicate work.

The goal of this project is to design and build a ticket booking backend that remains strictly correct, fast, and resilient under heavy concurrent load and partial failures.

---

## Core Objectives

1. **Zero double-bookings:** A seat may belong to at most one active confirmed booking at any point in time, regardless of concurrency, retries, or application-level bugs.
2. **Zero double-charges:** Retrying any write operation (network timeout, client retry, double-tap) must never create a duplicate hold, booking, or payment.
3. **No stranded inventory:** Held seats that are not paid for—whether abandoned by the user or interrupted by a payment failure or server crash—must automatically become available again within a strict time bound.
4. **Correctness across multiple instances:** The system must run horizontally across multiple stateless instances without duplicate background work, lost updates, or sticky sessions.
5. **Graceful degradation:** Failures in external dependencies (payment provider, cache, messaging) must fail safely with clear errors and never corrupt booking or payment state.
6. **Proven performance:** Correctness, latency, and throughput must be measured and verified under realistic flash-sale load.

---

## Functional Requirements

### 1. Events and Seat Availability
- An **event** (show, concert, match) has a name, venue, start time, and a fixed seat map.
- Each **seat** has a row, number, category (e.g., Premium, Standard), and price.
- Users can list upcoming events (paginated) and view live seat availability for a given event.
- Seats from an expired hold must immediately appear as available in availability reads, even before background cleanup has run.

### 2. Seat Holds
- A user can request to hold **1 to 6 unique seats** for a single event.
- Hold creation is **all-or-nothing**: either every requested seat is held, or none of them are.
- A hold is valid for **5 minutes** from creation. Held seats are unavailable to all other users during this window.
- A hold captures a **price snapshot** of the seats at hold time so the checkout total remains stable.
- A user may hold **at most one active hold per event** at a time.

### 3. Payment and Confirmation
- A user pays for an active hold through a **simulated payment gateway** that can be configured to **succeed**, **decline**, or **time out** (so all failure paths can be tested).
- On **payment success**, the hold becomes a **confirmed booking** with a unique booking reference, and the seats transition to booked.
- On **payment decline**, no booking is created; the hold remains active until it expires so the user can retry payment.
- On **payment timeout**, the outcome is unknown. The system must not guess, must not double-charge on retry, and must automatically reconcile the final outcome with the payment gateway.
- Payment attempts after a hold has expired must be rejected.

### 4. Hold Expiry
- Any unpaid hold must automatically expire after 5 minutes, and its seats must be released back to available within **30 seconds** of expiry.
- If a hold has a payment whose outcome is still pending reconciliation, its seats must not be prematurely released until reconciliation finishes or a bounded grace period elapses.
- If a payment succeeds at the gateway *after* its hold was already released, the system must automatically refund the payment, create no booking, and notify the user.

### 5. Booking Lookup and Cancellation
- A user can retrieve their own confirmed booking by its reference.
- A user can cancel a confirmed booking **before the event starts**. Cancellation releases the seats back to available and triggers a refund for the payment.
- Cancelling after the event has started, or cancelling an already-cancelled booking (other than an idempotent retry), must be rejected.

### 6. Seat Lifecycle
Every seat must strictly follow this state machine:

```
AVAILABLE → HELD → BOOKED
              ↓        ↓
          AVAILABLE  AVAILABLE
          (expired)  (cancelled)
```

No other state transitions are permitted.

### 7. Waitlist (Fairness on Release)
- Users can join a FIFO waitlist for an event.
- When seats are released (via expiry or cancellation), the next waiting user is offered those seats with a **2-minute claim window**.
- If the user does not claim the offer within the window, the offer automatically moves to the next user in line.
- Claiming an offer follows the same hold rules (including the one-active-hold-per-user-per-event limit).

### 8. Abuse Protection
- Hold creation must be **rate-limited per user** across all running instances so a single user cannot flood the system during a booking rush.
- Requests exceeding the limit must be rejected with clear retry guidance.

### 9. Identity and Ownership
- Requests identify the caller via a user identifier header (no full authentication/signup flow required).
- Ownership must be strictly enforced: users cannot pay for, view, or cancel another user's hold, booking, or waitlist entry.

---

## Non-Functional Requirements

| Concern | Requirement |
|---|---|
| **Correctness** | Zero double-bookings under any level of concurrency, enforced even if application code has a bug. |
| **Idempotency** | Every write operation (`hold`, `pay`, `cancel`) must support a client-supplied idempotency key. Replaying the same key within 24 hours returns the original outcome; reusing a key with a different request payload is rejected; concurrent duplicate requests with the same key are handled safely without duplicate side effects. |
| **Deadlock Freedom** | Overlapping multi-seat hold requests (e.g., User A requests `[B2, A1]` while User B requests `[A1, B2]`) must never deadlock. |
| **Fairness & Responsiveness** | When multiple users race for the same seat, exactly one wins and all others receive a clear conflict response without hanging indefinitely. |
| **Latency** | p95 latency under **200 ms** for the hold endpoint at **1,000 concurrent users**. |
| **Hold Expiry SLA** | Expired holds are released within **30 seconds** of expiring. |
| **Horizontal Scalability** | Must run correctly with 2+ stateless application instances behind a load balancer, with no duplicate background processing. |
| **Observability** | Structured logs with request correlation IDs and metrics tracking holds, conflicts, confirmations, payment outcomes/timeouts, expiries, reconciliation, and rate-limit rejections. |
| **Error Clarity** | Consistent, machine-readable error responses distinguishing invalid input, conflicts, expired holds, declined payments, rate limits, missing resources, and dependency outages. |

---

## Edge Cases & Failure Scenarios to Handle

The system must explicitly handle and be tested against all of the following:

1. **High-contention seat race:** 100+ users requesting the exact same seat at the same millisecond.
2. **Overlapping multi-seat requests:** Concurrent requests for overlapping seat sets in different orders.
3. **Same user racing themselves:** A single user firing concurrent hold requests for the same event.
4. **Double-tap / network retry:** The same payment or cancel request sent multiple times concurrently or sequentially.
5. **Payment gateway timeout:** Gateway does not respond in time; the charge may or may not have succeeded on the gateway's side.
6. **Crash mid-payment:** An application instance dies after initiating a payment but before recording the result.
7. **Late payment success:** Gateway confirms a charge after the hold has already expired and been released.
8. **Pay vs. expiry race:** A user submits payment at the exact moment the hold expires and cleanup runs.
9. **Dependency outages:**
   - Idempotency store unavailable (writes must fail safely rather than risk double-charging; reads continue working).
   - Async event/notification delivery temporarily unavailable (no domain events lost; delivery resumes on recovery).
   - Duplicate delivery of async events (consumers must handle duplicates safely).
10. **Multi-instance background jobs:** Multiple instances running hold expiry and payment reconciliation simultaneously without double-processing.

---

## Acceptance Criteria

- [ ] **100-way concurrency test:** 100 parallel hold requests for the same seat result in exactly 1 success, 99 conflicts, and at most 1 confirmed booking.
- [ ] **Deadlock test:** Thousands of concurrent overlapping multi-seat requests in opposite orders produce zero deadlocks.
- [ ] **Idempotency tests:** Replaying the same key to payment creates only 1 payment and returns the same booking; reusing a key with a different payload is rejected; concurrent duplicate keys do not double-execute.
- [ ] **Expiry test:** An unpaid hold expires after 5 minutes and its seats are released within 30 seconds and can be booked again.
- [ ] **Payment timeout & crash recovery tests:** A gateway timeout or simulated mid-payment crash never leaves a seat permanently stuck in `HELD` and never double-charges.
- [ ] **Late-payment test:** A payment that succeeds after hold release is automatically refunded and creates no booking.
- [ ] **Waitlist test:** Released seats are offered to the first user in line and roll over after 2 minutes if unclaimed.
- [ ] **Multi-instance & failure-injection tests:** Background jobs do not duplicate work across 2+ instances; dependency outages degrade safely and recover without data loss.
- [ ] **Load tests:**
  - 1,000 concurrent virtual users booking random seats: zero double-bookings, zero double-charges, p95 latency and throughput published.
  - 1,000 concurrent virtual users targeting a hot pool of 20 seats: zero double-bookings, p95 latency and conflict rate published.
- [ ] **Live deployment:** The service is deployed and accessible with interactive API documentation.

---

## Out of Scope

- Integration with real payment providers (Stripe, Razorpay, etc.)
- User registration, login, and authentication flows
- Frontend / UI application
- Seat recommendation algorithms
- Multiple venues per event
- Real email/SMS notification delivery
