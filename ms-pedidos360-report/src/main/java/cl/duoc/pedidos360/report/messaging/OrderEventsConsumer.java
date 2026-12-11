package cl.duoc.pedidos360.report.messaging;

import cl.duoc.pedidos360.common.events.OrderEvent;
import cl.duoc.pedidos360.common.messaging.Topology;
import cl.duoc.pedidos360.report.domain.OrderFact;
import cl.duoc.pedidos360.report.domain.OrderFactRepository;
import cl.duoc.pedidos360.report.domain.ProcessedEvent;
import cl.duoc.pedidos360.report.domain.ProcessedEventRepository;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Mantiene el modelo de lectura de reportería a partir de {@code orders.events} (sin tocar el core). */
@Component
public class OrderEventsConsumer {
    private static final Logger log = LoggerFactory.getLogger(OrderEventsConsumer.class);
    private final OrderFactRepository facts;
    private final ProcessedEventRepository processed;

    public OrderEventsConsumer(OrderFactRepository facts, ProcessedEventRepository processed) {
        this.facts = facts;
        this.processed = processed;
    }

    @KafkaListener(topics = Topology.TOPIC_ORDER_EVENTS, groupId = "${spring.kafka.consumer.group-id}")
    @Transactional
    public void onOrderEvent(OrderEvent event,
                             @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
                             @Header(KafkaHeaders.OFFSET) long offset) {
        validate(event);
        String eventId = event.eventId().toString();
        if (processed.existsById(eventId)) {
            return;
        }
        OrderFact fact = facts.findById(event.orderId())
                .orElseGet(() -> new OrderFact(event.orderId(), event.occurredAt()));
        if ("OrderCreated".equals(event.type())) {
            List<OrderFact.ItemFact> items = event.items() == null ? List.of() : event.items().stream()
                    .map(i -> new OrderFact.ItemFact(i.productId(), i.productName(), i.quantity(),
                            i.unitPrice().multiply(java.math.BigDecimal.valueOf(i.quantity()))))
                    .toList();
            fact.applyCreated(event.customerEmail(), event.total(), items, event.occurredAt());
        } else {
            fact.applyStatus(event.status(), event.occurredAt());
        }
        facts.save(fact);
        processed.save(new ProcessedEvent(eventId));
        log.info("Evento aplicado type={} orderId={} partition={} offset={}",
                event.type(), event.orderId(), partition, offset);
    }

    static void validate(OrderEvent e) {
        if (e == null || e.eventId() == null || e.orderId() == null || e.orderId() <= 0
                || e.type() == null || e.type().isBlank() || e.status() == null || e.status().isBlank()
                || e.occurredAt() == null) {
            throw new IllegalArgumentException("El evento de pedido contiene campos obligatorios inválidos");
        }
        if ("OrderCreated".equals(e.type()) && (e.total() == null || e.total().signum() < 0)) {
            throw new IllegalArgumentException("OrderCreated sin total válido");
        }
    }
}
