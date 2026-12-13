CREATE TABLE users (
    id            UUID         PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    email         VARCHAR(254) NOT NULL UNIQUE,
    mobile        VARCHAR(15)  NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE bank_account (
    id                  UUID         PRIMARY KEY,
    account_holder_name VARCHAR(150) NOT NULL,
    account_number      VARCHAR(34)  NOT NULL,
    ifsc_code           VARCHAR(11)  NOT NULL,
    bank_name           VARCHAR(100) NOT NULL,
    branch_name         VARCHAR(100),
    upi_id              VARCHAR(100),
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_bank_account_number_ifsc UNIQUE (account_number, ifsc_code)
);

CREATE TABLE event (
    id                       UUID         PRIMARY KEY,
    name                     VARCHAR(200) NOT NULL,
    description              TEXT,
    receiver_bank_account_id UUID         NOT NULL REFERENCES bank_account (id),
    created_at               TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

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

CREATE TABLE seat (
    id          UUID           PRIMARY KEY,
    show_id     UUID           NOT NULL REFERENCES show (id),
    external_id VARCHAR(64)    NOT NULL,
    section     VARCHAR(64)    NOT NULL,
    price       NUMERIC(10, 2) NOT NULL CHECK (price >= 0),
    status      VARCHAR(20)    NOT NULL DEFAULT 'AVAILABLE',
    hold_id     UUID,
    CONSTRAINT uk_seat_show_external UNIQUE (show_id, external_id)
);

CREATE INDEX idx_seat_show_status ON seat (show_id, status);
CREATE INDEX idx_seat_hold_id ON seat (hold_id);
