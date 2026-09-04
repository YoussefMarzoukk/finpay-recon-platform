CREATE TABLE payouts (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id),
    source_account_id UUID NOT NULL REFERENCES accounts(id),
    amount NUMERIC(19, 2) NOT NULL,
    currency CHAR(3) NOT NULL,
    external_bank_account_masked VARCHAR(80) NOT NULL,
    provider_reference VARCHAR(120),
    status VARCHAR(30) NOT NULL,
    failure_code VARCHAR(80),
    failure_reason TEXT,
    idempotency_key VARCHAR(255) NOT NULL,
    correlation_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    completed_at TIMESTAMPTZ,
    failed_at TIMESTAMPTZ
);

CREATE UNIQUE INDEX uk_payouts_user_idempotency
    ON payouts(user_id, idempotency_key);

CREATE INDEX idx_payouts_source_account_id ON payouts(source_account_id);
CREATE INDEX idx_payouts_created_at ON payouts(created_at);
CREATE INDEX idx_payouts_status ON payouts(status);
