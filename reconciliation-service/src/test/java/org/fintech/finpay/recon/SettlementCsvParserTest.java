package org.fintech.finpay.recon;

import org.fintech.finpay.recon.settlement.SettlementCsvParser;
import org.junit.jupiter.api.Test;

import java.io.StringReader;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SettlementCsvParserTest {

    private final SettlementCsvParser parser = new SettlementCsvParser();

    @Test
    void parsesBlueprintSettlementCsvFormat() {
        String csv = """
                external_reference,internal_transaction_id,transaction_type,amount,currency,status,settled_at
                EXT-001,11111111-1111-1111-1111-111111111111,PAYMENT,100.00,EUR,COMPLETED,2026-06-06T10:05:00Z
                EXT-002,22222222-2222-2222-2222-222222222222,PAYOUT,250.00,eur,completed,2026-06-06T10:06:00Z
                """;

        var records = parser.parse(new StringReader(csv));

        assertThat(records).hasSize(2);
        assertThat(records.getFirst().externalReference()).isEqualTo("EXT-001");
        assertThat(records.getFirst().internalTransactionId()).isEqualTo(UUID.fromString("11111111-1111-1111-1111-111111111111"));
        assertThat(records.getFirst().amount()).isEqualByComparingTo(new BigDecimal("100.00"));
        assertThat(records.getFirst().settledAt()).isEqualTo(Instant.parse("2026-06-06T10:05:00Z"));
        assertThat(records.get(1).currency()).isEqualTo("EUR");
        assertThat(records.get(1).status()).isEqualTo("COMPLETED");
    }

    @Test
    void rejectsInvalidHeader() {
        assertThatThrownBy(() -> parser.parse(new StringReader("bad_header\n")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Settlement CSV header is invalid");
    }
}
