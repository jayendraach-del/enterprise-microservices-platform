package io.jayendra.platform.order.event;

import java.time.Instant;
import java.util.UUID;

public record OrderCreatedEvent(
        UUID eventId,
        int eventVersion,
        UUID orderId,
        UUID customerId,
        UUID productId,
        int quantity,
        Instant occurredAt
) {}

