package io.jayendra.platform.inventory.service;

import io.jayendra.platform.inventory.domain.InventoryReservation.Status;
import io.jayendra.platform.inventory.event.OrderCreatedEvent;
import io.jayendra.platform.inventory.repository.InventoryRepository;
import io.jayendra.platform.inventory.repository.InventoryReservationRepository;
import io.jayendra.platform.inventory.repository.ProcessedEventRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryReservationService {
    public enum Result { RESERVED, REJECTED, DUPLICATE_EVENT, DUPLICATE_ORDER }

    private final ProcessedEventRepository events;
    private final InventoryReservationRepository reservations;
    private final InventoryRepository inventory;

    public InventoryReservationService(ProcessedEventRepository events,
                                       InventoryReservationRepository reservations,
                                       InventoryRepository inventory) {
        this.events = events;
        this.reservations = reservations;
        this.inventory = inventory;
    }

    @Transactional
    public Result process(OrderCreatedEvent event) {
        if (events.claim(event.eventId()) == 0) {
            return Result.DUPLICATE_EVENT;
        }

        var stock = inventory.findByProductId(event.productId());
        var status = stock.isPresent() && stock.get().getAvailableQuantity() >= event.quantity()
            ? Status.RESERVED : Status.REJECTED;

        // Win the order constraint before changing stock, even for a different event ID.
        if (reservations.insertIfAbsent(UUID.randomUUID(), event.orderId(), event.productId(),
                event.quantity(), status.name()) == 0) {
            return Result.DUPLICATE_ORDER;
        }
        if (status == Status.REJECTED) {
            return Result.REJECTED;
        }

        // JPA checks the stock version at flush. A conflict rolls back both inserts.
        stock.orElseThrow().reserve(event.quantity());
        return Result.RESERVED;
    }
}
