package cl.duoc.pedidos360.report.domain;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderFactRepository extends JpaRepository<OrderFact, Long> {
    List<OrderFact> findByCreatedAtGreaterThanEqual(Instant since);
}
