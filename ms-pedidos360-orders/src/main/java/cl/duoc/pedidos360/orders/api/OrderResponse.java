package cl.duoc.pedidos360.orders.api;

import cl.duoc.pedidos360.orders.domain.Order;
import cl.duoc.pedidos360.orders.domain.OrderItem;
import cl.duoc.pedidos360.orders.domain.OrderStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

public record OrderResponse(
        Long id,
        String customerEmail,
        OrderStatus status,
        BigDecimal total,
        List<Item> items,
        List<OrderStatus> allowedNextStatuses,
        Instant createdAt,
        Instant updatedAt,
        Instant deliveredAt
) {
    public record Item(Long productId, String productName, int quantity, BigDecimal unitPrice) {
        static Item from(OrderItem i) {
            return new Item(i.getProductId(), i.getProductName(), i.getQuantity(), i.getUnitPrice());
        }
    }

    public static OrderResponse from(Order o) {
        return new OrderResponse(o.getId(), o.getCustomerEmail(), o.getStatus(), o.getTotal(),
                o.getItems().stream().map(Item::from).toList(),
                o.getStatus().next().stream().sorted(Comparator.naturalOrder()).toList(),
                o.getCreatedAt(), o.getUpdatedAt(), o.getDeliveredAt());
    }
}
