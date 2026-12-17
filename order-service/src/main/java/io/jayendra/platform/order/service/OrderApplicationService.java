package io.jayendra.platform.order.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.jayendra.platform.order.domain.OrderEntity;
import io.jayendra.platform.order.event.OrderCreatedEvent;
import io.jayendra.platform.order.outbox.OutboxEvent;
import io.jayendra.platform.order.outbox.OutboxEventRepository;
import io.jayendra.platform.order.repository.OrderEntityRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class OrderApplicationService {

    private final OrderEntityRepository orderRepository;
    private final OutboxEventRepository outboxRepository;
    private final ObjectMapper objectMapper;

    public OrderApplicationService(
            OrderEntityRepository orderRepository,
            OutboxEventRepository outboxRepository,
            ObjectMapper objectMapper
    ) {
        this.orderRepository = orderRepository;
        this.outboxRepository = outboxRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public OrderEntity createOrder(
            UUID customerId,
            UUID productId,
            int quantity
    ) {
        // 1. Save the order
        OrderEntity order = orderRepository.save(
                new OrderEntity(customerId, productId, quantity)
        );

        // 2. Create the event
        OrderCreatedEvent event = new OrderCreatedEvent(
                UUID.randomUUID(),
                1,
                order.getId(),
                order.getCustomerId(),
                order.getProductId(),
                order.getQuantity(),
                Instant.now()
        );

        // 3. Serialize event
        final String payload;

        try {
            payload = objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(
                    "Unable to serialize OrderCreatedEvent", e
            );
        }

        // 4. Save event to outbox
        OutboxEvent outboxEvent = new OutboxEvent(
                "ORDER",
                order.getId(),
                "OrderCreatedEvent",
                payload
        );

        outboxRepository.save(outboxEvent);

        return order;
    }
}

