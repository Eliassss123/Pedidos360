package cl.duoc.pedidos360.audit.api;

import cl.duoc.pedidos360.audit.domain.AuditEntry;
import java.time.Instant;

public record AuditEntryResponse(Long id, String eventId, String entityType, String entityId, String action,
                                 String actor, String actorRole, String origin, String detail,
                                 Instant occurredAt) {
    public static AuditEntryResponse from(AuditEntry e) {
        return new AuditEntryResponse(e.getId(), e.getEventId(), e.getEntityType(), e.getEntityId(),
                e.getAction(), e.getActor(), e.getActorRole(), e.getOrigin(), e.getDetail(), e.getOccurredAt());
    }
}
