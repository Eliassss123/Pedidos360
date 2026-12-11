package cl.duoc.pedidos360.catalog.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;

/** Movimiento de stock por pedido; la unicidad (pedido, producto, tipo) hace idempotentes reserve/release. */
@Entity
@Table(name = "P360_STOCK_MOVEMENT",
        uniqueConstraints = @UniqueConstraint(columnNames = {"ORDER_ID", "PRODUCT_ID", "MOVE_TYPE"}))
public class StockMovement {
    public enum Type { RESERVE, RELEASE }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ORDER_ID", nullable = false)
    private Long orderId;

    @Column(name = "PRODUCT_ID", nullable = false)
    private Long productId;

    @Column(name = "QUANTITY", nullable = false)
    private int quantity;

    @Enumerated(EnumType.STRING)
    @Column(name = "MOVE_TYPE", nullable = false, length = 16)
    private Type type;

    @Column(name = "CREATED_AT", nullable = false)
    private Instant createdAt = Instant.now();

    protected StockMovement() {
    }

    public StockMovement(Long orderId, Long productId, int quantity, Type type) {
        this.orderId = orderId;
        this.productId = productId;
        this.quantity = quantity;
        this.type = type;
    }

    public Long getOrderId() { return orderId; }
    public Long getProductId() { return productId; }
    public int getQuantity() { return quantity; }
    public Type getType() { return type; }
}
