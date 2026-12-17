package io.jayendra.platform.inventory;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.jayendra.platform.inventory.domain.InventoryEntity;
import io.jayendra.platform.inventory.domain.InventoryReservation.Status;
import io.jayendra.platform.inventory.event.OrderCreatedConsumer;
import io.jayendra.platform.inventory.event.OrderCreatedEvent;
import io.jayendra.platform.inventory.repository.InventoryRepository;
import io.jayendra.platform.inventory.repository.InventoryReservationRepository;
import io.jayendra.platform.inventory.repository.ProcessedEventRepository;
import io.jayendra.platform.inventory.service.InventoryReservationService;
import io.jayendra.platform.inventory.service.InventoryReservationService.Result;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest(properties = "spring.kafka.listener.auto-startup=false")
class InventoryReservationTest {
    @Autowired InventoryReservationService service;
    @Autowired InventoryRepository inventory;
    @Autowired InventoryReservationRepository reservations;
    @Autowired ProcessedEventRepository events;
    @Autowired OrderCreatedConsumer consumer;
    @Autowired ObjectMapper mapper;
    @Autowired TransactionTemplate transactions;

    private final UUID product = UUID.randomUUID();
    private final UUID order = UUID.randomUUID();

    private OrderCreatedEvent event(UUID orderId) {
        return new OrderCreatedEvent(UUID.randomUUID(), 1, orderId, UUID.randomUUID(), product, 3, Instant.now());
    }

    private void assertStock(int available, int reserved) {
        var stock = inventory.findByProductId(product).orElseThrow();
        assertThat(stock.getAvailableQuantity()).isEqualTo(available);
        assertThat(stock.getReservedQuantity()).isEqualTo(reserved);
    }

    @Test @Transactional
    void reservesAndIgnoresRedelivery() {
        inventory.saveAndFlush(new InventoryEntity(product, 3));
        var message = event(order);
        assertThat(service.process(message)).isEqualTo(Result.RESERVED);
        assertThat(service.process(message)).isEqualTo(Result.DUPLICATE_EVENT);
        assertStock(0, 3);
        var row = reservations.findByOrderId(order).orElseThrow();
        assertThat(row.getStatus()).isEqualTo(Status.RESERVED);
        assertThat(row.getQuantity()).isEqualTo(3);
        assertThat(events.findById(message.eventId()).orElseThrow().getEventType()).isEqualTo("OrderCreatedEvent");
    }

    @Test @Transactional
    void differentEventForSameOrderCannotDebitAgain() {
        inventory.saveAndFlush(new InventoryEntity(product, 7));
        service.process(event(order));
        var second = event(order);
        assertThat(service.process(second)).isEqualTo(Result.DUPLICATE_ORDER);
        assertThat(events.existsById(second.eventId())).isTrue();
        assertStock(4, 3);
    }

    @Test @Transactional
    void rejectsInsufficientStock() {
        inventory.saveAndFlush(new InventoryEntity(product, 2));
        assertThat(service.process(event(order))).isEqualTo(Result.REJECTED);
        assertThat(reservations.findByOrderId(order).orElseThrow().getStatus()).isEqualTo(Status.REJECTED);
        assertStock(2, 0);
    }

    @Test @Transactional
    void rejectsMissingStock() {
        var message = event(order);
        assertThat(service.process(message)).isEqualTo(Result.REJECTED);
        assertThat(reservations.findByOrderId(order).orElseThrow().getStatus()).isEqualTo(Status.REJECTED);
        assertThat(events.existsById(message.eventId())).isTrue();
        assertThat(inventory.findByProductId(product)).isEmpty();
    }

    @Test @Transactional
    void legacyPayloadUsesOrderIdAndSurvivesReplay() throws Exception {
        inventory.saveAndFlush(new InventoryEntity(product, 7));
        var json = mapper.createObjectNode().put("orderId", order.toString())
            .put("customerId", UUID.randomUUID().toString()).put("productId", product.toString())
            .put("quantity", 3).put("occurredAt", Instant.now().toString()).toString();
        consumer.consume(json);
        consumer.consume(json);
        assertThat(events.existsById(order)).isTrue();
        assertStock(4, 3);
    }

    @Test
    void failureAfterFlushRollsBackBothInsertsAndStock() {
        var message = event(order);
        assertThatThrownBy(() -> transactions.executeWithoutResult(tx -> {
            inventory.saveAndFlush(new InventoryEntity(product, 5));
            service.process(message);
            inventory.flush();
            throw new IllegalStateException("simulated processing failure");
        })).isInstanceOf(IllegalStateException.class).hasMessage("simulated processing failure");
        assertThat(events.existsById(message.eventId())).isFalse();
        assertThat(reservations.findByOrderId(order)).isEmpty();
        assertThat(inventory.findByProductId(product)).isEmpty();
    }

    @Test
    void concurrentCommitRollsBackStaleReservationAndAllowsRetry() {
        var winner = event(UUID.randomUUID());
        var stale = event(order);
        var stock = inventory.saveAndFlush(new InventoryEntity(product, 5));
        try {
            assertThatThrownBy(() -> transactions.executeWithoutResult(tx -> {
                // Hold a managed, stale version while another transaction commits.
                inventory.findByProductId(product).orElseThrow();
                var result = CompletableFuture.supplyAsync(() -> service.process(winner))
                    .orTimeout(15, TimeUnit.SECONDS).join();
                assertThat(result).isEqualTo(Result.RESERVED);
                service.process(stale);
            })).isInstanceOf(OptimisticLockingFailureException.class);
            assertThat(events.existsById(stale.eventId())).isFalse();
            assertThat(reservations.findByOrderId(order)).isEmpty();
            assertStock(2, 3);
            assertThat(service.process(stale)).isEqualTo(Result.REJECTED);
            assertStock(2, 3);
        } finally {
            for (var message : new OrderCreatedEvent[] {winner, stale}) {
                reservations.findByOrderId(message.orderId()).ifPresent(reservations::delete);
                events.deleteById(message.eventId());
            }
            inventory.deleteById(stock.getId());
        }
    }
}
