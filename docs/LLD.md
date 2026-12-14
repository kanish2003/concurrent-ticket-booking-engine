# Low-Level Design: Concurrent Ticket Booking Engine

**Status:** Draft. Section 1 is in progress. Later sections will be added as they are agreed.

**Source of requirements:** [`docs/PROBLEM_STATEMENT.md`](PROBLEM_STATEMENT.md)

---

## 1. Entities

### 1.1 Conventions

- Enum constants use `SCREAMING_SNAKE_CASE`.
- Labels from the entity list map to constants as shown in each table.
- Entities that are not yet finalised are not listed here. They are pending agreement and will be added in a later revision of this section.

### 1.2 Enums

#### PaymentMethod

Used by the `Payment` entity.

| Constant | Label |
|---|---|
| `UPI` | UPI |
| `NET_BANKING` | Net banking |
| `CREDIT_CARD` | Credit card |
| `DEBIT_CARD` | Debit card |
| `WALLET` | App wallet |

#### PaymentStatus

Used by the `Payment` entity.

| Constant | Label / Meaning |
|---|---|
| `IN_PROGRESS` | In progress (awaiting gateway response or reconciliation) |
| `SUCCEEDED` | Done / payment confirmed |
| `FAILED` | Declined or failed |
| `REFUNDED` | Refunded (on booking cancellation or late payment after hold expiry) |

#### BookingStatus

Used by the `Booking` entity.

| Constant | Meaning |
|---|---|
| `CONFIRMED` | Booking is active and confirmed |
| `CANCELLED` | Booking was cancelled before show start |

#### TicketStatus

Used by the `Ticket` entity.

| Constant | Meaning |
|---|---|
| `ACTIVE` | Ticket is valid for the show |
| `CANCELLED` | Ticket was released when its booking was cancelled |

#### SeatStatus

Used by the `Seat` entity (pending). It represents the current availability of one seat for one show.

| Constant | Meaning |
|---|---|
| `AVAILABLE` | Seat can be held |
| `HELD` | Seat is held by an active hold |
| `BOOKED` | Seat belongs to a confirmed booking |

#### EventStatus

Used by the `Event` entity.

| Constant | Meaning |
|---|---|
| `UPCOMING` | Event is scheduled and upcoming |
| `LIVE` | Event is currently live / ongoing |
| `DONE` | Event has finished |

#### HoldStatus

Used by the `Hold` entity. It represents the lifecycle of a hold.

| Constant | Label |
|---|---|
| `ACTIVE` | Active |
| `PAYMENT_IN_PROGRESS` | Payment in progress |
| `EXPIRED` | Expired |
| `CONFIRMED` | Confirmed (payment success) |

### 1.3 Core Entities

#### Event

Represents a show, concert, or match that has one or more scheduled `Show` instances.

| Column | Java Type | DB Type | Constraints | Notes |
|---|---|---|---|---|
| `id` | `UUID` | `UUID` | `PRIMARY KEY` | |
| `name` | `String` | `VARCHAR(200)` | `NOT NULL` | Display name of the event |
| `description` | `String` | `TEXT` | `NULLABLE` | Event description |
| `status` | `EventStatus` | `VARCHAR(20)` | `NOT NULL`, `DEFAULT 'UPCOMING'` | `UPCOMING`, `LIVE`, or `DONE` |
| `created_at` | `Instant` | `TIMESTAMPTZ` | `NOT NULL` | |

**Relationships:**
- One `Event` has many `Show`s (`List<Show>`).

#### Country

A country where shows can be hosted (supports international shows). Managed as reference data in the database, so admins can add new countries without a code change or redeploy. Seeded in `V2__seed_reference_data.sql`.

| Column | Java Type | DB Type | Constraints | Notes |
|---|---|---|---|---|
| `id` | `UUID` | `UUID` | `PRIMARY KEY` | |
| `name` | `String` | `VARCHAR(100)` | `NOT NULL`, `UNIQUE` | e.g., `"India"`, `"Hong Kong"`, `"United Kingdom"` |
| `iso_code` | `String` | `VARCHAR(2)` | `NOT NULL`, `UNIQUE` | ISO 3166-1 alpha-2 code (e.g., `"IN"`, `"HK"`, `"GB"`) |
| `created_at` | `Instant` | `TIMESTAMPTZ` | `NOT NULL` | |

