package cl.duoc.pedidos360.report.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** Registro de eventos ya aplicados (consumidor idempotente). */
@Entity
@Table(name = "P360_PROCESSED_EVENT")
public class ProcessedEvent {
    @Id
    @Column(name = "EVENT_ID", length = 36)
    private String eventId;

    @Column(name = "PROCESSED_AT", nullable = false)
    private Instant processedAt = Instant.now();

    protected ProcessedEvent() {
    }

    public ProcessedEvent(String eventId) {
        this.eventId = eventId;
    }

    public String getEventId() { return eventId; }
}
