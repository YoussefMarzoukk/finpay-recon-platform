package org.fintech.finpay.recon.settlement;

import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Component
public class SettlementCsvParser {

    private static final String EXPECTED_HEADER = "external_reference,internal_transaction_id,transaction_type,amount,currency,status,settled_at";

    public List<ParsedSettlementRecord> parse(Reader reader) {
        try (BufferedReader bufferedReader = new BufferedReader(reader)) {
            String header = bufferedReader.readLine();
            if (header == null || !EXPECTED_HEADER.equals(header.trim())) {
                throw new IllegalArgumentException("Settlement CSV header is invalid");
            }

            List<ParsedSettlementRecord> records = new ArrayList<>();
            String line;
            while ((line = bufferedReader.readLine()) != null) {
                if (!line.isBlank()) {
                    records.add(parseLine(line));
                }
            }
            return records;
        } catch (IOException exception) {
            throw new IllegalArgumentException("Settlement CSV cannot be read", exception);
        }
    }

    private ParsedSettlementRecord parseLine(String line) {
        String[] columns = line.split(",", -1);
        if (columns.length != 7) {
            throw new IllegalArgumentException("Settlement CSV row must contain 7 columns");
        }

        return new ParsedSettlementRecord(
                requireText(columns[0], "external_reference"),
                parseUuid(columns[1]),
                requireText(columns[2], "transaction_type").toUpperCase(Locale.ROOT),
                new BigDecimal(requireText(columns[3], "amount")).setScale(2, RoundingMode.UNNECESSARY),
                requireText(columns[4], "currency").toUpperCase(Locale.ROOT),
                requireText(columns[5], "status").toUpperCase(Locale.ROOT),
                Instant.parse(requireText(columns[6], "settled_at")),
                line
        );
    }

    private UUID parseUuid(String value) {
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : UUID.fromString(trimmed);
    }

    private String requireText(String value, String fieldName) {
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException(fieldName + " is required");
        }
        return trimmed;
    }

    public record ParsedSettlementRecord(
            String externalReference,
            UUID internalTransactionId,
            String transactionType,
            BigDecimal amount,
            String currency,
            String status,
            Instant settledAt,
            String rawLine
    ) {
    }
}
