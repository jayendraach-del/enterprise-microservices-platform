package io.jayendra.platform.order.api;

import io.jayendra.platform.order.domain.OrderEntity;
import io.jayendra.platform.order.repository.OrderEntityRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {
    private final OrderEntityRepository repository;
    private final KafkaTemplate<String, OrderCreatedEvent> kafka;
    private final String topic;

    public OrderController(OrderEntityRepository repository, KafkaTemplate<String, OrderCreatedEvent> kafka,
                           @Value("${app.kafka.order-created-topic:order-created}") String topic) {
        this.repository=repository; this.kafka=kafka; this.topic=topic;
    }

    record CreateOrderRequest(@NotNull UUID customerId, @NotNull UUID productId, @Min(1) int quantity) {}
    record OrderCreatedEvent(UUID orderId, UUID customerId, UUID productId, int quantity, Instant occurredAt) {}
    record OrderResponse(UUID id, UUID customerId, UUID productId, int quantity, String status, Instant createdAt) {
        static OrderResponse from(OrderEntity o) {
            return new OrderResponse(o.getId(),o.getCustomerId(),o.getProductId(),o.getQuantity(),o.getStatus(),o.getCreatedAt());
        }
    }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    OrderResponse create(@Valid @RequestBody CreateOrderRequest request) {
        OrderEntity saved = repository.save(new OrderEntity(request.customerId(),request.productId(),request.quantity()));
        kafka.send(topic, saved.getId().toString(),
            new OrderCreatedEvent(saved.getId(),saved.getCustomerId(),saved.getProductId(),saved.getQuantity(),Instant.now()));
        return OrderResponse.from(saved);
    }

    @GetMapping("/{id}") OrderResponse get(@PathVariable("id") UUID id) {
        return repository.findById(id).map(OrderResponse::from)
            .orElseThrow(() -> new IllegalArgumentException("Order not found: " + id));
    }
}