**Relationships:**
- Has many `City`s.

#### City

A city (with its optional state/province) that venues can be located in. Managed as reference data in the database, so admins can add new cities without a code change or redeploy. Seeded in `V2__seed_reference_data.sql`.

| Column | Java Type | DB Type | Constraints | Notes |
|---|---|---|---|---|
| `id` | `UUID` | `UUID` | `PRIMARY KEY` | |
| `country_id` | `UUID` | `UUID` | `NOT NULL`, `FK → country(id)` | |
| `name` | `String` | `VARCHAR(100)` | `NOT NULL` | e.g., `"Bengaluru"`, `"Jaipur"`, `"Hong Kong"` |
| `state` | `String` | `VARCHAR(100)` | `NULLABLE` | State/province/region (e.g., `"Karnataka"`, `"Rajasthan"`; `NULL` for city-states like Hong Kong) |
| `created_at` | `Instant` | `TIMESTAMPTZ` | `NOT NULL` | |

**Constraints & Indexes:**
- `UNIQUE NULLS NOT DISTINCT (country_id, state, name)` — prevents duplicate cities within the same country and state.

**Relationships:**
- Belongs to one `Country`.
- Has many `Venue`s.

**Unknown city handling:** an organizer can only pick an existing `City`. If their city is missing, an admin adds it to the `city` table first (no deploy needed), then the venue can be saved.

#### Venue

Physical location where shows take place. Each venue is located in one `City` and can have one or more `SeatArrangement`s.

| Column | Java Type | DB Type | Constraints | Notes |
|---|---|---|---|---|
| `id` | `UUID` | `UUID` | `PRIMARY KEY` | |
| `name` | `String` | `VARCHAR(200)` | `NOT NULL` | Display name of the venue. *Not in the original field list; added for the UI. Pending approval.* |
| `address_line1` | `String` | `VARCHAR(200)` | `NOT NULL` | |
| `address_line2` | `String` | `VARCHAR(200)` | `NULLABLE` | |
| `address_line3` | `String` | `VARCHAR(200)` | `NULLABLE` | Kept from the original field list. Earlier proposed for removal; pending decision. |
| `city_id` | `UUID` | `UUID` | `NOT NULL`, `FK → city(id)` | The venue's `City`. Its `state` and `Country` are reached through `city`, so they aren't stored on the venue. |
| `postal_code` | `String` | `VARCHAR(10)` | `NOT NULL` | |
| `created_at` | `Instant` | `TIMESTAMPTZ` | `NOT NULL` | |

**Relationships:**
- Has many `SeatArrangement`s.
- Has many `Show`s.

#### Show

A single scheduled performance of an `Event` at a `Venue`, using one of that venue's `SeatArrangement`s. Live seat availability is tracked per show.

| Column | Java Type | DB Type | Constraints | Notes |
|---|---|---|---|---|
| `id` | `UUID` | `UUID` | `PRIMARY KEY` | |
| `event_id` | `UUID` | `UUID` | `NOT NULL`, `FK → event(id)` | |
| `venue_id` | `UUID` | `UUID` | `NOT NULL`, `FK → venue(id)` | |
| `seat_arrangement_id` | `UUID` | `UUID` | `NOT NULL` | Must belong to `venue_id` (see constraint below) |
| `starts_at` | `Instant` | `TIMESTAMPTZ` | `NOT NULL` | Date and time of the show |
| `created_at` | `Instant` | `TIMESTAMPTZ` | `NOT NULL` | |

**Constraints & Indexes:**
- Composite foreign key `(seat_arrangement_id, venue_id) → seat_arrangement(id, venue_id)`. This makes it impossible for a show to use a seat arrangement from a different venue. It requires `UNIQUE (id, venue_id)` on `seat_arrangement`.
- Index on `(event_id, starts_at)` for listing upcoming shows of an event.

