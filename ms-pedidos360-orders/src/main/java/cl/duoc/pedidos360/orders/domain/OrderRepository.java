package cl.duoc.pedidos360.orders.domain;

import java.time.Instant;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {

    static Specification<Order> withFilters(OrderStatus status, Instant from, Instant to, String customerEmail) {
        return (root, query, cb) -> {
            var predicate = cb.conjunction();
            if (status != null) {
                predicate = cb.and(predicate, cb.equal(root.get("status"), status));
            }
            if (from != null) {
                predicate = cb.and(predicate, cb.greaterThanOrEqualTo(root.<Instant>get("createdAt"), from));
            }
            if (to != null) {
                predicate = cb.and(predicate, cb.lessThanOrEqualTo(root.<Instant>get("createdAt"), to));
            }
            if (customerEmail != null) {
                predicate = cb.and(predicate, cb.equal(root.get("customerEmail"), customerEmail.toLowerCase()));
            }
            return predicate;
        };
    }
}
