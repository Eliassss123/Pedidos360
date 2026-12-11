package cl.duoc.pedidos360.common.messaging;

import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.serializer.JsonSerializer;

/** Productor Kafka JSON (acks=all, idempotente; se configura en application.yml). */
@Configuration
public class KafkaProducerConfig {

    @Bean
    KafkaTemplate<String, Object> kafkaTemplate(KafkaProperties properties) {
        return new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(
                properties.buildProducerProperties(null),
                new StringSerializer(),
                new JsonSerializer<>()));
    }

    @Bean
    AuditEventPublisher auditEventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        return new AuditEventPublisher(kafkaTemplate);
    }
}
