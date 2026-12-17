package io.jayendra.platform.order;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.jayendra.platform.order.event.OrderCreatedEvent;
import io.jayendra.platform.order.outbox.OutboxEvent;
import io.jayendra.platform.order.service.OrderApplicationService;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class OrderApplicationTest {
    @Test void contextLoads() { }

    @Test @Transactional
    void retryKeepsOriginalEventIdentity(@Autowired OrderApplicationService orders,
            @Autowired EntityManager em, @Autowired ObjectMapper mapper) throws Exception {
        var order = orders.createOrder(UUID.randomUUID(), UUID.randomUUID(), 2);
        var row = em.createQuery("select e from OutboxEvent e where e.aggregateId = :id", OutboxEvent.class)
            .setParameter("id", order.getId()).getSingleResult();
        var payload = row.getPayload();
        var event = mapper.readValue(payload, OrderCreatedEvent.class);
        assertThat(event.eventId()).isNotNull().isNotEqualTo(order.getId());
        assertThat(event.eventVersion()).isEqualTo(1);
        assertThat(event.orderId()).isEqualTo(order.getId());
        row.recordFailure("retry", Instant.now(), false);
        em.flush();
        em.clear();
        assertThat(em.find(OutboxEvent.class, row.getId()).getPayload()).isEqualTo(payload);
    }
}
