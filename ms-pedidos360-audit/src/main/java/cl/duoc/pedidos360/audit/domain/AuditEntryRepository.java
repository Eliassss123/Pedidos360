package cl.duoc.pedidos360.audit.domain;

import java.time.Instant;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface AuditEntryRepository extends JpaRepository<AuditEntry, Long>, JpaSpecificationExecutor<AuditEntry> {

    boolean existsByEventId(String eventId);

    static Specification<AuditEntry> withFilters(String actor, String action, String entityType,
                                                 String entityId, Instant from, Instant to) {
        return (root, query, cb) -> {
            var p = cb.conjunction();
            if (actor != null && !actor.isBlank()) {
                p = cb.and(p, cb.like(cb.lower(root.<String>get("actor")), "%" + actor.toLowerCase() + "%"));
            }
            if (action != null && !action.isBlank()) {
                p = cb.and(p, cb.equal(root.get("action"), action));
            }
            if (entityType != null && !entityType.isBlank()) {
                p = cb.and(p, cb.equal(root.get("entityType"), entityType));
            }
            if (entityId != null && !entityId.isBlank()) {
                p = cb.and(p, cb.equal(root.get("entityId"), entityId));
            }
            if (from != null) {
                p = cb.and(p, cb.greaterThanOrEqualTo(root.<Instant>get("occurredAt"), from));
            }
            if (to != null) {
                p = cb.and(p, cb.lessThanOrEqualTo(root.<Instant>get("occurredAt"), to));
            }
            return p;
        };
    }
}
