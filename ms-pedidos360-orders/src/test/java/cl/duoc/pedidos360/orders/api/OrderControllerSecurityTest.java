package cl.duoc.pedidos360.orders.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.duoc.pedidos360.common.security.Pedidos360SecurityConfig;
import cl.duoc.pedidos360.common.web.ApiExceptionHandler;
import cl.duoc.pedidos360.common.web.ConflictException;
import cl.duoc.pedidos360.orders.domain.Order;
import cl.duoc.pedidos360.orders.domain.OrderItem;
import cl.duoc.pedidos360.orders.domain.OrderStatus;
import cl.duoc.pedidos360.orders.service.OrderService;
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

@WebMvcTest(OrderController.class)
@Import({Pedidos360SecurityConfig.class, ApiExceptionHandler.class})
class OrderControllerSecurityTest {
    @Autowired MockMvc mvc;
    @MockitoBean OrderService service;
    @MockitoBean JwtDecoder jwtDecoder;

    private static Order order() {
        return new Order("ana@mail.cl", List.of(new OrderItem(1L, "Pan", 1, new BigDecimal("2500"))));
    }

    @Test
    void requestsWithoutTokenAreRejected() throws Exception {
        mvc.perform(get("/api/orders")).andExpect(status().isUnauthorized());
    }

    @Test
    void auditorRoleCannotUseTheOrdersApi() throws Exception {
        mvc.perform(get("/api/orders")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_Auditor"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void operatorChangesStatusAndGetsTheUpdatedOrder() throws Exception {
        Order accepted = order();
        accepted.changeStatus(OrderStatus.ACEPTADO);
        Mockito.when(service.changeStatus(eq(5L), eq(OrderStatus.ACEPTADO), any(), any())).thenReturn(accepted);

        mvc.perform(put("/api/orders/5/status")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_Operador")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ACEPTADO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACEPTADO"));
    }

    @Test
    void invalidTransitionsReturnConflict() throws Exception {
        Mockito.when(service.changeStatus(eq(5L), eq(OrderStatus.DESPACHADO), any(), any()))
                .thenThrow(new ConflictException("No se puede despachar un pedido que no ha sido aceptado"));

        mvc.perform(put("/api/orders/5/status")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_Operador")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DESPACHADO\"}"))
                .andExpect(status().isConflict());
    }
}
