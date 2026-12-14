
package io.jayendra.platform.order.outbox;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class OutboxPublisherService {

    private static final int MAX_ATTEMPTS = 10;
    private static final Logger log =
            LoggerFactory.getLogger(OutboxPublisherService.class);

    private final OutboxEventRepository repository;
    private final KafkaTemplate<String, String> kafka;
    private final String topic;

    public OutboxPublisherService(
            OutboxEventRepository repository,
            KafkaTemplate<String, String> kafka,
            @Value("${app.kafka.order-created-topic:order-created}")
            String topic
    ) {
        this.repository = repository;
        this.kafka = kafka;
        this.topic = topic;
    }

    @Transactional
    public void publishPendingEvents() {

        List<OutboxEvent> events = repository.findPendingEvents(
                "PENDING",
                Instant.now(),
                PageRequest.of(0, 20)
        );

        for (OutboxEvent event : events) {
            try {
                kafka.send(
                        topic,
                        event.getAggregateId().toString(),
                        event.getPayload()
                ).get(10, TimeUnit.SECONDS);

                event.markPublished();

                System.out.println(
                        "Published outbox event: " + event.getId()
                );

            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();

                recordFailure(event, ex);
                break;

            } catch (Exception ex) {
                recordFailure(event, ex);
            }
        }
    }

    private void recordFailure(OutboxEvent event, Exception ex) {

        int nextAttempt = event.getAttempts() + 1;

        long delaySeconds = Math.min(
                256L,
                1L << Math.min(nextAttempt - 1, 8)
        );

        boolean terminal = nextAttempt >= MAX_ATTEMPTS;

        Throwable cause = ex;

        while (cause.getCause() != null
                && cause.getCause() != cause) {
            cause = cause.getCause();
        }

        String errorMessage = cause.toString();

        event.recordFailure(
                errorMessage,
                Instant.now().plusSeconds(delaySeconds),
                terminal
        );

        log.error(
                "Outbox publishing failed. eventId={}, aggregateId={}, " +
                        "attempt={}, terminal={}, retryDelaySeconds={}",
                event.getId(),
                event.getAggregateId(),
                nextAttempt,
                terminal,
                delaySeconds,
                ex
        );
    }

}
