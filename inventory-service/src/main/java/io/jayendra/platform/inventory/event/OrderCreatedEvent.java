package io.jayendra.platform.inventory.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.Instant;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderCreatedEvent(UUID eventId, Integer eventVersion, UUID orderId, UUID customerId,
                                UUID productId, int quantity, Instant occurredAt) {
    public OrderCreatedEvent {
        if (orderId == null || customerId == null || productId == null || occurredAt == null || quantity <= 0) {
            throw new IllegalArgumentException("Missing order fields or non-positive quantity");
        }
        if (eventId == null) {
            eventId = orderId;
            if (eventVersion == null) {
                eventVersion = 1;
            }
        }
        if (!Integer.valueOf(1).equals(eventVersion)) {
            throw new IllegalArgumentException("Missing or unsupported event version");
        }
    }
}