**Relationships:**
- Belongs to one `Event`, one `Venue`, and one `SeatArrangement`.
- Has many `Seat`s (`List<Seat>`), one per seat in the arrangement's blueprint.

#### SeatArrangement

Stores the static visual blueprint of a venue's seating layout. It never holds live seat availability—each clickable seat or block in the blueprint carries an `externalId` that maps 1:1 to a live `Seat` row for a given `Show`.

| Column | Java Type | DB Type | Constraints | Notes |
|---|---|---|---|---|
| `id` | `UUID` | `UUID` | `PRIMARY KEY` | |
| `venue_id` | `UUID` | `UUID` | `NOT NULL`, `FK → venue(id)` | A venue can have multiple blueprints (e.g., concert vs. sports layout) |
| `blueprint` | `JsonNode` (or typed DTO) | `JSONB` | `NOT NULL` | Normalized geometry JSON (schema v1 below) |
| `created_at` | `Instant` | `TIMESTAMPTZ` | `NOT NULL` | |

**Relationships:**
- Belongs to one `Venue`.
- Referenced by one or more `Show`s.
- Its blueprint defines the list of seats. Each `Show` that uses it gets its own `Seat` rows, one per blueprint seat.

**Blueprint JSON Schema (v1):**

Supports rectangular grids, curved rows (via `rotation`), and circular/irregular blocks (via `POLYGON`) without restricting venues to predefined categories or layouts.

```json
{
  "version": 1,
  "canvas": { "width": 1000, "height": 800 },
  "landmarks": [
    { "label": "STAGE", "shape": "RECT", "x": 350, "y": 720, "width": 300, "height": 60 },
    { "label": "PITCH", "shape": "CIRCLE", "cx": 500, "cy": 400, "r": 180 }
  ],
  "seats": [
    {
      "externalId": "FS-AA-1",
      "label": "AA-1",
      "section": "FRONT STALLS",
      "shape": "RECT",
      "x": 320, "y": 80, "width": 24, "height": 24, "rotation": 0,
      "color": "#5CB895"
    },
    {
      "externalId": "BLOCK_N-1",
      "label": "N-1",
      "section": "BLOCK N",
      "shape": "POLYGON",
      "points": [[420, 40], [460, 35], [465, 110], [430, 115]],
      "color": "#2A72D6"
    }
  ]
}
```

**Blueprint validation rules (enforced on creation/upload):**
- `version` must be `1` (allows future format versions without schema migrations).
- Every `externalId` must be unique within the blueprint.
- Every seat's coordinates must fall within `canvas` bounds.
- When creating `Seat` inventory for a `Show`, every `Seat.external_id` must match an `externalId` in the show's `SeatArrangement.blueprint`.

#### Seat

Represents a single bookable seat (or clickable seat block) for one `Show`. Holds live availability, pricing, and locking state. A separate row exists for each show, so availability is independent across shows.

| Column | Java Type | DB Type | Constraints | Notes |
|---|---|---|---|---|
| `id` | `UUID` | `UUID` | `PRIMARY KEY` | |
| `show_id` | `UUID` | `UUID` | `NOT NULL`, `FK → show(id)` | Owning `Show` |
| `external_id` | `String` | `VARCHAR(64)` | `NOT NULL` | Unique seat number/code across the entire venue/show; matches `externalId` in `SeatArrangement.blueprint` and is displayed in the UI (e.g., `"AA-1"`, `"Box 5"`, `"N-1"`) |
| `section` | `String` | `VARCHAR(64)` | `NOT NULL` | Free-text section/stand name using the venue's own convention (no fixed category enum) |
| `price` | `BigDecimal` | `NUMERIC(10, 2)` | `NOT NULL`, `CHECK (price >= 0)` | Current seat price |
| `status` | `SeatStatus` | `VARCHAR(20)` | `NOT NULL`, `DEFAULT 'AVAILABLE'` | `AVAILABLE`, `HELD`, or `BOOKED` |
| `hold_id` | `UUID` | `UUID` | `NULLABLE`, `FK → hold(id)` | Active hold currently holding this seat; `NULL` when `AVAILABLE` |

