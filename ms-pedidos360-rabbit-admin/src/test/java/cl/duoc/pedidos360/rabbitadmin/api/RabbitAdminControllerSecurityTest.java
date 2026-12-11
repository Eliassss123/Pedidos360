package cl.duoc.pedidos360.rabbitadmin.api;

import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.duoc.pedidos360.common.security.Pedidos360SecurityConfig;
import cl.duoc.pedidos360.common.web.ApiExceptionHandler;
import cl.duoc.pedidos360.rabbitadmin.service.RabbitAdminService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(RabbitAdminController.class)
@Import({Pedidos360SecurityConfig.class, ApiExceptionHandler.class})
class RabbitAdminControllerSecurityTest {
    @Autowired MockMvc mvc;
    @MockitoBean RabbitAdminService service;
    @MockitoBean JwtDecoder jwtDecoder;

    @Test
    void anonymousIsRejected() throws Exception {
        mvc.perform(get("/api/admin/rabbit/queues")).andExpect(status().isUnauthorized());
    }

    @Test
    void operatorsCannotAdministerTheBroker() throws Exception {
        mvc.perform(delete("/api/admin/rabbit/queues/q.cmd.email")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_Operador"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCreatesBindings() throws Exception {
        mvc.perform(post("/api/admin/rabbit/bindings")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_Admin")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"exchange\":\"cmd.topic\",\"queue\":\"q.cmd.email\",\"routingKey\":\"email.#\"}"))
                .andExpect(status().isCreated());
        verify(service).createBinding(new BindingRequest("cmd.topic", "q.cmd.email", "email.#"));
    }

    @Test
    void invalidExchangeTypeIsABadRequest() throws Exception {
        mvc.perform(post("/api/admin/rabbit/exchanges")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_Admin")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"ex.x\",\"type\":\"random\"}"))
                .andExpect(status().isBadRequest());
    }
}
