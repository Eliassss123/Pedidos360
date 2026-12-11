package cl.duoc.pedidos360.audit.messaging;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.pedidos360.audit.domain.AuditEntry;
import cl.duoc.pedidos360.audit.domain.AuditEntryRepository;
import cl.duoc.pedidos360.common.events.AuditEvent;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AuditTimelineConsumerTest {
    AuditEntryRepository repository = mock(AuditEntryRepository.class);
    AuditTimelineConsumer consumer = new AuditTimelineConsumer(repository);

    private static AuditEvent event(UUID id, String actor) {
        return new AuditEvent(id, "ORDER", "7", "OrderAccepted", actor, "Operador", "10.0.0.5",
                "CREADO -> ACEPTADO", Instant.now(), "trace-1");
    }

    @Test
    void persistsNewEvents() {
        UUID id = UUID.randomUUID();
        when(repository.existsByEventId(id.toString())).thenReturn(false);

        consumer.onAudit(event(id, "op@pyme.cl"), 0, 10L);

        verify(repository).save(any(AuditEntry.class));
    }

    @Test
    void ignoresDuplicates() {
        UUID id = UUID.randomUUID();
        when(repository.existsByEventId(id.toString())).thenReturn(true);

        consumer.onAudit(event(id, "op@pyme.cl"), 0, 10L);

        verify(repository, never()).save(any());
    }

    @Test
    void invalidEventsAreNotRetriedAndEndUpInTheDlt() {
        assertThatThrownBy(() -> consumer.onAudit(event(UUID.randomUUID(), " "), 0, 1L))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