**Constraints & Indexes:**
- `UNIQUE (show_id, external_id)` — prevents duplicate seats for the same show.
- Index on `(show_id, status)` for fast availability reads.

**Relationships:**
- Belongs to one `Show`.
- Optionally linked to one active `Hold` (`hold_id`).

#### Hold

A temporary reservation of 1 to 6 seats for one user on one show, lasting a fixed time window. The hold's seats are not stored in a separate join table. They are the `Seat` rows whose `hold_id` points to this hold.

| Column | Java Type | DB Type | Constraints | Notes |
|---|---|---|---|---|
| `id` | `UUID` | `UUID` | `PRIMARY KEY` | |
| `user_id` | `UUID` | `UUID` | `NOT NULL`, `FK → users(id)` | Holder of the hold. |
| `show_id` | `UUID` | `UUID` | `NOT NULL`, `FK → show(id)` | *Not in the original field list. Added so the one-active-hold-per-user-per-show rule can be enforced. Pending approval.* |
| `status` | `HoldStatus` | `VARCHAR(20)` | `NOT NULL`, `DEFAULT 'ACTIVE'` | `ACTIVE`, `PAYMENT_IN_PROGRESS`, `EXPIRED`, or `CONFIRMED` |
| `total_amount` | `BigDecimal` | `NUMERIC(10, 2)` | `NOT NULL`, `CHECK (total_amount >= 0)` | *Not in the original field list. Sum of seat prices at hold creation. Replaces a per-seat price snapshot. Pending approval.* |
| `expires_at` | `Instant` | `TIMESTAMPTZ` | `NOT NULL` | Creation time plus 5 minutes |
| `created_at` | `Instant` | `TIMESTAMPTZ` | `NOT NULL` | |

**Constraints & Indexes:**
- Partial unique index on `(user_id, show_id)` where `status IN ('ACTIVE', 'PAYMENT_IN_PROGRESS')`. This enforces one active hold per user per show.
- Index on `expires_at` where `status = 'ACTIVE'`, used by the expiry sweeper.
- Index on `seat.hold_id`, used to load a hold's seats.

**Business rules:**
- A hold has 1 to 6 seats. The service validates this, since the database can't express it simply.
- A seat's `hold_id` is `NULL` only when the seat is `AVAILABLE`. For `HELD` and `BOOKED` seats it points to the hold that produced that state.
- When a hold expires, its seats are set to `AVAILABLE` with `hold_id` cleared, and the hold is set to `EXPIRED`. These two changes happen in the same transaction.

**Relationships:**
- Belongs to one `User` and one `Show`.
- Has `List<Seat> seats` (1 to 6 items). This is a one-to-many relationship mapped by `seat.hold_id` (the inverse side is `Hold`). There is no join table, and the seats are not stored as a list on the `hold` row.

#### Payment

Tracks a payment attempt for a `Hold` through the payment gateway. Created *before* the gateway call so timeouts and crashes can be reconciled without double-charging.

| Column | Java Type | DB Type | Constraints | Notes |
|---|---|---|---|---|
| `id` | `UUID` | `UUID` | `PRIMARY KEY` | |
| `hold_id` | `UUID` | `UUID` | `NOT NULL`, `FK → hold(id)` | The hold being paid for |
| `amount` | `BigDecimal` | `NUMERIC(10, 2)` | `NOT NULL`, `CHECK (amount >= 0)` | Copied from `Hold.total_amount` |
| `payment_method` | `PaymentMethod` | `VARCHAR(20)` | `NOT NULL` | `UPI`, `NET_BANKING`, `CREDIT_CARD`, `DEBIT_CARD`, or `WALLET` |
| `status` | `PaymentStatus` | `VARCHAR(20)` | `NOT NULL`, `DEFAULT 'IN_PROGRESS'` | `IN_PROGRESS`, `SUCCEEDED`, `FAILED`, or `REFUNDED` |
| `gateway_reference` | `String` | `VARCHAR(100)` | `NULLABLE`, `UNIQUE` | External gateway ID; used for timeout reconciliation and refunds |
| `created_at` | `Instant` | `TIMESTAMPTZ` | `NOT NULL` | |
| `updated_at` | `Instant` | `TIMESTAMPTZ` | `NOT NULL` | |

