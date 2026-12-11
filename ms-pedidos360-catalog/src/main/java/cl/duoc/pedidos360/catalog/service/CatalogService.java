package cl.duoc.pedidos360.catalog.service;

import cl.duoc.pedidos360.catalog.api.ProductRequest;
import cl.duoc.pedidos360.catalog.api.StockRequest;
import cl.duoc.pedidos360.catalog.domain.Product;
import cl.duoc.pedidos360.catalog.domain.ProductRepository;
import cl.duoc.pedidos360.catalog.domain.StockMovement;
import cl.duoc.pedidos360.catalog.domain.StockMovementRepository;
import cl.duoc.pedidos360.common.web.ConflictException;
import cl.duoc.pedidos360.common.web.NotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CatalogService {
    private final ProductRepository products;
    private final StockMovementRepository movements;

    public CatalogService(ProductRepository products, StockMovementRepository movements) {
        this.products = products;
        this.movements = movements;
    }

    @Transactional(readOnly = true)
    public List<Product> list(boolean onlyActive) {
        return onlyActive ? products.findByActiveTrueOrderByNameAsc() : products.findAll();
    }

    @Transactional(readOnly = true)
    public Product get(Long id) {
        return products.findById(id).orElseThrow(() -> new NotFoundException("Producto " + id + " no existe"));
    }

    @Transactional
    public Product create(ProductRequest request) {
        if (products.existsBySku(request.sku())) {
            throw new ConflictException("Ya existe un producto con SKU " + request.sku());
        }
        return products.save(new Product(request.sku(), request.name(), request.description(),
                request.price(), request.stock()));
    }

    @Transactional
    public Product update(Long id, ProductRequest request) {
        Product product = get(id);
        product.update(request.name(), request.description(), request.price(), request.stock(),
                request.active() == null || request.active());
        return product;
    }

    @Transactional
    public Product deactivate(Long id) {
        Product product = get(id);
        product.deactivate();
        return product;
    }

    /** Descuenta stock al aceptar un pedido. Idempotente por (pedido, producto). Todo o nada. */
    @Transactional
    public void reserve(StockRequest request) {
        for (StockRequest.Item item : request.items()) {
            if (movements.existsByOrderIdAndProductIdAndType(
                    request.orderId(), item.productId(), StockMovement.Type.RESERVE)) {
                continue;
            }
            Product product = get(item.productId());
            if (products.decrementStock(item.productId(), item.quantity()) == 0) {
                throw new ConflictException("Stock insuficiente para " + product.getName()
                        + " (solicitado " + item.quantity() + ")");
            }
            movements.save(new StockMovement(request.orderId(), item.productId(),
                    item.quantity(), StockMovement.Type.RESERVE));
        }
    }

    /** Devuelve el stock reservado al cancelar un pedido ya aceptado. Idempotente. */
    @Transactional
    public void release(StockRequest request) {
        for (StockRequest.Item item : request.items()) {
            boolean reserved = movements.existsByOrderIdAndProductIdAndType(
                    request.orderId(), item.productId(), StockMovement.Type.RESERVE);
            boolean released = movements.existsByOrderIdAndProductIdAndType(
                    request.orderId(), item.productId(), StockMovement.Type.RELEASE);
            if (!reserved || released) {
                continue;
            }
            products.incrementStock(item.productId(), item.quantity());
            movements.save(new StockMovement(request.orderId(), item.productId(),
                    item.quantity(), StockMovement.Type.RELEASE));
        }
    }
}
