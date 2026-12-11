package cl.duoc.pedidos360.orders.client;

import java.math.BigDecimal;

/** Datos del producto que el servicio de pedidos necesita del catálogo. */
public record ProductInfo(Long id, String name, BigDecimal price, int stock, boolean active) {
}