**Constraints & Indexes:**
- Partial unique index on `(hold_id)` where `status IN ('IN_PROGRESS', 'SUCCEEDED')` — guarantees at most one active or succeeded payment per hold.
- Index on `(status, updated_at)` where `status = 'IN_PROGRESS'` for the payment reconciliation worker.

**Relationships:**
- Belongs to one `Hold`.
- Referenced by at most one `Booking` (`booking.payment_id`).

#### Booking

Represents a confirmed reservation created when a `Payment` succeeds. Uses optimistic locking (`@Version`) to protect state transitions (e.g., cancellation racing with concurrent updates).

| Column | Java Type | DB Type | Constraints | Notes |
|---|---|---|---|---|
| `id` | `UUID` | `UUID` | `PRIMARY KEY` | |
| `reference` | `String` | `VARCHAR(16)` | `NOT NULL`, `UNIQUE` | Short human-readable booking reference (8 alphanumeric chars) |
| `user_id` | `UUID` | `UUID` | `NOT NULL`, `FK → users(id)` | Owner of the booking |
| `hold_id` | `UUID` | `UUID` | `NOT NULL`, `UNIQUE`, `FK → hold(id)` | Originating hold |
| `show_id` | `UUID` | `UUID` | `NOT NULL`, `FK → show(id)` | Show being attended |
| `payment_id` | `UUID` | `UUID` | `NOT NULL`, `UNIQUE`, `FK → payment(id)` | Associated succeeded payment |
| `total_amount` | `BigDecimal` | `NUMERIC(10, 2)` | `NOT NULL`, `CHECK (total_amount >= 0)` | Total paid amount |
| `status` | `BookingStatus` | `VARCHAR(20)` | `NOT NULL`, `DEFAULT 'CONFIRMED'` | `CONFIRMED` or `CANCELLED` |
| `version` | `Long` | `BIGINT` | `NOT NULL`, `DEFAULT 0` | Optimistic locking version (`@Version`) |
| `created_at` | `Instant` | `TIMESTAMPTZ` | `NOT NULL` | |

**Relationships:**
- Belongs to one `User`, one `Show`, one `Hold`, and one `Payment`.
- Has `List<Ticket> tickets` (1 to 6 items).

#### Ticket

Represents one confirmed seat within a `Booking`. Enforces the **zero double-booking** invariant at the database level.

| Column | Java Type | DB Type | Constraints | Notes |
|---|---|---|---|---|
| `id` | `UUID` | `UUID` | `PRIMARY KEY` | |
| `booking_id` | `UUID` | `UUID` | `NOT NULL`, `FK → booking(id)` | Owning `Booking` |
| `event_id` | `UUID` | `UUID` | `NOT NULL`, `FK → event(id)` | Event for this ticket |
| `show_id` | `UUID` | `UUID` | `NOT NULL`, `FK → show(id)` | Show for this ticket |
| `seat_id` | `UUID` | `UUID` | `NOT NULL`, `FK → seat(id)` | Seat assigned to this ticket |
| `price_paid` | `BigDecimal` | `NUMERIC(10, 2)` | `NOT NULL`, `CHECK (price_paid >= 0)` | Price paid for this seat |
| `status` | `TicketStatus` | `VARCHAR(20)` | `NOT NULL`, `DEFAULT 'ACTIVE'` | `ACTIVE` or `CANCELLED` |
| `created_at` | `Instant` | `TIMESTAMPTZ` | `NOT NULL` | |

**Constraints & Indexes:**
- **Partial unique index:** `UNIQUE (show_id, seat_id) WHERE status = 'ACTIVE'` — makes double-booking a seat for the same show impossible at the database level, even if application code has a bug.
- Index on `(booking_id)` for loading tickets of a booking.

**Relationships:**
- Belongs to one `Booking`, one `Event`, one `Show`, and one `Seat`.

#### User

A registered user who places holds and owns bookings. Login is out of scope for now. Until it's built, requests identify the user with the `X-User-Id` header.

