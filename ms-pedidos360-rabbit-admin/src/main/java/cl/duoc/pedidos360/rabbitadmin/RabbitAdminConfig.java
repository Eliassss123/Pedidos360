package cl.duoc.pedidos360.rabbitadmin;

import cl.duoc.pedidos360.common.messaging.RabbitTopologyConfig;
import cl.duoc.pedidos360.common.security.Pedidos360SecurityConfig;
import cl.duoc.pedidos360.common.web.ApiExceptionHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration
@Import({Pedidos360SecurityConfig.class, ApiExceptionHandler.class, RabbitTopologyConfig.class})
public class RabbitAdminConfig {
}
