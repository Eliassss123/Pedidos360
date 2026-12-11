package cl.duoc.pedidos360.catalog.domain;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    boolean existsByOrderIdAndProductIdAndType(Long orderId, Long productId, StockMovement.Type type);

    List<StockMovement> findByOrderIdAndType(Long orderId, StockMovement.Type type);
}
