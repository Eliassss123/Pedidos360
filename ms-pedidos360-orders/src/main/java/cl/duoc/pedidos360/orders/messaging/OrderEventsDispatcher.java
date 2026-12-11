package cl.duoc.pedidos360.orders.messaging;

import static cl.duoc.pedidos360.common.messaging.Topology.*;

import cl.duoc.pedidos360.common.events.OrderEvent;
import cl.duoc.pedidos360.common.events.OrderLine;
import cl.duoc.pedidos360.common.messaging.AuditEventPublisher;
import cl.duoc.pedidos360.common.messaging.MessageEnvelope;
import cl.duoc.pedidos360.common.security.CurrentUser;
import cl.duoc.pedidos360.orders.domain.Order;
import cl.duoc.pedidos360.orders.domain.OrderStatus;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Publica lo que ocurre tras cambiar un pedido:
 * eventos de negocio en Kafka (orders.events, audit.timeline) y comandos en RabbitMQ
 * (email, ticket de cocina, boleta). Un fallo de mensajería se registra pero no revierte el pedido.
 */
@Component
public class OrderEventsDispatcher {
    private static final Logger log = LoggerFactory.getLogger(OrderEventsDispatcher.class);

    private final KafkaTemplate<String, Object> kafka;
    private final AuditEventPublisher audit;
    private final RabbitTemplate rabbit;

    public OrderEventsDispatcher(KafkaTemplate<String, Object> kafka, AuditEventPublisher audit,
                                 RabbitTemplate rabbit) {
        this.kafka = kafka;
        this.audit = audit;
        this.rabbit = rabbit;
    }

    public void dispatch(Order order, OrderStatus previous, CurrentUser user, String origin) {
        OrderStatus status = order.getStatus();
        String traceId = UUID.randomUUID().toString();
        publishKafka(order, status, user, traceId);
        audit.publish("ORDER", String.valueOf(order.getId()), status.eventType(),
                user.username(), user.primaryRole(), origin,
                (previous == null ? "nuevo" : previous.name()) + " -> " + status.name());
        publishCommands(order, status, traceId);
    }

    private void publishKafka(Order order, OrderStatus status, CurrentUser user, String traceId) {
        List<OrderLine> lines = order.getItems().stream()
                .map(i -> new OrderLine(i.getProductId(), i.getProductName(), i.getQuantity(), i.getUnitPrice()))
                .toList();
        OrderEvent event = new OrderEvent(UUID.randomUUID(), status.eventType(), order.getId(),
                order.getCustomerEmail(), status.name(), order.getTotal(), lines,
                user.username(), Instant.now(), traceId);
        kafka.send(TOPIC_ORDER_EVENTS, String.valueOf(order.getId()), event).whenComplete((r, ex) -> {
            if (ex != null) {
                log.error("No se pudo publicar {} del pedido {} en Kafka: {}",
                        status.eventType(), order.getId(), ex.getMessage());
            }
        });
    }

    private void publishCommands(Order order, OrderStatus status, String traceId) {
        String correlationId = "order-" + order.getId();
        try {
            // 1) Notificación al cliente en cada cambio de estado (exchange direct)
            rabbit.convertAndSend(EX_DIRECT, RK_EMAIL, envelope("EmailSend", correlationId, traceId, Map.of(
                    "to", order.getCustomerEmail(),
                    "subject", "Pedido #" + order.getId() + ": " + status.name(),
                    "orderId", order.getId(),
                    "status", status.name())));
            // 2) Ticket de cocina al aceptar (exchange topic, patrón kitchen.#)
            if (status == OrderStatus.ACEPTADO) {
                rabbit.convertAndSend(EX_TOPIC, RK_KITCHEN_THERMAL,
                        envelope("KitchenTicket", correlationId, traceId, Map.of(
                                "orderId", order.getId(),
                                "items", order.getItems().stream().map(i -> {
                                    Map<String, Object> m = new LinkedHashMap<>();
                                    m.put("name", i.getProductName());
                                    m.put("quantity", i.getQuantity());
                                    return m;
                                }).toList())));
            }
            // 3) Boleta al entregar (exchange direct)
            if (status == OrderStatus.ENTREGADO) {
                rabbit.convertAndSend(EX_DIRECT, RK_INVOICE,
                        envelope("InvoiceGenerate", correlationId, traceId, Map.of(
                                "orderId", order.getId(),
                                "customerEmail", order.getCustomerEmail(),
                                "total", order.getTotal())));
            }
        } catch (Exception e) {
            log.error("No se pudieron publicar comandos RabbitMQ del pedido {}: {}", order.getId(), e.getMessage());
        }
    }

    private static MessageEnvelope envelope(String type, String correlationId, String traceId,
                                            Map<String, Object> payload) {
        return new MessageEnvelope(type, UUID.randomUUID().toString(), Instant.now(),
                traceId, correlationId, payload);
    }
}
