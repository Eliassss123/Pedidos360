package cl.duoc.pedidos360.report.service;

import cl.duoc.pedidos360.report.domain.OrderFact;
import cl.duoc.pedidos360.report.domain.OrderFactRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportService {
    private static final Set<String> ACTIVE = Set.of("CREADO", "ACEPTADO", "EN_PREPARACION", "DESPACHADO");

    public record HourlySales(Instant hour, long orders, BigDecimal sales) {
    }

    public record Kpis(String range, Instant from, Instant to, long orders, long activeOrders, long delivered,
                       long cancelled, BigDecimal sales, Double avgLeadTimeMinutes,
                       Map<String, Long> ordersByStatus, List<HourlySales> salesByHour) {
    }

    public record TopProduct(Long productId, String name, long quantity, BigDecimal revenue) {
    }

    private final OrderFactRepository repository;
    private final Clock clock;

    public ReportService(OrderFactRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    /** Ventas = pedidos no cancelados. Lead time = creación -> entrega, promedio en minutos. */
    @Transactional(readOnly = true)
    public Kpis kpis(String range) {
        Instant from = Range.since(range, clock);
        List<OrderFact> facts = repository.findByCreatedAtGreaterThanEqual(from);

        Map<String, Long> byStatus = new LinkedHashMap<>();
        facts.stream().collect(Collectors.groupingBy(OrderFact::getStatus, TreeMap::new, Collectors.counting()))
                .forEach(byStatus::put);

        List<OrderFact> sold = facts.stream().filter(f -> !"CANCELADO".equals(f.getStatus())).toList();
        BigDecimal sales = sold.stream().map(OrderFact::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add);

        long[] leadSeconds = facts.stream()
                .filter(f -> "ENTREGADO".equals(f.getStatus()) && f.getDeliveredAt() != null)
                .mapToLong(f -> Duration.between(f.getCreatedAt(), f.getDeliveredAt()).toSeconds())
                .toArray();
        Double avgLead = leadSeconds.length == 0 ? null
                : Math.round(Arrays.stream(leadSeconds).average().orElse(0) / 6.0) / 10.0;

        Map<Instant, List<OrderFact>> perHour = sold.stream().collect(Collectors.groupingBy(
                f -> f.getCreatedAt().truncatedTo(ChronoUnit.HOURS), TreeMap::new, Collectors.toList()));
        List<HourlySales> hourly = perHour.entrySet().stream()
                .map(e -> new HourlySales(e.getKey(), e.getValue().size(),
                        e.getValue().stream().map(OrderFact::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add)))
                .toList();

        return new Kpis(range == null || range.isBlank() ? "last24h" : range, from, clock.instant(),
                facts.size(),
                facts.stream().filter(f -> ACTIVE.contains(f.getStatus())).count(),
                byStatus.getOrDefault("ENTREGADO", 0L),
                byStatus.getOrDefault("CANCELADO", 0L),
                sales, avgLead, byStatus, hourly);
    }

    @Transactional(readOnly = true)
    public List<TopProduct> topProducts(String range, int limit) {
        Instant from = Range.since(range, clock);
        Map<Long, List<OrderFact.ItemFact>> byProduct = repository.findByCreatedAtGreaterThanEqual(from).stream()
                .filter(f -> !"CANCELADO".equals(f.getStatus()))
                .flatMap(f -> f.getItems().stream())
                .collect(Collectors.groupingBy(OrderFact.ItemFact::getProductId));
        return byProduct.entrySet().stream()
                .map(e -> new TopProduct(e.getKey(), e.getValue().get(0).getProductName(),
                        e.getValue().stream().mapToLong(OrderFact.ItemFact::getQuantity).sum(),
                        e.getValue().stream().map(OrderFact.ItemFact::getRevenue)
                                .reduce(BigDecimal.ZERO, BigDecimal::add)))
                .sorted(Comparator.comparingLong(TopProduct::quantity).reversed()
                        .thenComparing(TopProduct::name))
                .limit(Math.max(1, Math.min(limit, 50)))
                .toList();
    }
}
