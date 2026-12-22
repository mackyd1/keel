CREATE TABLE users (
    id              UUID PRIMARY KEY,
    email           VARCHAR(320) NOT NULL UNIQUE,
    password_hash   VARCHAR(100) NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE accounts (
    id              UUID PRIMARY KEY,
    owner_id        UUID REFERENCES users (id),
    name            VARCHAR(80) NOT NULL,
    currency        VARCHAR(3) NOT NULL,
    balance_cents   BIGINT NOT NULL,
    system_account  BOOLEAN NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT accounts_currency_iso CHECK (currency ~ '^[A-Z]{3}$'),
    CONSTRAINT accounts_owner_required CHECK (system_account OR owner_id IS NOT NULL)
);

CREATE TABLE transfers (
    id                  UUID PRIMARY KEY,
    requested_by        UUID NOT NULL REFERENCES users (id),
    idempotency_key     VARCHAR(80) NOT NULL,
    from_account_id     UUID NOT NULL REFERENCES accounts (id),
    to_account_id       UUID NOT NULL REFERENCES accounts (id),
    amount_cents        BIGINT NOT NULL CHECK (amount_cents > 0),
    currency            VARCHAR(3) NOT NULL,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT transfers_distinct_accounts CHECK (from_account_id <> to_account_id),
    CONSTRAINT transfers_idempotency UNIQUE (requested_by, idempotency_key)
);

CREATE TABLE ledger_entries (
    id              UUID PRIMARY KEY,
    transfer_id     UUID NOT NULL REFERENCES transfers (id),
    account_id      UUID NOT NULL REFERENCES accounts (id),
    amount_cents    BIGINT NOT NULL CHECK (amount_cents <> 0),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX ledger_entries_account_created_idx
    ON ledger_entries (account_id, created_at DESC);

-- Issuance account used for demo deposits. Balance may go negative.
INSERT INTO accounts (id, owner_id, name, currency, balance_cents, system_account)
VALUES ('00000000-0000-0000-0000-000000000001', NULL, 'system:issuance:CAD', 'CAD', 0, TRUE);
