package cl.duoc.pedidos360.catalog.api;

import cl.duoc.pedidos360.catalog.domain.Product;
import java.math.BigDecimal;
import java.time.Instant;

public record ProductResponse(
        Long id, String sku, String name, String description,
        BigDecimal price, int stock, boolean active, Instant updatedAt) {

    public static ProductResponse from(Product p) {
        return new ProductResponse(p.getId(), p.getSku(), p.getName(), p.getDescription(),
                p.getPrice(), p.getStock(), p.isActive(), p.getUpdatedAt());
    }
}
