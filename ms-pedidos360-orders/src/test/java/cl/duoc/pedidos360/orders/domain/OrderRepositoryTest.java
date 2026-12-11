package cl.duoc.pedidos360.orders.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

@DataJpaTest
class OrderRepositoryTest {
    @Autowired OrderRepository repository;

    private Order save(String email, OrderStatus status) {
        Order order = new Order(email, List.of(new OrderItem(1L, "Pan", 2, new BigDecimal("2500"))));
        order.changeStatus(status);
        return repository.saveAndFlush(order);
    }

    @Test
    void persistsItemsAndComputesTotal() {
        Order saved = save("ana@mail.cl", OrderStatus.CREADO);

        Order loaded = repository.findById(saved.getId()).orElseThrow();
        assertThat(loaded.getItems()).hasSize(1);
        assertThat(loaded.getTotal()).isEqualByComparingTo("5000");
    }

    @Test
    void filtersByStatusOwnerAndDateRange() {
        save("ana@mail.cl", OrderStatus.CREADO);
        save("ana@mail.cl", OrderStatus.ACEPTADO);
        save("luis@mail.cl", OrderStatus.ACEPTADO);
        Instant from = Instant.now().minus(1, ChronoUnit.HOURS);
        Instant to = Instant.now().plus(1, ChronoUnit.HOURS);

        assertThat(repository.findAll(OrderRepository.withFilters(OrderStatus.ACEPTADO, from, to, null)))
                .hasSize(2);
        assertThat(repository.findAll(OrderRepository.withFilters(null, null, null, "ANA@mail.cl")))
                .hasSize(2);
        assertThat(repository.findAll(OrderRepository.withFilters(OrderStatus.ACEPTADO, from, to, "ana@mail.cl")))
                .hasSize(1);
        assertThat(repository.findAll(OrderRepository.withFilters(null,
                Instant.now().plus(2, ChronoUnit.HOURS), null, null))).isEmpty();
    }
}
