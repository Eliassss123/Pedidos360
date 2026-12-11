package cl.duoc.pedidos360.report;

import cl.duoc.pedidos360.common.messaging.KafkaDltConfig;
import cl.duoc.pedidos360.common.security.Pedidos360SecurityConfig;
import cl.duoc.pedidos360.common.web.ApiExceptionHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration
@Import({Pedidos360SecurityConfig.class, ApiExceptionHandler.class, KafkaDltConfig.class})
public class ReportConfig {
}
