package cl.duoc.pedidos360.report.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import cl.duoc.pedidos360.report.domain.OrderFact;
import cl.duoc.pedidos360.report.domain.OrderFactRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ReportServiceTest {
    final Instant now = Instant.parse("2025-06-10T12:00:00Z");
    OrderFactRepository repository = mock(OrderFactRepository.class);
    ReportService service;

    @BeforeEach
    void setUp() {
        service = new ReportService(repository, Clock.fixed(now, ZoneOffset.UTC));
    }

    private OrderFact fact(long id, Instant created, String status, String total, Instant delivered,
                           OrderFact.ItemFact... items) {
        OrderFact f = new OrderFact(id, created);
        f.applyCreated("c@mail.cl", new BigDecimal(total), List.of(items), created);
        f.applyStatus(status, delivered != null ? delivered : created);
        return f;
    }

    @Test
    void computesSalesLeadTimeAndStatusCounts() {
        Instant t1 = Instant.parse("2025-06-10T10:05:00Z");
        Instant t2 = Instant.parse("2025-06-10T10:40:00Z");
        Instant t3 = Instant.parse("2025-06-10T11:10:00Z");
        when(repository.findByCreatedAtGreaterThanEqual(any())).thenReturn(List.of(
                fact(1, t1, "ENTREGADO", "5000", t1.plusSeconds(30 * 60)),
                fact(2, t2, "ACEPTADO", "3000", null),
                fact(3, t3, "CANCELADO", "9000", null)));

        ReportService.Kpis kpis = service.kpis("last24h");

        assertThat(kpis.orders()).isEqualTo(3);
        assertThat(kpis.sales()).isEqualByComparingTo("8000");
        assertThat(kpis.delivered()).isEqualTo(1);
        assertThat(kpis.cancelled()).isEqualTo(1);
        assertThat(kpis.activeOrders()).isEqualTo(1);
        assertThat(kpis.avgLeadTimeMinutes()).isEqualTo(30.0);
        assertThat(kpis.salesByHour()).hasSize(1);
        assertThat(kpis.salesByHour().get(0).hour()).isEqualTo(Instant.parse("2025-06-10T10:00:00Z"));
        assertThat(kpis.salesByHour().get(0).orders()).isEqualTo(2);
    }

    @Test
    void leadTimeIsNullWhenNothingWasDelivered() {
        when(repository.findByCreatedAtGreaterThanEqual(any())).thenReturn(List.of());

        assertThat(service.kpis("last24h").avgLeadTimeMinutes()).isNull();
    }

    @Test
    void ranksTopProductsByQuantityIgnoringCancelledOrders() {
        Instant t = Instant.parse("2025-06-10T10:00:00Z");
        var pan = new OrderFact.ItemFact(1L, "Pan", 4, new BigDecimal("10000"));
        var cafe = new OrderFact.ItemFact(2L, "Café", 2, new BigDecimal("13000"));
        var torta = new OrderFact.ItemFact(3L, "Torta", 9, new BigDecimal("90000"));
        when(repository.findByCreatedAtGreaterThanEqual(any())).thenReturn(List.of(
                fact(1, t, "ACEPTADO", "23000", null, pan, cafe),
                fact(2, t, "CANCELADO", "90000", null, torta)));

        List<ReportService.TopProduct> top = service.topProducts("last7d", 10);

        assertThat(top).extracting(ReportService.TopProduct::name).containsExactly("Pan", "Café");
        assertThat(top.get(0).quantity()).isEqualTo(4);
    }
}