| Column | Java Type | DB Type | Constraints | Notes |
|---|---|---|---|---|
| `id` | `UUID` | `UUID` | `PRIMARY KEY` | Referenced as `user_id` by `Hold` and `Booking` |
| `username` | `String` | `VARCHAR(50)` | `NOT NULL`, `UNIQUE` | |
| `email` | `String` | `VARCHAR(254)` | `NOT NULL`, `UNIQUE` | |
| `mobile` | `String` | `VARCHAR(15)` | `NOT NULL`, `UNIQUE` | Stored in E.164 format (e.g., `+919876543210`) |
| `password_hash` | `String` | `VARCHAR(100)` | `NOT NULL` | *Stores a one-way hash, never the plain password. The original field list said "password"; changed for security. Pending approval.* |
| `created_at` | `Instant` | `TIMESTAMPTZ` | `NOT NULL` | |

**Relationships:**
- Has many `Hold`s.
- Has many `Booking`s.

---

## 2. APIs

### 2.1 Events

#### `GET /api/v1/events`

Returns a paginated list of events sorted by `created_at DESC`, with optional filters by name, lifecycle status, and location.

**Query Parameters:**

| Param | Type | Required | Default | Notes |
|---|---|---|---|---|
| `q` | `String` | No | — | Optional case-insensitive substring match on `event.name` |
| `status` | `EventStatus` | No | — | Optional filter: `UPCOMING`, `LIVE`, or `DONE` |
| `location` | `String` | No | — | Optional case-insensitive match on `city.name`, `city.state`, or `country.name` of any `Show` scheduled for the event (e.g., `"Bengaluru"`, `"Karnataka"`, `"India"`). Uses `EXISTS`, so multi-show events are never duplicated. |
| `page` | `int` | No | `0` | Zero-based page index (clamped to `>= 0`) |
| `size` | `int` | No | `20` | Page size (clamped to `1..100`) |

**Response (`200 OK`):**

```json
{
  "content": [
    {
      "id": "b6c8e8a4-3f2d-4c8a-9c5f-1234567890ab",
      "name": "Coldplay World Tour",
      "description": "Live concert",
      "status": "UPCOMING",
      "createdAt": "2026-12-02T10:00:00Z"
    }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1,
  "last": true
}
```

#### `GET /api/v1/events/{id}`

Returns details of a single event.

- **`200 OK`**: returns `EventDto` JSON.
- **`404 Not Found`**: RFC 7807 `ProblemDetail` when the event does not exist.

#### `POST /api/v1/events`

Creates a new event.

**Request Body:**

```json
{
  "name": "Arijit Singh Live",
  "description": "Arena concert",
  "status": "UPCOMING"
}
```

- `name` is required (non-blank, max 200 chars).
- `description` is optional.
- `status` is optional and defaults to `UPCOMING`.

**Responses:**
- **`201 Created`**: returns `EventDto` with `Location: /api/v1/events/{id}` header.
- **`400 Bad Request`**: validation errors in `ProblemDetail`.

#### `DELETE /api/v1/events/{id}`

Deletes an event by ID.

- **`204 No Content`**: event deleted.
- **`404 Not Found`**: event does not exist.
- **`409 Conflict`**: event still has scheduled `Show`s referencing it.

### 2.2 Shows

#### `GET /api/v1/events/{id}/shows`

Returns a paginated list of shows for an event sorted by `starts_at ASC`, with optional `city`, `fromDate`, and `toDate` (`YYYY-MM-DD`, UTC inclusive) filters.

- **`200 OK`**: returns `PageResponse<ShowDto>`.
- **`404 Not Found`**: event does not exist.

#### `GET /api/v1/shows/{id}`

Returns details of a single show (`id`, `eventId`, `venueId`, `seatArrangementId`, `startsAt`, `createdAt`) — used when the user clicks **Select Seats**.

- **`200 OK`**: returns `ShowDto`.
- **`404 Not Found`**: show does not exist.

#### `DELETE /api/v1/shows/{id}`

Deletes a show by ID.

- **`204 No Content`**: show deleted.
- **`404 Not Found`**: show does not exist.
- **`409 Conflict`**: show still has seats, holds, or bookings referencing it.

### 2.3 Seat Arrangements

