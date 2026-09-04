ALTER TABLE settlement_records
    ALTER COLUMN currency TYPE VARCHAR(3) USING currency::VARCHAR(3);

ALTER TABLE reconciliation_mismatches
    ALTER COLUMN currency TYPE VARCHAR(3) USING currency::VARCHAR(3);
