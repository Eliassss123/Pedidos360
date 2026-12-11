package cl.duoc.pedidos360.common.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Evento canónico de negocio publicado en el tópico {@code orders.events}.
 * {@code type}: OrderCreated, OrderAccepted, OrderPreparing, OrderDispatched,
 * OrderDelivered u OrderCancelled. Es la fuente de verdad para reportería.
 */
public record OrderEvent(
        UUID eventId,
        String type,
        Long orderId,
        String customerEmail,
        String status,
        BigDecimal total,
        List<OrderLine> items,
        String actor,
        Instant occurredAt,
        String traceId
) {
}
