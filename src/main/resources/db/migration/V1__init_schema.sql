CREATE TABLE users (
    id            UUID         PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    email         VARCHAR(254) NOT NULL UNIQUE,
    mobile        VARCHAR(15)  NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE seat_arrangement (
    id         UUID         PRIMARY KEY,
    venue_id   UUID         NOT NULL,
    blueprint  JSONB        NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_seat_arrangement_id_venue UNIQUE (id, venue_id)
);

CREATE TABLE seat (
    id          UUID           PRIMARY KEY,
    show_id     UUID           NOT NULL,
    external_id VARCHAR(64)    NOT NULL,
    section     VARCHAR(64)    NOT NULL,
    price       NUMERIC(10, 2) NOT NULL CHECK (price >= 0),
    status      VARCHAR(20)    NOT NULL DEFAULT 'AVAILABLE',
    hold_id     UUID,
    CONSTRAINT uk_seat_show_external UNIQUE (show_id, external_id)
);

CREATE INDEX idx_seat_show_status ON seat (show_id, status);
CREATE INDEX idx_seat_hold_id ON seat (hold_id);
