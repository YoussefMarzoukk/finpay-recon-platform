CREATE TABLE reconciliation_runs (
    id UUID PRIMARY KEY,
    started_at TIMESTAMPTZ NOT NULL,
    completed_at TIMESTAMPTZ,
    status VARCHAR(30) NOT NULL,
    total_records INT NOT NULL DEFAULT 0,
    mismatch_count INT NOT NULL DEFAULT 0
);

CREATE TABLE reconciliation_mismatches (
    id UUID PRIMARY KEY,
    reconciliation_run_id UUID NOT NULL REFERENCES reconciliation_runs(id),
    mismatch_type VARCHAR(80) NOT NULL,
    internal_transaction_id UUID,
    external_reference VARCHAR(120),
    internal_amount NUMERIC(19, 2),
    external_amount NUMERIC(19, 2),
    currency CHAR(3),
    details TEXT,
    resolved BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL
);
