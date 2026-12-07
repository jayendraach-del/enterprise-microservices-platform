
package io.jayendra.platform.order.api;

import io.jayendra.platform.order.domain.OrderEntity;
import io.jayendra.platform.order.repository.OrderEntityRepository;
import io.jayendra.platform.order.service.OrderApplicationService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderEntityRepository repository;
    private final OrderApplicationService orderService;

    public OrderController(
            OrderEntityRepository repository,
            OrderApplicationService orderService
    ) {
        this.repository = repository;
        this.orderService = orderService;
    }

    record CreateOrderRequest(
            @NotNull UUID customerId,
            @NotNull UUID productId,
            @Min(1) int quantity
    ) {}

    record OrderResponse(
            UUID id,
            UUID customerId,
            UUID productId,
            int quantity,
            String status,
            Instant createdAt
    ) {
        static OrderResponse from(OrderEntity order) {
            return new OrderResponse(
                    order.getId(),
                    order.getCustomerId(),
                    order.getProductId(),
                    order.getQuantity(),
                    order.getStatus(),
                    order.getCreatedAt()
            );
        }
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse create(
            @Valid @RequestBody CreateOrderRequest request
    ) {
        OrderEntity saved = orderService.createOrder(
                request.customerId(),
                request.productId(),
                request.quantity()
        );

        return OrderResponse.from(saved);
    }

    @GetMapping("/{id}")
    public OrderResponse get(@PathVariable("id") UUID id) {
        return repository.findById(id)
                .map(OrderResponse::from)
                .orElseThrow(() ->
                        new IllegalArgumentException("Order not found: " + id)
                );
    }
}
