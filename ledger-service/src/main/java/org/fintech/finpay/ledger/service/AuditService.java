package org.fintech.finpay.ledger.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.fintech.finpay.events.EventEnvelope;
import org.fintech.finpay.ledger.domain.AuditEventEntity;
import org.fintech.finpay.ledger.repo.AuditEventRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
public class AuditService {

    private final AuditEventRepository auditEventRepository;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public AuditService(
            AuditEventRepository auditEventRepository,
            ObjectMapper objectMapper,
            Clock clock
    ) {
        this.auditEventRepository = auditEventRepository;
        this.objectMapper = objectMapper.copy().findAndRegisterModules();
        this.clock = clock;
    }

    public void audit(EventEnvelope<?> event, String aggregateType, UUID aggregateId) {
        auditEventRepository.save(new AuditEventEntity(
                UUID.randomUUID(),
                event.eventId(),
                event.eventType(),
                aggregateId,
                aggregateType,
                event.correlationId(),
                objectMapper.valueToTree(event),
                Instant.now(clock)
        ));
    }
}
