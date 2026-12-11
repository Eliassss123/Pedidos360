package cl.duoc.pedidos360.orders.api;

import cl.duoc.pedidos360.common.security.CurrentUser;
import cl.duoc.pedidos360.common.web.RequestOrigin;
import cl.duoc.pedidos360.orders.domain.OrderStatus;
import cl.duoc.pedidos360.orders.service.OrderService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('Admin','Operador','Cliente')")
    public ResponseEntity<OrderResponse> create(@Valid @RequestBody CreateOrderRequest request,
                                                Authentication authentication, HttpServletRequest http) {
        OrderResponse created = OrderResponse.from(
                service.create(request, CurrentUser.from(authentication), RequestOrigin.of(http)));
        return ResponseEntity.created(URI.create("/api/orders/" + created.id())).body(created);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('Admin','Operador','Cliente')")
    public OrderResponse find(@PathVariable Long id, Authentication authentication) {
        return OrderResponse.from(service.find(id, CurrentUser.from(authentication)));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('Admin','Operador','Cliente')")
    public List<OrderResponse> list(@RequestParam(required = false) String status,
                                    @RequestParam(required = false) Instant from,
                                    @RequestParam(required = false) Instant to,
                                    Authentication authentication) {
        OrderStatus filter = status == null || status.isBlank() ? null : OrderStatus.parse(status);
        return service.list(filter, from, to, CurrentUser.from(authentication))
                .stream().map(OrderResponse::from).toList();
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('Admin','Operador','Cliente')")
    public OrderResponse changeStatus(@PathVariable Long id, @Valid @RequestBody UpdateStatusRequest request,
                                      Authentication authentication, HttpServletRequest http) {
        return OrderResponse.from(service.changeStatus(id, OrderStatus.parse(request.status()),
                CurrentUser.from(authentication), RequestOrigin.of(http)));
    }
}
