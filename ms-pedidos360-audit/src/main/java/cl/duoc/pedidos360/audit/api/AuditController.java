package cl.duoc.pedidos360.audit.api;

import cl.duoc.pedidos360.audit.domain.AuditEntryRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** API de solo lectura: no existe ningún endpoint que modifique la auditoría. */
@RestController
@RequestMapping("/api/audit")
@PreAuthorize("hasAnyRole('Admin','Auditor')")
public class AuditController {
    private static final int MAX_PAGE_SIZE = 500;
    private final AuditEntryRepository repository;

    public AuditController(AuditEntryRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/events")
    public List<AuditEntryResponse> events(@RequestParam(required = false) String user,
                                           @RequestParam(required = false) String action,
                                           @RequestParam(required = false) String entityType,
                                           @RequestParam(required = false) String entityId,
                                           @RequestParam(required = false) Instant from,
                                           @RequestParam(required = false) Instant to,
                                           @RequestParam(defaultValue = "200") int size) {
        int pageSize = Math.max(1, Math.min(size, MAX_PAGE_SIZE));
        return repository.findAll(
                        AuditEntryRepository.withFilters(user, action, entityType, entityId, from, to),
                        PageRequest.of(0, pageSize, Sort.by(Sort.Direction.DESC, "occurredAt")))
                .map(AuditEntryResponse::from).getContent();
    }

    /** Timeline completo de un pedido, del más antiguo al más reciente. */
    @GetMapping("/orders/{orderId}/timeline")
    public List<AuditEntryResponse> orderTimeline(@PathVariable String orderId) {
        return repository.findAll(
                        AuditEntryRepository.withFilters(null, null, "ORDER", orderId, null, null),
                        Sort.by(Sort.Direction.ASC, "occurredAt"))
                .stream().map(AuditEntryResponse::from).toList();
    }
}
