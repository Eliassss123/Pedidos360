package cl.duoc.pedidos360.catalog;

import cl.duoc.pedidos360.common.messaging.KafkaProducerConfig;
import cl.duoc.pedidos360.common.security.Pedidos360SecurityConfig;
import cl.duoc.pedidos360.common.web.ApiExceptionHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/** Enlaza seguridad Azure AD, manejo de errores y productor Kafka de auditoría (no se carga en slices de test). */
@Configuration
@Import({Pedidos360SecurityConfig.class, ApiExceptionHandler.class, KafkaProducerConfig.class})
public class CatalogConfig {
}
