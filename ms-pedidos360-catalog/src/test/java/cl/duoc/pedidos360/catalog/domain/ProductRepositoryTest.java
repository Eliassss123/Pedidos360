package cl.duoc.pedidos360.catalog.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

@DataJpaTest
class ProductRepositoryTest {
    @Autowired ProductRepository repository;

    @Test
    void decrementStockIsAtomicAndRespectsAvailableStock() {
        Product saved = repository.saveAndFlush(
                new Product("CAFE-250", "Café de grano 250 g", "Tostado medio", new BigDecimal("6500"), 5));

        assertThat(repository.decrementStock(saved.getId(), 3)).isEqualTo(1);
        assertThat(repository.findById(saved.getId()).orElseThrow().getStock()).isEqualTo(2);

        assertThat(repository.decrementStock(saved.getId(), 3)).isZero();
        assertThat(repository.findById(saved.getId()).orElseThrow().getStock()).isEqualTo(2);
    }

    @Test
    void listsOnlyActiveProductsOrderedByName() {
        Product a = new Product("B", "Brioche", "", new BigDecimal("1800"), 4);
        Product b = new Product("A", "Alfajor", "", new BigDecimal("1200"), 4);
        Product inactive = new Product("C", "Croissant", "", new BigDecimal("1500"), 4);
        inactive.deactivate();
        repository.saveAllAndFlush(java.util.List.of(a, b, inactive));

        assertThat(repository.findByActiveTrueOrderByNameAsc())
                .extracting(Product::getName).containsExactly("Alfajor", "Brioche");
    }
}
