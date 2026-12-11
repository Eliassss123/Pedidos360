package cl.duoc.pedidos360.catalog.api;

import cl.duoc.pedidos360.catalog.service.CatalogService;
import cl.duoc.pedidos360.common.messaging.AuditEventPublisher;
import cl.duoc.pedidos360.common.security.CurrentUser;
import cl.duoc.pedidos360.common.web.RequestOrigin;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/catalog")
public class CatalogController {
    private final CatalogService service;
    private final AuditEventPublisher audit;

    public CatalogController(CatalogService service, AuditEventPublisher audit) {
        this.service = service;
        this.audit = audit;
    }

    /** Cualquier usuario autenticado ve el catálogo; los clientes solo ven productos activos. */
    @GetMapping("/products")
    @PreAuthorize("hasAnyRole('Admin','Operador','Cliente')")
    public List<ProductResponse> list(Authentication authentication) {
        boolean staff = CurrentUser.from(authentication).isStaff();
        return service.list(!staff).stream().map(ProductResponse::from).toList();
    }

    @GetMapping("/products/{id}")
    @PreAuthorize("hasAnyRole('Admin','Operador','Cliente')")
    public ProductResponse get(@PathVariable Long id) {
        return ProductResponse.from(service.get(id));
    }

    @PostMapping("/products")
    @PreAuthorize("hasRole('Admin')")
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest request,
                                                  Authentication authentication, HttpServletRequest http) {
        ProductResponse created = ProductResponse.from(service.create(request));
        audit(authentication, http, created.id(), "PRODUCT_CREATED", "sku=" + created.sku());
        return ResponseEntity.created(URI.create("/api/catalog/products/" + created.id())).body(created);
    }

    @PutMapping("/products/{id}")
    @PreAuthorize("hasRole('Admin')")
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductRequest request,
                                  Authentication authentication, HttpServletRequest http) {
        ProductResponse updated = ProductResponse.from(service.update(id, request));
        audit(authentication, http, id, "PRODUCT_UPDATED",
                "precio=" + updated.price() + " stock=" + updated.stock());
        return updated;
    }

    @DeleteMapping("/products/{id}")
    @PreAuthorize("hasRole('Admin')")
    public ResponseEntity<Void> deactivate(@PathVariable Long id,
                                           Authentication authentication, HttpServletRequest http) {
        service.deactivate(id);
        audit(authentication, http, id, "PRODUCT_DEACTIVATED", "baja lógica");
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/stock/reserve")
    @PreAuthorize("hasAnyRole('Admin','Operador')")
    public ResponseEntity<Void> reserve(@Valid @RequestBody StockRequest request,
                                        Authentication authentication, HttpServletRequest http) {
        service.reserve(request);
        audit(authentication, http, request.orderId(), "STOCK_RESERVED", "items=" + request.items().size());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/stock/release")
    @PreAuthorize("hasAnyRole('Admin','Operador')")
    public ResponseEntity<Void> release(@Valid @RequestBody StockRequest request,
                                        Authentication authentication, HttpServletRequest http) {
        service.release(request);
        audit(authentication, http, request.orderId(), "STOCK_RELEASED", "items=" + request.items().size());
        return ResponseEntity.noContent().build();
    }

    private void audit(Authentication authentication, HttpServletRequest http,
                       Object entityId, String action, String detail) {
        CurrentUser user = CurrentUser.from(authentication);
        String entityType = action.startsWith("STOCK") ? "ORDER_STOCK" : "PRODUCT";
        audit.publish(entityType, String.valueOf(entityId), action,
                user.username(), user.primaryRole(), RequestOrigin.of(http), detail);
    }
}
