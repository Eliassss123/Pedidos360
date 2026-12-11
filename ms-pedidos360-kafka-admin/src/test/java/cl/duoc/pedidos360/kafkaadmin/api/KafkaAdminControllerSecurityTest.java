package cl.duoc.pedidos360.kafkaadmin.api;

import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.duoc.pedidos360.common.security.Pedidos360SecurityConfig;
import cl.duoc.pedidos360.common.web.ApiExceptionHandler;
import cl.duoc.pedidos360.kafkaadmin.service.KafkaAdminService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(KafkaAdminController.class)
@Import({Pedidos360SecurityConfig.class, ApiExceptionHandler.class})
class KafkaAdminControllerSecurityTest {
    @Autowired MockMvc mvc;
    @MockitoBean KafkaAdminService service;
    @MockitoBean JwtDecoder jwtDecoder;

    @Test
    void anonymousIsRejected() throws Exception {
        mvc.perform(get("/api/admin/kafka/topics")).andExpect(status().isUnauthorized());
    }

    @Test
    void nonAdminsCannotListTopics() throws Exception {
        mvc.perform(get("/api/admin/kafka/topics")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_Operador"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminDeletesTopics() throws Exception {
        mvc.perform(delete("/api/admin/kafka/topics/demo")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_Admin"))))
                .andExpect(status().isNoContent());
        verify(service).deleteTopic("demo");
    }
}
