package cl.duoc.pedidos360.report.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.pedidos360.common.events.OrderEvent;
import cl.duoc.pedidos360.common.events.OrderLine;
import cl.duoc.pedidos360.report.domain.OrderFact;
import cl.duoc.pedidos360.report.domain.OrderFactRepository;
import cl.duoc.pedidos360.report.domain.ProcessedEvent;
import cl.duoc.pedidos360.report.domain.ProcessedEventRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class OrderEventsConsumerTest {
    OrderFactRepository facts = mock(OrderFactRepository.class);
    ProcessedEventRepository processed = mock(ProcessedEventRepository.class);
    OrderEventsConsumer consumer = new OrderEventsConsumer(facts, processed);

    private static OrderEvent created(UUID id) {
        return new OrderEvent(id, "OrderCreated", 7L, "ana@mail.cl", "CREADO", new BigDecimal("5000"),
                List.of(new OrderLine(1L, "Pan", 2, new BigDecimal("2500"))), "ana@mail.cl",
                Instant.parse("2025-06-10T10:00:00Z"), "trace");
    }

    @Test
    void orderCreatedBuildsTheFactWithItems() {
        UUID id = UUID.randomUUID();
        when(processed.existsById(id.toString())).thenReturn(false);
        when(facts.findById(7L)).thenReturn(Optional.empty());

        consumer.onOrderEvent(created(id), 0, 1L);

        ArgumentCaptor<OrderFact> captor = ArgumentCaptor.forClass(OrderFact.class);
        verify(facts).save(captor.capture());
        assertThat(captor.getValue().getTotal()).isEqualByComparingTo("5000");
        assertThat(captor.getValue().getItems()).hasSize(1);
        assertThat(captor.getValue().getItems().get(0).getRevenue()).isEqualByComparingTo("5000");
        verify(processed).save(any(ProcessedEvent.class));
    }

    @Test
    void statusEventsUpdateTheExistingFact() {
        OrderFact existing = new OrderFact(7L, Instant.parse("2025-06-10T10:00:00Z"));
        when(processed.existsById(any())).thenReturn(false);
        when(facts.findById(7L)).thenReturn(Optional.of(existing));
        OrderEvent delivered = new OrderEvent(UUID.randomUUID(), "OrderDelivered", 7L, "ana@mail.cl",
                "ENTREGADO", new BigDecimal("5000"), List.of(), "op@pyme.cl",
                Instant.parse("2025-06-10T10:45:00Z"), "trace");

        consumer.onOrderEvent(delivered, 0, 2L);

        assertThat(existing.getStatus()).isEqualTo("ENTREGADO");
        assertThat(existing.getDeliveredAt()).isEqualTo(Instant.parse("2025-06-10T10:45:00Z"));
    }

    @Test
    void duplicatedEventsAreSkipped() {
        UUID id = UUID.randomUUID();
        when(processed.existsById(id.toString())).thenReturn(true);

        consumer.onOrderEvent(created(id), 0, 1L);

        verify(facts, never()).save(any());
    }

    @Test
    void invalidEventsAreRejectedWithoutRetry() {
        OrderEvent invalid = new OrderEvent(UUID.randomUUID(), "OrderCreated", -1L, "x", "CREADO",
                BigDecimal.ONE, List.of(), "x", Instant.now(), "t");

        assertThatThrownBy(() -> consumer.onOrderEvent(invalid, 0, 1L))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
