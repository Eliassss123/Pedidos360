package cl.duoc.pedidos360.common.messaging;

import cl.duoc.pedidos360.common.events.AuditEvent;
import cl.duoc.pedidos360.common.events.OrderEvent;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.header.internals.RecordHeaders;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.Serializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.DelegatingByTypeSerializer;
import org.springframework.kafka.support.serializer.DeserializationException;
import org.springframework.kafka.support.serializer.JsonSerializer;
import org.springframework.messaging.converter.MessageConversionException;
import org.springframework.util.backoff.ExponentialBackOff;

/**
 * Manejo de errores de consumidores Kafka: reintentos exponenciales y, agotados,
 * publicación en un Dead Letter Topic propio del consumidor ({@code <topic>.<consumidor>.DLT}).
 * El DLT conserva el mensaje original más los metadatos del error
 * (excepción, stack, topic/partición/offset originales y el grupo consumidor).
 */
@Configuration
public class KafkaDltConfig {

    @Bean
    KafkaTemplate<String, Object> deadLetterKafkaTemplate(KafkaProperties properties) {
        Map<Class<?>, Serializer<?>> serializers = new LinkedHashMap<>();
        serializers.put(byte[].class, new ByteArraySerializer());
        serializers.put(OrderEvent.class, new JsonSerializer<>());
        serializers.put(AuditEvent.class, new JsonSerializer<>());
        return new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(
                properties.buildProducerProperties(null),
                new StringSerializer(),
                new DelegatingByTypeSerializer(serializers)));
    }

    @Bean
    DefaultErrorHandler kafkaErrorHandler(
            KafkaTemplate<String, Object> deadLetterKafkaTemplate,
            @Value("${pedidos360.kafka.consumer-name}") String consumerName,
            @Value("${spring.kafka.consumer.group-id}") String groupId) {
        var recoverer = new DeadLetterPublishingRecoverer(
                deadLetterKafkaTemplate,
                (record, ex) -> new TopicPartition(
                        record.topic() + "." + consumerName + ".DLT", record.partition()));
        recoverer.setHeadersFunction((record, ex) -> {
            var headers = new RecordHeaders();
            headers.add("x-consumer-group", groupId.getBytes(StandardCharsets.UTF_8));
            headers.add("x-failed-at", Instant.now().toString().getBytes(StandardCharsets.UTF_8));
            return headers;
        });
        var backoff = new ExponentialBackOff(1000L, 2.0);
        backoff.setMaxElapsedTime(15000L);
        var handler = new DefaultErrorHandler(recoverer, backoff);
        handler.addNotRetryableExceptions(
                IllegalArgumentException.class,
                MessageConversionException.class,
                DeserializationException.class);
        handler.setRetryListeners((record, exception, attempt) ->
                LoggerFactory.getLogger("kafka-retry").warn(
                        "Reintento {} topic={} partition={} offset={} key={} causa={}",
                        attempt, record.topic(), record.partition(), record.offset(),
                        record.key(), exception.getMessage()));
        return handler;
    }
}
