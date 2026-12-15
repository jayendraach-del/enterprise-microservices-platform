package io.jayendra.platform.inventory.api;

import io.jayendra.platform.inventory.domain.InventoryEntity;
import io.jayendra.platform.inventory.service.InventoryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/inventory")
public class InventoryController {
    private final InventoryService service;

    public InventoryController(InventoryService service) {
        this.service = service;
    }

    record InitializeInventoryRequest(@NotNull UUID productId, @NotNull @PositiveOrZero Integer availableQuantity) {}

    record InventoryResponse(UUID id, UUID productId, int availableQuantity, int reservedQuantity,
                             long version, Instant updatedAt) {
        static InventoryResponse from(InventoryEntity stock) {
            return new InventoryResponse(stock.getId(), stock.getProductId(), stock.getAvailableQuantity(),
                stock.getReservedQuantity(), stock.getVersion(), stock.getUpdatedAt());
        }
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    InventoryResponse initialize(@Valid @RequestBody InitializeInventoryRequest request) {
        return InventoryResponse.from(service.initialize(request.productId(), request.availableQuantity()));
    }

    @GetMapping("/{productId}")
    InventoryResponse get(@PathVariable("productId") UUID productId) {
        return InventoryResponse.from(service.get(productId));
    }
}
