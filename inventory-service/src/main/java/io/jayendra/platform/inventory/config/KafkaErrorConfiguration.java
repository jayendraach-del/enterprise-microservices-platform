package io.jayendra.platform.inventory.config;

import io.jayendra.platform.inventory.event.OrderCreatedConsumer.InvalidEventException;
import org.apache.kafka.common.TopicPartition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaErrorConfiguration {
    private static final Logger log = LoggerFactory.getLogger(KafkaErrorConfiguration.class);

    @Bean
    DefaultErrorHandler inventoryErrorHandler(KafkaTemplate<Object, Object> template) {
        var deadLetters = new DeadLetterPublishingRecoverer(template,
            (record, failure) -> new TopicPartition(record.topic() + ".DLT", -1));
        deadLetters.setFailIfSendResultIsError(true);

        var handler = new DefaultErrorHandler((record, failure) -> {
            log.error("Routing failed record to DLT topic={} partition={} offset={} key={}",
                record.topic(), record.partition(), record.offset(), record.key(), failure);
            deadLetters.accept(record, failure);
        }, new FixedBackOff(1000L, 3L));
        handler.addNotRetryableExceptions(InvalidEventException.class);
        handler.setResetStateOnExceptionChange(false);
        return handler;
    }
}
