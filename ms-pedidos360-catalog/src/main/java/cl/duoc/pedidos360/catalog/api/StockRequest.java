package cl.duoc.pedidos360.catalog.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/** Reserva o liberación de stock de un pedido (la invoca ms-pedidos360-orders al aceptar/cancelar). */
public record StockRequest(
        @NotNull Long orderId,
        @NotEmpty List<@Valid Item> items
) {
    public record Item(@NotNull Long productId, @Min(1) int quantity) {
    }
}
