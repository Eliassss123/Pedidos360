package cl.duoc.pedidos360.report.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

@DataJpaTest
class OrderFactRepositoryTest {
    @Autowired OrderFactRepository repository;

    @Test
    void findsFactsInsideTheTimeWindowWithTheirItems() {
        Instant now = Instant.now();
        OrderFact recent = new OrderFact(1L, now.minus(1, ChronoUnit.HOURS));
        recent.applyCreated("a@mail.cl", new BigDecimal("5000"),
                List.of(new OrderFact.ItemFact(1L, "Pan", 2, new BigDecimal("5000"))),
                now.minus(1, ChronoUnit.HOURS));
        OrderFact old = new OrderFact(2L, now.minus(10, ChronoUnit.DAYS));
        old.applyCreated("b@mail.cl", new BigDecimal("1000"), List.of(), now.minus(10, ChronoUnit.DAYS));
        repository.saveAllAndFlush(List.of(recent, old));

        List<OrderFact> result = repository.findByCreatedAtGreaterThanEqual(now.minus(1, ChronoUnit.DAYS));

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getItems()).hasSize(1);
    }
}
