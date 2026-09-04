package org.fintech.finpay.ledger.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.fintech.finpay.events.AuditEvent;
import org.fintech.finpay.events.EventEnvelope;
import org.fintech.finpay.events.PaymentCreatedEvent;
import org.fintech.finpay.events.PaymentCompletedEvent;
import org.fintech.finpay.events.PaymentFailedEvent;
import org.fintech.finpay.events.PayoutCompletedEvent;
import org.fintech.finpay.events.PayoutFailedEvent;
import org.fintech.finpay.events.ReconciliationMismatchEvent;
import org.fintech.finpay.ledger.domain.LedgerDirection;
import org.fintech.finpay.ledger.domain.LedgerEntryEntity;
import org.fintech.finpay.ledger.domain.LedgerEntryType;
import org.fintech.finpay.ledger.repo.LedgerEntryRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
public class LedgerService {

    private static final String ACCOUNT_DEPOSITED = "account.deposited.v1";

    private final LedgerEntryRepository ledgerEntryRepository;
    private final AuditService auditService;
    private final Clock clock;
    private final Counter entriesCreatedCounter;

    public LedgerService(
            LedgerEntryRepository ledgerEntryRepository,
            AuditService auditService,
            Clock clock,
            MeterRegistry meterRegistry
    ) {
        this.ledgerEntryRepository = ledgerEntryRepository;
        this.auditService = auditService;
        this.clock = clock;
        this.entriesCreatedCounter = Counter.builder("ledger.entries.created.total").register(meterRegistry);
    }

    public void recordPaymentCreated(EventEnvelope<PaymentCreatedEvent> event) {
        auditService.audit(event, "PAYMENT", event.payload().paymentId());
    }

    public void recordPaymentCompleted(EventEnvelope<PaymentCompletedEvent> event) {
        PaymentCompletedEvent payload = event.payload();
        ledgerEntryRepository.save(entry(
                payload.sourceAccountId(),
                payload.paymentId(),
                LedgerEntryType.PAYMENT,
                LedgerDirection.DEBIT,
                payload.amount().amount(),
                payload.amount().currency(),
                "Internal payment debit",
                event
        ));
        ledgerEntryRepository.save(entry(
                payload.destinationAccountId(),
                payload.paymentId(),
                LedgerEntryType.PAYMENT,
                LedgerDirection.CREDIT,
                payload.amount().amount(),
                payload.amount().currency(),
                "Internal payment credit",
                event
        ));
        entriesCreatedCounter.increment(2);
        auditService.audit(event, "PAYMENT", payload.paymentId());
    }

    public void recordPaymentFailed(EventEnvelope<PaymentFailedEvent> event) {
        auditService.audit(event, "PAYMENT", event.payload().paymentId());
    }

    public void recordPayoutCompleted(EventEnvelope<PayoutCompletedEvent> event) {
        PayoutCompletedEvent payload = event.payload();
        ledgerEntryRepository.save(entry(
                payload.sourceAccountId(),
                payload.payoutId(),
                LedgerEntryType.PAYOUT,
                LedgerDirection.DEBIT,
                payload.amount().amount(),
                payload.amount().currency(),
                "External payout debit",
                event
        ));
        entriesCreatedCounter.increment();
        auditService.audit(event, "PAYOUT", payload.payoutId());
    }

    public void recordPayoutFailed(EventEnvelope<PayoutFailedEvent> event) {
        auditService.audit(event, "PAYOUT", event.payload().payoutId());
    }

    public void recordReconciliationMismatch(EventEnvelope<ReconciliationMismatchEvent> event) {
        auditService.audit(event, "RECONCILIATION_MISMATCH", event.payload().mismatchId());
    }

    public void recordAuditEvent(EventEnvelope<AuditEvent> event) {
        AuditEvent payload = event.payload();
        if (ACCOUNT_DEPOSITED.equals(payload.eventType()) && payload.accountId() != null && payload.amount() != null) {
            ledgerEntryRepository.save(entry(
                    payload.accountId(),
                    payload.aggregateId(),
                    LedgerEntryType.DEPOSIT,
                    LedgerDirection.CREDIT,
                    payload.amount().amount(),
                    payload.amount().currency(),
                    payload.description(),
                    event
            ));
            entriesCreatedCounter.increment();
        }
        auditService.audit(event, payload.aggregateType(), payload.aggregateId());
    }

    private LedgerEntryEntity entry(
            UUID accountId,
            UUID transactionId,
            LedgerEntryType transactionType,
            LedgerDirection direction,
            java.math.BigDecimal amount,
            String currency,
            String description,
            EventEnvelope<?> event
    ) {
        return new LedgerEntryEntity(
                UUID.randomUUID(),
                accountId,
                transactionId,
                transactionType,
                direction,
                amount,
                currency,
                description,
                event.eventId(),
                event.correlationId(),
                Instant.now(clock)
        );
    }
}
