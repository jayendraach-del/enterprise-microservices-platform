package io.jayendra.platform.inventory.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.jayendra.platform.inventory.service.InventoryReservationService;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.dao.OptimisticLockingFailureException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class OrderCreatedConsumerTest {
    private final InventoryReservationService service = mock(InventoryReservationService.class);
    private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
    private final OrderCreatedConsumer consumer = new OrderCreatedConsumer(mapper, service);
    private final OrderCreatedEvent event = new OrderCreatedEvent(UUID.randomUUID(), 1, UUID.randomUUID(),
        UUID.randomUUID(), UUID.randomUUID(), 2, Instant.parse("2026-01-01T00:00:00Z"));

    @Test
    void invalidPayloadsNeverReachTheDatabase() {
        com.fasterxml.jackson.databind.node.ObjectNode json = mapper.valueToTree(event);
        for (String payload : new String[] {null, "null", "{", "{}",
                json.deepCopy().put("quantity", 0).toString(),
                json.deepCopy().put("quantity", -1).toString(),
                json.deepCopy().put("eventVersion", 2).toString()}) {
            assertThatThrownBy(() -> consumer.consume(payload))
                .isInstanceOf(OrderCreatedConsumer.InvalidEventException.class);
        }
        verifyNoInteractions(service);
    }

    @Test
    void propagatesConcurrencyFailuresForKafkaRetry() throws Exception {
        var failure = new OptimisticLockingFailureException("stale stock");
        when(service.process(event)).thenThrow(failure);
        assertThatThrownBy(() -> consumer.consume(mapper.writeValueAsString(event))).isSameAs(failure);
    }
}
