package cl.duoc.pedidos360.common.messaging;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.slf4j.MDC;

/**
 * Envelope común de todos los comandos RabbitMQ:
 * type, eventId, timestamp, traceId y correlationId (mas el payload de la tarea).
 */
public record MessageEnvelope(
        String type,
        String eventId,
        Instant timestamp,
        String traceId,
        String correlationId,
        Map<String, Object> payload
) {
    public static MessageEnvelope of(String type, String correlationId, Map<String, Object> payload) {
        String trace = MDC.get("traceId");
        return new MessageEnvelope(
                type,
                UUID.randomUUID().toString(),
                Instant.now(),
                trace != null ? trace : UUID.randomUUID().toString(),
                correlationId,
                payload);
    }
}
