package cl.duoc.pedidos360.audit.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;

/** Línea de tiempo de auditoría: quién (actor/rol), qué (acción/entidad), cuándo y desde dónde (origen). */
@Entity
@Table(name = "P360_AUDIT_ENTRY", indexes = {
        @Index(name = "IDX_AUDIT_ENTITY", columnList = "ENTITY_TYPE,ENTITY_ID"),
        @Index(name = "IDX_AUDIT_TIME", columnList = "OCCURRED_AT")})
public class AuditEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "EVENT_ID", nullable = false, unique = true, length = 36)
    private String eventId;

    @Column(name = "ENTITY_TYPE", nullable = false, length = 40)
    private String entityType;

    @Column(name = "ENTITY_ID", nullable = false, length = 64)
    private String entityId;

    @Column(name = "ACTION", nullable = false, length = 60)
    private String action;

    @Column(name = "ACTOR", nullable = false, length = 254)
    private String actor;

    @Column(name = "ACTOR_ROLE", length = 30)
    private String actorRole;

    @Column(name = "ORIGIN", length = 64)
    private String origin;

    @Column(name = "DETAIL", length = 400)
    private String detail;

    @Column(name = "OCCURRED_AT", nullable = false)
    private Instant occurredAt;

    @Column(name = "RECEIVED_AT", nullable = false)
    private Instant receivedAt = Instant.now();

    protected AuditEntry() {
    }

    public AuditEntry(String eventId, String entityType, String entityId, String action, String actor,
                      String actorRole, String origin, String detail, Instant occurredAt) {
        this.eventId = eventId;
        this.entityType = entityType;
        this.entityId = entityId;
        this.action = action;
        this.actor = actor;
        this.actorRole = actorRole;
        this.origin = origin;
        this.detail = detail == null || detail.length() <= 400 ? detail : detail.substring(0, 400);
        this.occurredAt = occurredAt;
    }

    public Long getId() { return id; }
    public String getEventId() { return eventId; }
    public String getEntityType() { return entityType; }
    public String getEntityId() { return entityId; }
    public String getAction() { return action; }
    public String getActor() { return actor; }
    public String getActorRole() { return actorRole; }
    public String getOrigin() { return origin; }
    public String getDetail() { return detail; }
    public Instant getOccurredAt() { return occurredAt; }
    public Instant getReceivedAt() { return receivedAt; }
}
