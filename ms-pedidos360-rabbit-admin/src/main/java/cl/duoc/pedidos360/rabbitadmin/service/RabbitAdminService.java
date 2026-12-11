package cl.duoc.pedidos360.rabbitadmin.service;

import cl.duoc.pedidos360.common.web.NotFoundException;
import cl.duoc.pedidos360.rabbitadmin.api.BindingRequest;
import cl.duoc.pedidos360.rabbitadmin.api.ExchangeRequest;
import cl.duoc.pedidos360.rabbitadmin.api.QueueRequest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import org.springframework.amqp.core.AbstractExchange;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Exchange;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.HeadersExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.stereotype.Service;

/** Operaciones de administración sobre el clúster RabbitMQ usando {@link AmqpAdmin} (AMQP). */
@Service
public class RabbitAdminService {
    private final AmqpAdmin admin;
    private final RabbitManagementClient management;

    public RabbitAdminService(AmqpAdmin admin, RabbitManagementClient management) {
        this.admin = admin;
        this.management = management;
    }

    // ---- colas ----

    public String createQueue(QueueRequest request) {
        ensureNotReserved(request.name());
        Map<String, Object> args = new HashMap<>();
        if (request.deadLetterExchange() != null && !request.deadLetterExchange().isBlank()) {
            args.put("x-dead-letter-exchange", request.deadLetterExchange());
            if (request.deadLetterRoutingKey() != null && !request.deadLetterRoutingKey().isBlank()) {
                args.put("x-dead-letter-routing-key", request.deadLetterRoutingKey());
            }
        }
        if (request.messageTtlMs() != null && request.messageTtlMs() > 0) {
            args.put("x-message-ttl", request.messageTtlMs());
        }
        Queue queue = new Queue(request.name(),
                request.durable() == null || request.durable(), false,
                request.autoDelete() != null && request.autoDelete(), args);
        return admin.declareQueue(queue);
    }

    public void deleteQueue(String name) {
        ensureNotReserved(name);
        // queue.delete es idempotente en RabbitMQ (devuelve true aunque no exista): se verifica antes
        if (admin.getQueueProperties(name) == null || !admin.deleteQueue(name)) {
            throw new NotFoundException("La cola " + name + " no existe");
        }
    }

    public int purgeQueue(String name) {
        ensureNotReserved(name);
        if (admin.getQueueProperties(name) == null) {
            throw new NotFoundException("La cola " + name + " no existe");
        }
        return admin.purgeQueue(name);
    }

    public Map<String, Object> queueInfo(String name) {
        Properties props = admin.getQueueProperties(name);
        if (props == null) {
            throw new NotFoundException("La cola " + name + " no existe");
        }
        Map<String, Object> info = new HashMap<>();
        info.put("name", props.get("QUEUE_NAME"));
        info.put("messages", props.get("QUEUE_MESSAGE_COUNT"));
        info.put("consumers", props.get("QUEUE_CONSUMER_COUNT"));
        return info;
    }

    public List<Map<String, Object>> listQueues() {
        return management.get("/api/queues",
                List.of("name", "vhost", "durable", "auto_delete", "arguments", "messages", "consumers", "node", "state"));
    }

    // ---- exchanges ----

    public void createExchange(ExchangeRequest request) {
        ensureNotReserved(request.name());
        boolean durable = request.durable() == null || request.durable();
        boolean autoDelete = request.autoDelete() != null && request.autoDelete();
        AbstractExchange exchange = switch (request.type()) {
            case "direct" -> new DirectExchange(request.name(), durable, autoDelete);
            case "topic" -> new TopicExchange(request.name(), durable, autoDelete);
            case "fanout" -> new FanoutExchange(request.name(), durable, autoDelete);
            case "headers" -> new HeadersExchange(request.name(), durable, autoDelete);
            default -> throw new IllegalArgumentException("Tipo de exchange no soportado: " + request.type());
        };
        admin.declareExchange((Exchange) exchange);
    }

    public void deleteExchange(String name) {
        ensureNotReserved(name);
        if (!admin.deleteExchange(name)) {
            throw new NotFoundException("El exchange " + name + " no existe");
        }
    }

    public List<Map<String, Object>> listExchanges() {
        return management.get("/api/exchanges", List.of("name", "vhost", "type", "durable", "auto_delete", "internal"));
    }

    // ---- bindings ----

    public void createBinding(BindingRequest request) {
        admin.declareBinding(toBinding(request));
    }

    public void deleteBinding(BindingRequest request) {
        admin.removeBinding(toBinding(request));
    }

    public List<Map<String, Object>> listBindings() {
        return management.get("/api/bindings",
                List.of("source", "destination", "destination_type", "routing_key", "vhost"));
    }

    private static Binding toBinding(BindingRequest request) {
        return new Binding(request.queue(), Binding.DestinationType.QUEUE, request.exchange(),
                request.routingKey() == null ? "" : request.routingKey(), Map.of());
    }

    private static void ensureNotReserved(String name) {
        if (name.startsWith("amq.")) {
            throw new IllegalArgumentException("Los nombres que empiezan con 'amq.' están reservados por RabbitMQ");
        }
    }
}
