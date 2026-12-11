package cl.duoc.pedidos360.audit.messaging;

import cl.duoc.pedidos360.audit.domain.AuditEntry;
import cl.duoc.pedidos360.audit.domain.AuditEntryRepository;
import cl.duoc.pedidos360.common.events.AuditEvent;
import cl.duoc.pedidos360.common.messaging.Topology;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

/** Consume {@code audit.timeline} y persiste cada evento una sola vez (idempotente por eventId). */
@Component
public class AuditTimelineConsumer {
    private static final Logger log = LoggerFactory.getLogger(AuditTimelineConsumer.class);
    private final AuditEntryRepository repository;

    public AuditTimelineConsumer(AuditEntryRepository repository) {
        this.repository = repository;
    }

    @KafkaListener(topics = Topology.TOPIC_AUDIT_TIMELINE, groupId = "${spring.kafka.consumer.group-id}")
    public void onAudit(AuditEvent event,
                        @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
                        @Header(KafkaHeaders.OFFSET) long offset) {
        validate(event);
        String eventId = event.eventId().toString();
        if (repository.existsByEventId(eventId)) {
            log.debug("Evento de auditoría duplicado ignorado eventId={}", eventId);
            return;
        }
        repository.save(new AuditEntry(eventId, event.entityType(), event.entityId(), event.action(),
                event.actor(), event.actorRole(), event.origin(), event.detail(), event.occurredAt()));
        log.info("Auditoría guardada {} {} {} por {} partition={} offset={}",
                event.entityType(), event.entityId(), event.action(), event.actor(), partition, offset);
    }

    static void validate(AuditEvent e) {
        if (e == null || e.eventId() == null || isBlank(e.entityType()) || isBlank(e.entityId())
                || isBlank(e.action()) || isBlank(e.actor()) || e.occurredAt() == null) {
            throw new IllegalArgumentException("El evento de auditoría contiene campos obligatorios inválidos");
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
