package cl.duoc.pedidos360.notify;

import cl.duoc.pedidos360.common.messaging.RabbitTopologyConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

/** Consumidor de comandos RabbitMQ (no público, sin base de datos). */
@SpringBootApplication
@Import(RabbitTopologyConfig.class)
public class NotifyApplication {
    public static void main(String[] args) {
        SpringApplication.run(NotifyApplication.class, args);
    }
}
