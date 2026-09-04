package org.fintech.finpay.core.integration;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.fintech.finpay.core.outbox.OutboxEventEntity;
import org.fintech.finpay.core.outbox.OutboxEventFactory;
import org.fintech.finpay.core.outbox.OutboxEventRepository;
import org.fintech.finpay.core.outbox.OutboxPublisher;
import org.fintech.finpay.core.outbox.OutboxStatus;
import org.fintech.finpay.events.MoneyDto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Properties;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = {
        "app.outbox.enabled=true",
        "app.outbox.batch-size=10",
        "app.outbox.fixed-delay-ms=600000"
})
class OutboxPublisherIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    @Container
    static final KafkaContainer KAFKA = new KafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.8.0"));

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private OutboxEventFactory outboxEventFactory;

    @Autowired
    private OutboxPublisher outboxPublisher;

    @DynamicPropertySource
    static void containerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
        registry.add("app.admin.seed.enabled", () -> "false");
    }

    @Test
    void publisherSendsOutboxEventToKafkaAndMarksRowPublished() {
        UUID paymentId = UUID.randomUUID();
        OutboxEventEntity event = outboxEventRepository.save(outboxEventFactory.paymentCompleted(
                paymentId,
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                new MoneyDto(new BigDecimal("25.00"), "EUR"),
                UUID.randomUUID(),
                Instant.parse("2026-06-06T10:00:00Z")
        ));

        try (KafkaConsumer<String, String> consumer = kafkaConsumer()) {
            consumer.subscribe(List.of(OutboxEventFactory.PAYMENT_COMPLETED));
            consumer.poll(Duration.ofMillis(250));

            outboxPublisher.publishPendingEvents();

            ConsumerRecord<String, String> record = pollForRecord(consumer, OutboxEventFactory.PAYMENT_COMPLETED);
            OutboxEventEntity updatedEvent = outboxEventRepository.findById(event.getId()).orElseThrow();

            assertThat(record.key()).isEqualTo(event.getPartitionKey());
            assertThat(record.value()).contains(paymentId.toString());
            assertThat(updatedEvent.getStatus()).isEqualTo(OutboxStatus.PUBLISHED);
            assertThat(updatedEvent.getPublishedAt()).isNotNull();
        }
    }

    private KafkaConsumer<String, String> kafkaConsumer() {
        Properties properties = new Properties();
        properties.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers());
        properties.put(ConsumerConfig.GROUP_ID_CONFIG, "outbox-it-" + UUID.randomUUID());
        properties.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        properties.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        properties.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        return new KafkaConsumer<>(properties);
    }

    private ConsumerRecord<String, String> pollForRecord(KafkaConsumer<String, String> consumer, String topic) {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (System.nanoTime() < deadline) {
            for (ConsumerRecord<String, String> record : consumer.poll(Duration.ofMillis(500))) {
                if (topic.equals(record.topic())) {
                    return record;
                }
            }
        }
        throw new AssertionError("Expected Kafka record was not published to " + topic);
    }
}
