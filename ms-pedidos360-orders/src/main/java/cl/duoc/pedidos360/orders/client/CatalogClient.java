package cl.duoc.pedidos360.orders.client;

import java.util.List;

/** Acceso a ms-pedidos360-catalog (el JWT del usuario se reenvía tal cual). */
public interface CatalogClient {

    ProductInfo getProduct(Long productId);

    /** Descuenta stock. Lanza ConflictException si no alcanza. */
    void reserveStock(Long orderId, List<StockLine> lines);

    void releaseStock(Long orderId, List<StockLine> lines);

    record StockLine(Long productId, int quantity) {
    }
}
