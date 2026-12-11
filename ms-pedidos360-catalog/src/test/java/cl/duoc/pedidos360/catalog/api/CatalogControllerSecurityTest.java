package cl.duoc.pedidos360.catalog.api;

import static org.mockito.ArgumentMatchers.any;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.duoc.pedidos360.catalog.domain.Product;
import cl.duoc.pedidos360.catalog.service.CatalogService;
import cl.duoc.pedidos360.common.messaging.AuditEventPublisher;
import cl.duoc.pedidos360.common.security.Pedidos360SecurityConfig;
import cl.duoc.pedidos360.common.web.ApiExceptionHandler;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CatalogController.class)
@Import({Pedidos360SecurityConfig.class, ApiExceptionHandler.class})
class CatalogControllerSecurityTest {
    @Autowired MockMvc mvc;
    @MockitoBean CatalogService service;
    @MockitoBean AuditEventPublisher audit;
    @MockitoBean JwtDecoder jwtDecoder;

    private static final String BODY = """
            {"sku":"PAN-01","name":"Pan","description":"","price":2500,"stock":10,"active":true}
            """;

    @Test
    void anonymousRequestsAreRejected() throws Exception {
        mvc.perform(get("/api/catalog/products")).andExpect(status().isUnauthorized());
    }

    @Test
    void clienteCanReadButCannotCreateProducts() throws Exception {
        Mockito.when(service.list(true)).thenReturn(List.of());
        var cliente = jwt().authorities(new SimpleGrantedAuthority("ROLE_Cliente"));

        mvc.perform(get("/api/catalog/products").with(cliente)).andExpect(status().isOk());
        mvc.perform(post("/api/catalog/products").with(cliente)
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanCreateProducts() throws Exception {
        Mockito.when(service.create(any())).thenReturn(
                new Product("PAN-01", "Pan", "", new BigDecimal("2500"), 10));

        mvc.perform(post("/api/catalog/products")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_Admin")))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated());
    }
}
