package cl.duoc.pedidos360.catalog.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.pedidos360.catalog.api.StockRequest;
import cl.duoc.pedidos360.catalog.domain.Product;
import cl.duoc.pedidos360.catalog.domain.ProductRepository;
import cl.duoc.pedidos360.catalog.domain.StockMovement;
import cl.duoc.pedidos360.catalog.domain.StockMovementRepository;
import cl.duoc.pedidos360.common.web.ConflictException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CatalogServiceTest {
    @Mock ProductRepository products;
    @Mock StockMovementRepository movements;
    CatalogService service;

    @BeforeEach
    void setUp() {
        service = new CatalogService(products, movements);
    }

    private static StockRequest request() {
        return new StockRequest(10L, List.of(new StockRequest.Item(1L, 2)));
    }

    @Test
    void reserveDecrementsStockAndRecordsMovement() {
        when(movements.existsByOrderIdAndProductIdAndType(10L, 1L, StockMovement.Type.RESERVE)).thenReturn(false);
        when(products.findById(1L)).thenReturn(Optional.of(
                new Product("PAN", "Pan de masa madre", "", new BigDecimal("2500"), 10)));
        when(products.decrementStock(1L, 2)).thenReturn(1);

        service.reserve(request());

        verify(products).decrementStock(1L, 2);
        verify(movements).save(any(StockMovement.class));
    }

    @Test
    void reserveFailsWithConflictWhenStockIsInsufficient() {
        when(movements.existsByOrderIdAndProductIdAndType(10L, 1L, StockMovement.Type.RESERVE)).thenReturn(false);
        when(products.findById(1L)).thenReturn(Optional.of(
                new Product("PAN", "Pan de masa madre", "", new BigDecimal("2500"), 1)));
        when(products.decrementStock(1L, 2)).thenReturn(0);

        assertThatThrownBy(() -> service.reserve(request()))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Stock insuficiente");
        verify(movements, never()).save(any());
    }

    @Test
    void reserveIsIdempotentPerOrderAndProduct() {
        when(movements.existsByOrderIdAndProductIdAndType(10L, 1L, StockMovement.Type.RESERVE)).thenReturn(true);

        service.reserve(request());

        verify(products, never()).decrementStock(any(), org.mockito.ArgumentMatchers.anyInt());
    }

    @Test
    void releaseOnlyReturnsStockThatWasReserved() {
        when(movements.existsByOrderIdAndProductIdAndType(10L, 1L, StockMovement.Type.RESERVE)).thenReturn(true);
        when(movements.existsByOrderIdAndProductIdAndType(10L, 1L, StockMovement.Type.RELEASE)).thenReturn(false);

        service.release(request());

        verify(products).incrementStock(1L, 2);
    }
}
