CREATE TABLE settlement_records (
    id UUID PRIMARY KEY,
    external_reference VARCHAR(120) NOT NULL,
    internal_transaction_id UUID,
    transaction_type VARCHAR(30) NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    currency CHAR(3) NOT NULL,
    status VARCHAR(30) NOT NULL,
    settled_at TIMESTAMPTZ NOT NULL,
    raw_line TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);
