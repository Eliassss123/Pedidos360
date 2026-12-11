package cl.duoc.pedidos360.common.events;

import java.math.BigDecimal;

public record OrderLine(Long productId, String productName, int quantity, BigDecimal unitPrice) {
}
