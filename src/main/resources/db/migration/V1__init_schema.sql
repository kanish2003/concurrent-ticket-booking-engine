CREATE TABLE users (
    id            UUID         PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    email         VARCHAR(254) NOT NULL UNIQUE,
    mobile        VARCHAR(15)  NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE event (
    id          UUID         PRIMARY KEY,
    name        VARCHAR(200) NOT NULL,
    description TEXT,
    status      VARCHAR(20)  NOT NULL DEFAULT 'UPCOMING',
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_event_status ON event (status);

CREATE TABLE country (
    id         UUID         PRIMARY KEY,
    name       VARCHAR(100) NOT NULL UNIQUE,
    iso_code   VARCHAR(2)   NOT NULL UNIQUE,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE city (
    id         UUID         PRIMARY KEY,
    country_id UUID         NOT NULL REFERENCES country (id),
    name       VARCHAR(100) NOT NULL,
    state      VARCHAR(100),
    created_at TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_city_country_state_name UNIQUE NULLS NOT DISTINCT (country_id, state, name)
);

CREATE TABLE venue (
    id            UUID         PRIMARY KEY,
    name          VARCHAR(200) NOT NULL,
    address_line1 VARCHAR(200) NOT NULL,
    address_line2 VARCHAR(200),
    address_line3 VARCHAR(200),
    city_id       UUID         NOT NULL REFERENCES city (id),
    postal_code   VARCHAR(10)  NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE seat_arrangement (
    id         UUID         PRIMARY KEY,
    venue_id   UUID         NOT NULL REFERENCES venue (id),
    blueprint  JSONB        NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_seat_arrangement_id_venue UNIQUE (id, venue_id)
);

CREATE TABLE show (
    id                  UUID        PRIMARY KEY,
    event_id            UUID        NOT NULL REFERENCES event (id),
    venue_id            UUID        NOT NULL REFERENCES venue (id),
    seat_arrangement_id UUID        NOT NULL,
    starts_at           TIMESTAMPTZ NOT NULL,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_show_seat_arrangement_venue
        FOREIGN KEY (seat_arrangement_id, venue_id)
        REFERENCES seat_arrangement (id, venue_id)
);

CREATE INDEX idx_show_event_starts_at ON show (event_id, starts_at);

CREATE TABLE hold (
    id           UUID           PRIMARY KEY,
    user_id      UUID           NOT NULL REFERENCES users (id),
    show_id      UUID           NOT NULL REFERENCES show (id),
    status       VARCHAR(20)    NOT NULL DEFAULT 'ACTIVE',
    total_amount NUMERIC(10, 2) NOT NULL CHECK (total_amount >= 0),
    expires_at   TIMESTAMPTZ    NOT NULL,
    created_at   TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX uk_hold_active_user_show ON hold (user_id, show_id)
    WHERE status IN ('ACTIVE', 'PAYMENT_IN_PROGRESS');
CREATE INDEX idx_hold_expires_active ON hold (expires_at) WHERE status = 'ACTIVE';

CREATE TABLE seat (
    id          UUID           PRIMARY KEY,
    show_id     UUID           NOT NULL REFERENCES show (id),
    external_id VARCHAR(64)    NOT NULL,
    section     VARCHAR(64)    NOT NULL,
    price       NUMERIC(10, 2) NOT NULL CHECK (price >= 0),
    status      VARCHAR(20)    NOT NULL DEFAULT 'AVAILABLE',
    hold_id     UUID           REFERENCES hold (id),
    CONSTRAINT uk_seat_show_external UNIQUE (show_id, external_id)
);

CREATE INDEX idx_seat_show_status ON seat (show_id, status);
CREATE INDEX idx_seat_hold_id ON seat (hold_id);

CREATE TABLE payment (
    id                UUID           PRIMARY KEY,
    hold_id           UUID           NOT NULL REFERENCES hold (id),
    amount            NUMERIC(10, 2) NOT NULL CHECK (amount >= 0),
    payment_method    VARCHAR(20)    NOT NULL,
    status            VARCHAR(20)    NOT NULL DEFAULT 'IN_PROGRESS',
    gateway_reference VARCHAR(100)   UNIQUE,
    created_at        TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX uk_payment_active_hold ON payment (hold_id)
    WHERE status IN ('IN_PROGRESS', 'SUCCEEDED');
CREATE INDEX idx_payment_reconcile ON payment (status, updated_at)
    WHERE status = 'IN_PROGRESS';

CREATE TABLE booking (
    id           UUID           PRIMARY KEY,
    reference    VARCHAR(16)    NOT NULL UNIQUE,
    user_id      UUID           NOT NULL REFERENCES users (id),
    hold_id      UUID           NOT NULL UNIQUE REFERENCES hold (id),
    show_id      UUID           NOT NULL REFERENCES show (id),
    payment_id   UUID           NOT NULL UNIQUE REFERENCES payment (id),
    total_amount NUMERIC(10, 2) NOT NULL CHECK (total_amount >= 0),
    status       VARCHAR(20)    NOT NULL DEFAULT 'CONFIRMED',
    version      BIGINT         NOT NULL DEFAULT 0,
    created_at   TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE TABLE ticket (
    id          UUID           PRIMARY KEY,
    booking_id  UUID           NOT NULL REFERENCES booking (id),
    event_id    UUID           NOT NULL REFERENCES event (id),
    show_id     UUID           NOT NULL REFERENCES show (id),
    seat_id     UUID           NOT NULL REFERENCES seat (id),
    price_paid  NUMERIC(10, 2) NOT NULL CHECK (price_paid >= 0),
    status      VARCHAR(20)    NOT NULL DEFAULT 'ACTIVE',
    created_at  TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

-- Zero double-booking invariant: at most one ACTIVE ticket per seat per show.
CREATE UNIQUE INDEX uk_ticket_active_show_seat ON ticket (show_id, seat_id)
    WHERE status = 'ACTIVE';
CREATE INDEX idx_ticket_booking_id ON ticket (booking_id);
