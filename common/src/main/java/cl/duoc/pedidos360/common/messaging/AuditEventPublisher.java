package cl.duoc.pedidos360.common.messaging;

import cl.duoc.pedidos360.common.events.AuditEvent;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;

/** Publica registros de auditoría en {@code audit.timeline} (clave = eventId; el tópico usa compact,delete). */
public class AuditEventPublisher {
    private static final Logger log = LoggerFactory.getLogger(AuditEventPublisher.class);
    private final KafkaTemplate<String, Object> kafka;

    public AuditEventPublisher(KafkaTemplate<String, Object> kafka) {
        this.kafka = kafka;
    }

    public void publish(String entityType, String entityId, String action,
                        String actor, String actorRole, String origin, String detail) {
        AuditEvent event = new AuditEvent(UUID.randomUUID(), entityType, entityId, action,
                actor, actorRole, origin, detail, Instant.now(), UUID.randomUUID().toString());
        kafka.send(Topology.TOPIC_AUDIT_TIMELINE, event.eventId().toString(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("No se pudo publicar auditoría {} {} {}: {}",
                                entityType, entityId, action, ex.getMessage());
                    }
                });
    }
}