#### `GET /api/v1/shows/{showId}/seat-arrangement`

Returns the venue layout `blueprint` JSON together with the live list of `Seat` rows (including `externalId`, `section`, `price`, and `status`) for the selected show.

- **`200 OK`**: returns `ShowSeatArrangementDto` (`showId`, `venueId`, `seatArrangementId`, `blueprint`, `seats`).
- **`404 Not Found`**: show does not exist.

### 2.4 Holds

#### `POST /api/v1/holds`

Atomically locks 1 to 6 available seats for 5 minutes using deterministic `SELECT ... FOR UPDATE` row locking (sorted by `seat.id` to prevent deadlocks).

**Request Body (`HoldDto`):**

```json
{
  "userId": "a1b2c3d4-...",
  "showId": "e5f6a7b8-...",
  "seatIds": ["11111111-...", "22222222-..."]
}
```

**Responses:**
- **`201 Created`**: returns `HoldDto` (`id`, `status: ACTIVE`, `totalAmount`, `expiresAt`, `seats`) with `Location: /api/v1/holds/{id}`.
- **`400 Bad Request`**: fewer than 1 or more than 6 seats, or missing required fields.
- **`404 Not Found`**: user, show, or any requested seat does not exist.
- **`409 Conflict`**: any seat is already `HELD`/`BOOKED`, or user already has an active hold for this show.

#### `GET /api/v1/holds/{id}`

Returns hold details and its currently held seats.

- **`200 OK`**: returns `HoldDto`.
- **`404 Not Found`**: hold does not exist.

#### `DELETE /api/v1/holds/{id}`

Releases an `ACTIVE` hold early and returns its seats to `AVAILABLE`.

- **`204 No Content`**: hold released.
- **`404 Not Found`**: hold does not exist.
- **`409 Conflict`**: hold is not `ACTIVE` (e.g., already `CONFIRMED`, `PAYMENT_IN_PROGRESS`, or `EXPIRED`).

### 2.5 Payments & Booking Confirmation

- **`POST /api/v1/payments`**: initiates payment for an `ACTIVE`, non-expired hold (`hold → PAYMENT_IN_PROGRESS`, creates `Payment` in `IN_PROGRESS`).
- **`POST /api/v1/payments/{id}/callback`**: idempotent gateway callback (`SUCCEEDED` or `FAILED`). On `SUCCEEDED`, atomically confirms the hold, marks seats `BOOKED`, creates `Booking` (with 8-char reference) and `Ticket` rows; auto-refunds if hold expired before confirmation.
- **`GET /api/v1/payments/{id}`**: returns payment status and `bookingId` if confirmed.

### 2.6 Bookings & Tickets

- **`GET /api/v1/bookings/{id}`**: returns booking details and its `Ticket`s.
- **`GET /api/v1/users/{userId}/bookings`**: paginated list of a user's bookings (`createdAt DESC`).
- **`GET /api/v1/bookings/{id}/tickets`**: returns all tickets for a booking.
- **`POST /api/v1/bookings/{id}/cancel`**: cancels a `CONFIRMED` booking before show start, marks tickets `CANCELLED`, releases seats to `AVAILABLE`, and marks payment `REFUNDED`.

### 2.7 Users, Locations, Venues & Admin Setup

- **`POST /api/v1/users`**, **`GET /api/v1/users/{id}`**: user registration (salted PBKDF2 password hash; never returned) and lookup.
- **`GET /api/v1/countries`**, **`POST /api/v1/countries`**: list and add countries.
- **`GET /api/v1/cities`**, **`POST /api/v1/cities`**: list (optionally by `countryId`) and add cities.
- **`GET /api/v1/venues`**, **`GET /api/v1/venues/{id}`**, **`POST /api/v1/venues`**: list (optionally by `cityId`), fetch, and create venues.
- **`POST /api/v1/venues/{venueId}/seat-arrangements`**: create a venue layout blueprint.
- **`POST /api/v1/shows`**: schedule a show and optionally provision its initial `Seat` inventory.
- **`PATCH /api/v1/events/{id}`**: partially update an event (`name`, `description`, `status`).





