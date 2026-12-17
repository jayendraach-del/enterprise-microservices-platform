package io.jayendra.platform.inventory.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectReader;
import io.jayendra.platform.inventory.service.InventoryReservationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderCreatedConsumer {
    private static final Logger log = LoggerFactory.getLogger(OrderCreatedConsumer.class);
    private final ObjectReader reader;
    private final InventoryReservationService reservations;

    public OrderCreatedConsumer(ObjectMapper mapper, InventoryReservationService reservations) {
        this.reader = mapper.readerFor(OrderCreatedEvent.class)
            .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .without(DeserializationFeature.ACCEPT_FLOAT_AS_INT);
        this.reservations = reservations;
    }

    @KafkaListener(topics = "${app.kafka.order-created-topic}")
    public void consume(@org.springframework.messaging.handler.annotation.Payload(required = false) String payload) {
        OrderCreatedEvent event;
        if (payload == null) {
            throw new InvalidEventException("Tombstone on order-created", null);
        }
        try {
            event = reader.readValue(payload);
        } catch (JsonProcessingException ex) {
            throw new InvalidEventException("Invalid OrderCreatedEvent", ex);
        }
        if (event == null) {
            throw new InvalidEventException("Null OrderCreatedEvent", null);
        }

        try {
            var result = reservations.process(event);
            log.info("OrderCreatedEvent result={} eventId={} orderId={} productId={}",
                result, event.eventId(), event.orderId(), event.productId());
        } catch (RuntimeException ex) {
            log.error("Reservation failed eventId={} orderId={} productId={}",
                event.eventId(), event.orderId(), event.productId(), ex);
            throw ex;
        }
    }

    public static class InvalidEventException extends RuntimeException {
        InvalidEventException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
