package cl.duoc.pedidos360.orders.service;

import cl.duoc.pedidos360.common.messaging.AfterCommit;
import cl.duoc.pedidos360.common.security.CurrentUser;
import cl.duoc.pedidos360.common.security.Roles;
import cl.duoc.pedidos360.common.web.ConflictException;
import cl.duoc.pedidos360.common.web.NotFoundException;
import cl.duoc.pedidos360.orders.api.CreateOrderRequest;
import cl.duoc.pedidos360.orders.client.CatalogClient;
import cl.duoc.pedidos360.orders.client.ProductInfo;
import cl.duoc.pedidos360.orders.domain.Order;
import cl.duoc.pedidos360.orders.domain.OrderItem;
import cl.duoc.pedidos360.orders.domain.OrderRepository;
import cl.duoc.pedidos360.orders.domain.OrderStatus;
import cl.duoc.pedidos360.orders.messaging.OrderEventsDispatcher;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {
    private final OrderRepository repository;
    private final CatalogClient catalog;
    private final OrderEventsDispatcher dispatcher;

    public OrderService(OrderRepository repository, CatalogClient catalog, OrderEventsDispatcher dispatcher) {
        this.repository = repository;
        this.catalog = catalog;
        this.dispatcher = dispatcher;
    }

    @Transactional
    public Order create(CreateOrderRequest request, CurrentUser user, String origin) {
        String customer = resolveCustomerEmail(request, user);
        List<OrderItem> items = new ArrayList<>();
        for (CreateOrderRequest.Item requested : request.items()) {
            ProductInfo product = catalog.getProduct(requested.productId());
            if (!product.active()) {
                throw new ConflictException("El producto " + product.name() + " no está disponible");
            }
            items.add(new OrderItem(product.id(), product.name(), requested.quantity(), product.price()));
        }
        Order order = repository.save(new Order(customer, items));
        AfterCommit.run(() -> dispatcher.dispatch(order, null, user, origin));
        return order;
    }

    @Transactional(readOnly = true)
    public Order find(Long id, CurrentUser user) {
        Order order = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Pedido " + id + " no existe"));
        ensureCanView(order, user);
        return order;
    }

    @Transactional(readOnly = true)
    public List<Order> list(OrderStatus status, Instant from, Instant to, CurrentUser user) {
        String owner = user.isStaff() ? null : user.email();
        return repository.findAll(OrderRepository.withFilters(status, from, to, owner),
                Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    @Transactional
    public Order changeStatus(Long id, OrderStatus target, CurrentUser user, String origin) {
        Order order = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Pedido " + id + " no existe"));
        ensureCanChange(order, target, user);
        OrderStatus previous = order.getStatus();
        if (!previous.canTransitionTo(target)) {
            if (target == OrderStatus.DESPACHADO && previous == OrderStatus.CREADO) {
                throw new ConflictException("No se puede despachar un pedido que no ha sido aceptado");
            }
            throw new ConflictException("Transición no permitida: " + previous + " -> " + target);
        }
        List<CatalogClient.StockLine> lines = order.getItems().stream()
                .map(i -> new CatalogClient.StockLine(i.getProductId(), i.getQuantity()))
                .toList();
        if (target == OrderStatus.ACEPTADO) {
            catalog.reserveStock(order.getId(), lines);
        } else if (target == OrderStatus.CANCELADO && previous.holdsStock()) {
            catalog.releaseStock(order.getId(), lines);
        }
        order.changeStatus(target);
        Order saved = repository.save(order);
        AfterCommit.run(() -> dispatcher.dispatch(saved, previous, user, origin));
        return saved;
    }

    private static String resolveCustomerEmail(CreateOrderRequest request, CurrentUser user) {
        if (user.isStaff() && request.customerEmail() != null && !request.customerEmail().isBlank()) {
            return request.customerEmail().toLowerCase();
        }
        if (user.email() == null || user.email().isBlank()) {
            throw new IllegalArgumentException("No se pudo determinar el correo del cliente");
        }
        return user.email();
    }

    private static boolean isOwner(Order order, CurrentUser user) {
        return user.email() != null && user.email().equalsIgnoreCase(order.getCustomerEmail());
    }

    private static void ensureCanView(Order order, CurrentUser user) {
        if (!user.isStaff() && !isOwner(order, user)) {
            throw new AccessDeniedException("El pedido pertenece a otro cliente");
        }
    }

    /** Operador/Admin cambian cualquier estado válido; un Cliente solo cancela su propio pedido recién creado. */
    private static void ensureCanChange(Order order, OrderStatus target, CurrentUser user) {
        if (user.isStaff()) {
            return;
        }
        boolean clientCancelsOwnNewOrder = user.hasRole(Roles.CLIENTE)
                && isOwner(order, user)
                && target == OrderStatus.CANCELADO
                && order.getStatus() == OrderStatus.CREADO;
        if (!clientCancelsOwnNewOrder) {
            throw new AccessDeniedException("Un cliente solo puede cancelar su propio pedido en estado CREADO");
        }
    }
}
