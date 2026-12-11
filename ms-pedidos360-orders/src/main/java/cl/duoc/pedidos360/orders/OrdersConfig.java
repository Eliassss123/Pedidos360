package cl.duoc.pedidos360.orders;

import cl.duoc.pedidos360.common.messaging.KafkaProducerConfig;
import cl.duoc.pedidos360.common.messaging.RabbitTopologyConfig;
import cl.duoc.pedidos360.common.security.Pedidos360SecurityConfig;
import cl.duoc.pedidos360.common.web.ApiExceptionHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/** Seguridad Azure AD, errores, productor Kafka, topología RabbitMQ y conversor JSON de comandos. */
@Configuration
@Import({Pedidos360SecurityConfig.class, ApiExceptionHandler.class,
        KafkaProducerConfig.class, RabbitTopologyConfig.class})
public class OrdersConfig {

    @Bean
    MessageConverter rabbitMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}
