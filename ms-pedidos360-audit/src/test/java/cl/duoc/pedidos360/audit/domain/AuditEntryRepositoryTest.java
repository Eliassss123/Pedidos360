package cl.duoc.pedidos360.audit.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

@DataJpaTest
class AuditEntryRepositoryTest {
    @Autowired AuditEntryRepository repository;

    private void save(String eventId, String entityId, String action, String actor, Instant at) {
        repository.saveAndFlush(new AuditEntry(eventId, "ORDER", entityId, action, actor,
                "Operador", "10.0.0.1", "detalle", at));
    }

    @Test
    void filtersByActorEntityAndDateRange() {
        Instant now = Instant.now();
        save("e1", "1", "OrderCreated", "ana@mail.cl", now.minus(2, ChronoUnit.HOURS));
        save("e2", "1", "OrderAccepted", "op@pyme.cl", now.minus(1, ChronoUnit.HOURS));
        save("e3", "2", "OrderCreated", "luis@mail.cl", now);

        assertThat(repository.findAll(AuditEntryRepository.withFilters(null, null, "ORDER", "1", null, null)))
                .hasSize(2);
        assertThat(repository.findAll(AuditEntryRepository.withFilters("OP@", null, null, null, null, null)))
                .extracting(AuditEntry::getEventId).containsExactly("e2");
        assertThat(repository.findAll(AuditEntryRepository.withFilters(null, "OrderCreated", null, null,
                now.minus(30, ChronoUnit.MINUTES), null))).extracting(AuditEntry::getEventId)
                .containsExactly("e3");
    }

    @Test
    void eventIdIsUnique() {
        save("dup", "1", "OrderCreated", "ana@mail.cl", Instant.now());

        assertThat(repository.existsByEventId("dup")).isTrue();
        assertThat(repository.existsByEventId("otro")).isFalse();
    }
}
