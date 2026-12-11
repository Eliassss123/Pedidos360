package cl.duoc.pedidos360.orders.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Pedido nuevo. Los precios se leen siempre del catálogo (nunca del cliente).
 * {@code customerEmail} solo se usa cuando un Operador/Admin registra el pedido a nombre de un cliente.
 */
public record CreateOrderRequest(
        @Email String customerEmail,
        @NotEmpty List<@Valid Item> items
) {
    public record Item(@NotNull Long productId, @Min(1) int quantity) {
    }
}
