package cl.duoc.pedidos360.orders.client;

import cl.duoc.pedidos360.common.web.ConflictException;
import cl.duoc.pedidos360.common.web.NotFoundException;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

@Component
public class RestCatalogClient implements CatalogClient {
    private final RestClient rest;

    public RestCatalogClient(@Value("${pedidos360.catalog.base-url}") String baseUrl) {
        this.rest = RestClient.builder().baseUrl(baseUrl).build();
    }

    @Override
    public ProductInfo getProduct(Long productId) {
        try {
            return rest.get().uri("/api/catalog/products/{id}", productId)
                    .header(HttpHeaders.AUTHORIZATION, bearer())
                    .retrieve().body(ProductInfo.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new NotFoundException("Producto " + productId + " no existe en el catálogo");
        }
    }

    @Override
    public void reserveStock(Long orderId, List<StockLine> lines) {
        post("/api/catalog/stock/reserve", orderId, lines);
    }

    @Override
    public void releaseStock(Long orderId, List<StockLine> lines) {
        post("/api/catalog/stock/release", orderId, lines);
    }

    private void post(String path, Long orderId, List<StockLine> lines) {
        try {
            rest.post().uri(path)
                    .header(HttpHeaders.AUTHORIZATION, bearer())
                    .body(Map.of("orderId", orderId, "items", lines))
                    .retrieve().toBodilessEntity();
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.CONFLICT) {
                throw new ConflictException("Stock insuficiente para aceptar el pedido " + orderId);
            }
            throw e;
        }
    }

    private static String bearer() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return "Bearer " + ((Jwt) principal).getTokenValue();
    }
}
