package org.fintech.finpay.recon.settlement;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.Reader;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class SettlementImportService {

    private final SettlementCsvParser settlementCsvParser;
    private final SettlementRecordRepository settlementRecordRepository;
    private final Clock clock;
    private final Counter importedCounter;

    public SettlementImportService(
            SettlementCsvParser settlementCsvParser,
            SettlementRecordRepository settlementRecordRepository,
            Clock clock,
            MeterRegistry meterRegistry
    ) {
        this.settlementCsvParser = settlementCsvParser;
        this.settlementRecordRepository = settlementRecordRepository;
        this.clock = clock;
        this.importedCounter = Counter.builder("settlement.records.imported.total").register(meterRegistry);
    }

    @Transactional
    public SettlementImportResponse importCsv(Reader reader) {
        Instant now = Instant.now(clock);
        List<SettlementRecordEntity> records = settlementCsvParser.parse(reader)
                .stream()
                .map(record -> new SettlementRecordEntity(
                        UUID.randomUUID(),
                        record.externalReference(),
                        record.internalTransactionId(),
                        record.transactionType(),
                        record.amount(),
                        record.currency(),
                        record.status(),
                        record.settledAt(),
                        record.rawLine(),
                        now
                ))
                .toList();

        settlementRecordRepository.saveAll(records);
        importedCounter.increment(records.size());
        return new SettlementImportResponse(records.size());
    }
}
