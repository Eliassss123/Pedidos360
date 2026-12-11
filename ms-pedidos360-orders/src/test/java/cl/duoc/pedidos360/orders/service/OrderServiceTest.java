package cl.duoc.pedidos360.orders.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.pedidos360.common.security.CurrentUser;
import cl.duoc.pedidos360.common.web.ConflictException;
import cl.duoc.pedidos360.orders.api.CreateOrderRequest;
import cl.duoc.pedidos360.orders.client.CatalogClient;
import cl.duoc.pedidos360.orders.client.ProductInfo;
import cl.duoc.pedidos360.orders.domain.Order;
import cl.duoc.pedidos360.orders.domain.OrderItem;
import cl.duoc.pedidos360.orders.domain.OrderRepository;
import cl.duoc.pedidos360.orders.domain.OrderStatus;
import cl.duoc.pedidos360.orders.messaging.OrderEventsDispatcher;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {
    @Mock OrderRepository repository;
    @Mock CatalogClient catalog;
    @Mock OrderEventsDispatcher dispatcher;
    OrderService service;

    final CurrentUser cliente = new CurrentUser("ana@mail.cl", "ana@mail.cl", List.of("Cliente"));
    final CurrentUser otroCliente = new CurrentUser("luis@mail.cl", "luis@mail.cl", List.of("Cliente"));
    final CurrentUser operador = new CurrentUser("op@pyme.cl", "op@pyme.cl", List.of("Operador"));

    @BeforeEach
    void setUp() {
        service = new OrderService(repository, catalog, dispatcher);
    }

    private Order orderWith(OrderStatus status) {
        Order order = new Order("ana@mail.cl",
                List.of(new OrderItem(1L, "Pan de masa madre", 2, new BigDecimal("2500"))));
        ReflectionTestUtils.setField(order, "id", 7L);
        if (status != OrderStatus.CREADO) {
            ReflectionTestUtils.setField(order, "status", status);
        }
        return order;
    }

    @Test
    void createUsesCatalogPricesAndTheJwtEmailForClients() {
        when(catalog.getProduct(1L)).thenReturn(new ProductInfo(1L, "Pan", new BigDecimal("2500"), 10, true));
        when(repository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        Order created = service.create(
                new CreateOrderRequest("otro@mail.cl", List.of(new CreateOrderRequest.Item(1L, 3))),
                cliente, "127.0.0.1");

        assertThat(created.getCustomerEmail()).isEqualTo("ana@mail.cl");
        assertThat(created.getTotal()).isEqualByComparingTo("7500");
        assertThat(created.getStatus()).isEqualTo(OrderStatus.CREADO);
        verify(dispatcher).dispatch(created, null, cliente, "127.0.0.1");
    }

    @Test
    void createRejectsInactiveProducts() {
        when(catalog.getProduct(1L)).thenReturn(new ProductInfo(1L, "Pan", new BigDecimal("2500"), 10, false));

        assertThatThrownBy(() -> service.create(
                new CreateOrderRequest(null, List.of(new CreateOrderRequest.Item(1L, 1))), cliente, "ip"))
                .isInstanceOf(ConflictException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void acceptingAnOrderReservesStockAndPublishesEvents() {
        Order order = orderWith(OrderStatus.CREADO);
        when(repository.findById(7L)).thenReturn(Optional.of(order));
        when(repository.save(order)).thenReturn(order);

        Order result = service.changeStatus(7L, OrderStatus.ACEPTADO, operador, "ip");

        assertThat(result.getStatus()).isEqualTo(OrderStatus.ACEPTADO);
        verify(catalog).reserveStock(eq(7L), any());
        verify(dispatcher).dispatch(order, OrderStatus.CREADO, operador, "ip");
    }

    @Test
    void cannotDispatchAnOrderThatWasNotAccepted() {
        Order order = orderWith(OrderStatus.CREADO);
        when(repository.findById(7L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> service.changeStatus(7L, OrderStatus.DESPACHADO, operador, "ip"))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("no ha sido aceptado");
        verify(catalog, never()).reserveStock(any(), any());
    }

    @Test
    void insufficientStockLeavesTheOrderUntouched() {
        Order order = orderWith(OrderStatus.CREADO);
        when(repository.findById(7L)).thenReturn(Optional.of(order));
        org.mockito.Mockito.doThrow(new ConflictException("Stock insuficiente"))
                .when(catalog).reserveStock(eq(7L), any());

        assertThatThrownBy(() -> service.changeStatus(7L, OrderStatus.ACEPTADO, operador, "ip"))
                .isInstanceOf(ConflictException.class);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CREADO);
        verify(repository, never()).save(any());
    }

    @Test
    void cancellingAnAcceptedOrderReleasesStock() {
        Order order = orderWith(OrderStatus.ACEPTADO);
        when(repository.findById(7L)).thenReturn(Optional.of(order));
        when(repository.save(order)).thenReturn(order);

        service.changeStatus(7L, OrderStatus.CANCELADO, operador, "ip");

        verify(catalog).releaseStock(eq(7L), any());
    }

    @Test
    void clientCanCancelOwnNewOrderButNotAdvanceIt() {
        Order order = orderWith(OrderStatus.CREADO);
        when(repository.findById(7L)).thenReturn(Optional.of(order));
        when(repository.save(order)).thenReturn(order);

        assertThat(service.changeStatus(7L, OrderStatus.CANCELADO, cliente, "ip").getStatus())
                .isEqualTo(OrderStatus.CANCELADO);
        assertThatThrownBy(() -> service.changeStatus(7L, OrderStatus.ACEPTADO, cliente, "ip"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void clientCannotSeeOrChangeAnotherClientsOrder() {
        Order order = orderWith(OrderStatus.CREADO);
        when(repository.findById(7L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> service.find(7L, otroCliente)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.changeStatus(7L, OrderStatus.CANCELADO, otroCliente, "ip"))
                .isInstanceOf(AccessDeniedException.class);
    }
}
