-- CardCraft schema. Matches the DATABASE section of docs/CONTRACT.md.
-- PostgreSQL runs this file only when its data volume is empty.
-- Hibernate must not change the schema (ddl-auto=none).

CREATE TABLE customers (
    id              BIGSERIAL PRIMARY KEY,
    full_name       VARCHAR(255) NOT NULL,
    email           VARCHAR(255) NOT NULL,
    phone           VARCHAR(10)  NOT NULL,
    document_type   VARCHAR(30)  NOT NULL,  -- PASSPORT, NATIONAL_ID, DRIVING_LICENSE
    document_number VARCHAR(20)  NOT NULL UNIQUE
);

CREATE TABLE applications (
    id                  BIGSERIAL PRIMARY KEY,
    customer_id         BIGINT       NOT NULL REFERENCES customers (id),
    employer_name       VARCHAR(255) NOT NULL,
    annual_salary       NUMERIC      NOT NULL,
    existing_card_count INT          NOT NULL,
    status              VARCHAR(30)  NOT NULL DEFAULT 'PENDING',  -- PENDING, APPROVED, DOCUMENTS_REQUIRED
    score               INT,          -- null until scored
    card_type           VARCHAR(20),  -- PLATINUM, GOLD, VISA or null
    credit_limit        NUMERIC,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_applications_customer_id ON applications (customer_id);

CREATE TABLE credit_scores (
    document_number VARCHAR(20) PRIMARY KEY,
    score           INT         NOT NULL,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE cards (
    id               BIGSERIAL PRIMARY KEY,
    application_id   BIGINT       NOT NULL UNIQUE,
    card_number      VARCHAR(16)  NOT NULL UNIQUE,
    card_type        VARCHAR(20),
    credit_limit     NUMERIC,
    document_number  VARCHAR(20)  NOT NULL,
    pin_hash         VARCHAR(255),  -- null until the customer sets a PIN
    temp_pin         VARCHAR(255),  -- cleared after it is returned once
    first_login_done BOOLEAN      NOT NULL DEFAULT FALSE
);

CREATE TABLE audit_log (
    id         BIGSERIAL PRIMARY KEY,
    card_id    BIGINT,
    action     VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);
