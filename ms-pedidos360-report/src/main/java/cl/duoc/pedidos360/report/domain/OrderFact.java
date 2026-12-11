package cl.duoc.pedidos360.report.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Hecho de pedido construido a partir del stream {@code orders.events} (modelo de lectura). */
@Entity
@Table(name = "P360_ORDER_FACT")
public class OrderFact {
    @Embeddable
    public static class ItemFact {
        @Column(name = "PRODUCT_ID", nullable = false)
        private Long productId;
        @Column(name = "PRODUCT_NAME", nullable = false, length = 120)
        private String productName;
        @Column(name = "QUANTITY", nullable = false)
        private int quantity;
        @Column(name = "REVENUE", nullable = false, precision = 14, scale = 2)
        private BigDecimal revenue;

        protected ItemFact() {
        }

        public ItemFact(Long productId, String productName, int quantity, BigDecimal revenue) {
            this.productId = productId;
            this.productName = productName;
            this.quantity = quantity;
            this.revenue = revenue;
        }

        public Long getProductId() { return productId; }
        public String getProductName() { return productName; }
        public int getQuantity() { return quantity; }
        public BigDecimal getRevenue() { return revenue; }
    }

    @Id
    @Column(name = "ORDER_ID")
    private Long orderId;

    @Column(name = "CUSTOMER_EMAIL", length = 254)
    private String customerEmail;

    @Column(name = "STATUS", nullable = false, length = 24)
    private String status;

    @Column(name = "TOTAL", nullable = false, precision = 14, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    @Column(name = "CREATED_AT", nullable = false)
    private Instant createdAt;

    @Column(name = "DELIVERED_AT")
    private Instant deliveredAt;

    @Column(name = "UPDATED_AT", nullable = false)
    private Instant updatedAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "P360_ORDER_FACT_ITEM", joinColumns = @JoinColumn(name = "ORDER_ID"))
    private List<ItemFact> items = new ArrayList<>();

    protected OrderFact() {
    }

    public OrderFact(Long orderId, Instant createdAt) {
        this.orderId = orderId;
        this.createdAt = createdAt;
        this.updatedAt = createdAt;
        this.status = "CREADO";
    }

    public void applyCreated(String customerEmail, BigDecimal total, List<ItemFact> items, Instant at) {
        this.customerEmail = customerEmail;
        this.total = total;
        this.items = new ArrayList<>(items);
        this.createdAt = at;
        if (this.updatedAt == null || this.updatedAt.isBefore(at)) {
            this.updatedAt = at;
        }
    }

    public void applyStatus(String status, Instant at) {
        this.status = status;
        this.updatedAt = at;
        if ("ENTREGADO".equals(status)) {
            this.deliveredAt = at;
        }
    }

    public Long getOrderId() { return orderId; }
    public String getCustomerEmail() { return customerEmail; }
    public String getStatus() { return status; }
    public BigDecimal getTotal() { return total; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getDeliveredAt() { return deliveredAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public List<ItemFact> getItems() { return List.copyOf(items); }
}
