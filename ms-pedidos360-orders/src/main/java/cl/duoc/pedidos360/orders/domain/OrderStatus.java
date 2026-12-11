package cl.duoc.pedidos360.orders.domain;

import java.text.Normalizer;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/**
 * Máquina de estados del pedido:
 * CREADO -> ACEPTADO -> EN_PREPARACION -> DESPACHADO -> ENTREGADO, con CANCELADO
 * posible hasta antes de despachar. No se puede despachar sin aceptar.
 */
public enum OrderStatus {
    CREADO("OrderCreated"),
    ACEPTADO("OrderAccepted"),
    EN_PREPARACION("OrderPreparing"),
    DESPACHADO("OrderDispatched"),
    ENTREGADO("OrderDelivered"),
    CANCELADO("OrderCancelled");

    private final String eventType;

    OrderStatus(String eventType) {
        this.eventType = eventType;
    }

    public String eventType() {
        return eventType;
    }

    public Set<OrderStatus> next() {
        return switch (this) {
            case CREADO -> EnumSet.of(ACEPTADO, CANCELADO);
            case ACEPTADO -> EnumSet.of(EN_PREPARACION, CANCELADO);
            case EN_PREPARACION -> EnumSet.of(DESPACHADO, CANCELADO);
            case DESPACHADO -> EnumSet.of(ENTREGADO);
            case ENTREGADO, CANCELADO -> EnumSet.noneOf(OrderStatus.class);
        };
    }

    public boolean canTransitionTo(OrderStatus target) {
        return next().contains(target);
    }

    /** Estados en los que el stock ya fue descontado y debe devolverse si se cancela. */
    public boolean holdsStock() {
        return this == ACEPTADO || this == EN_PREPARACION;
    }

    /** Acepta "EN_PREPARACIÓN" (con tilde) además de "EN_PREPARACION". */
    public static OrderStatus parse(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("El estado es obligatorio");
        }
        String normalized = Normalizer.normalize(value.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toUpperCase(Locale.ROOT)
                .replace(' ', '_');
        try {
            return OrderStatus.valueOf(normalized);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Estado desconocido: " + value);
        }
    }
}
