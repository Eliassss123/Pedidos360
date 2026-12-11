package cl.duoc.pedidos360.common.events;

import java.time.Instant;
import java.util.UUID;

/** Registro de auditoría ("quién / qué / cuándo / desde dónde") del tópico {@code audit.timeline}. */
public record AuditEvent(
        UUID eventId,
        String entityType,
        String entityId,
        String action,
        String actor,
        String actorRole,
        String origin,
        String detail,
        Instant occurredAt,
        String traceId
) {
}
