package cl.duoc.pedidos360.notify;

import static cl.duoc.pedidos360.common.messaging.Topology.*;

import cl.duoc.pedidos360.common.messaging.MessageEnvelope;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import io.micrometer.core.instrument.MeterRegistry;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Consumidores de las 3 colas de trabajo (email, cocina, boleta) y de sus DLQ.
 * Cada mensaje termina en ACK (procesado o duplicado) o en NACK sin reencolar,
 * lo que lo envía a la DLQ mediante el DLX {@code cmd.dead.dlx}.
 * Los envíos reales (SMTP, impresora, PDF) están simulados con logs.
 */
@Component
public class CommandListeners {
    private static final Logger log = LoggerFactory.getLogger(CommandListeners.class);
    private static final Logger dlqLog = LoggerFactory.getLogger("pedidos360.dlq");
    static final int MAX_ATTEMPTS = 3;

    private final ObjectMapper mapper;
    private final ProcessedMessages processed;
    private final MeterRegistry metrics;

    public CommandListeners(ObjectMapper mapper, ProcessedMessages processed, MeterRegistry metrics) {
        this.mapper = mapper;
        this.processed = processed;
        this.metrics = metrics;
    }

    @RabbitListener(queues = Q_EMAIL)
    public void onEmail(Message message, Channel channel) throws IOException {
        handle(Q_EMAIL, message, channel, this::sendEmail);
    }

    @RabbitListener(queues = Q_KITCHEN)
    public void onKitchen(Message message, Channel channel) throws IOException {
        handle(Q_KITCHEN, message, channel, this::printKitchenTicket);
    }

    @RabbitListener(queues = Q_INVOICE)
    public void onInvoice(Message message, Channel channel) throws IOException {
        handle(Q_INVOICE, message, channel, this::generateInvoice);
    }

    /** Registra en el log (y en métricas) todo mensaje que llegó a una DLQ, con la causa según x-death. */
    @RabbitListener(queues = {Q_EMAIL_DLQ, Q_KITCHEN_DLQ, Q_INVOICE_DLQ})
    public void onDeadLetter(Message message, Channel channel) throws IOException {
        long tag = message.getMessageProperties().getDeliveryTag();
        String queue = message.getMessageProperties().getConsumerQueue();
        List<Map<String, ?>> deaths = message.getMessageProperties().getXDeathHeader();
        String reason = "desconocida";
        String originQueue = "desconocida";
        Object count = "?";
        if (deaths != null && !deaths.isEmpty()) {
            Map<String, ?> first = deaths.get(0);
            reason = String.valueOf(first.get("reason"));
            originQueue = String.valueOf(first.get("queue"));
            count = first.get("count");
        }
        dlqLog.error("MENSAJE NO ENTREGADO dlq={} colaOrigen={} motivo={} veces={} cuerpo={}",
                queue, originQueue, reason, count, new String(message.getBody()));
        metrics.counter("pedidos360.dlq.messages", "queue", String.valueOf(queue)).increment();
        channel.basicAck(tag, false);
    }

    interface Action {
        void run(MessageEnvelope envelope) throws Exception;
    }

    void handle(String queue, Message message, Channel channel, Action action) throws IOException {
        long tag = message.getMessageProperties().getDeliveryTag();
        MessageEnvelope envelope;
        try {
            envelope = mapper.readValue(message.getBody(), MessageEnvelope.class);
            if (envelope.eventId() == null || envelope.payload() == null) {
                throw new IllegalArgumentException("Envelope sin eventId o payload");
            }
        } catch (Exception e) {
            log.error("Mensaje inválido en {} -> DLQ: {}", queue, e.getMessage());
            channel.basicNack(tag, false, false);
            return;
        }
        if (!processed.markIfNew(envelope.eventId())) {
            log.warn("Comando duplicado ignorado queue={} eventId={}", queue, envelope.eventId());
            channel.basicAck(tag, false);
            return;
        }
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                action.run(envelope);
                channel.basicAck(tag, false);
                metrics.counter("pedidos360.commands.processed", "queue", queue).increment();
                return;
            } catch (IllegalArgumentException permanent) {
                fail(queue, envelope, channel, tag, "error permanente: " + permanent.getMessage());
                return;
            } catch (Exception transientError) {
                log.warn("Intento {}/{} fallido queue={} eventId={}: {}",
                        attempt, MAX_ATTEMPTS, queue, envelope.eventId(), transientError.getMessage());
                if (attempt == MAX_ATTEMPTS) {
                    fail(queue, envelope, channel, tag, "reintentos agotados: " + transientError.getMessage());
                    return;
                }
                sleep(200L * attempt);
            }
        }
    }

    private void fail(String queue, MessageEnvelope envelope, Channel channel, long tag, String reason)
            throws IOException {
        log.error("Comando rechazado queue={} eventId={} correlationId={} -> DLQ ({})",
                queue, envelope.eventId(), envelope.correlationId(), reason);
        processed.forget(envelope.eventId());
        channel.basicNack(tag, false, false);
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void sendEmail(MessageEnvelope envelope) {
        Map<String, Object> p = envelope.payload();
        String to = String.valueOf(p.get("to"));
        if (!to.contains("@")) {
            throw new IllegalArgumentException("Destinatario inválido: " + to);
        }
        if (to.contains("falla")) {
            // Atajo para la demo: un correo con "falla" provoca un rechazo y termina en q.cmd.email.dlq
            throw new IllegalArgumentException("Casilla rechazada por el proveedor simulado");
        }
        log.info("EMAIL simulado to={} asunto='{}' orderId={} traceId={} correlationId={}",
                to, p.get("subject"), p.get("orderId"), envelope.traceId(), envelope.correlationId());
    }

    private void printKitchenTicket(MessageEnvelope envelope) {
        Object items = envelope.payload().get("items");
        if (!(items instanceof List<?> list) || list.isEmpty()) {
            throw new IllegalArgumentException("El ticket de cocina no tiene ítems");
        }
        log.info("TICKET COCINA simulado orderId={} items={} traceId={}",
                envelope.payload().get("orderId"), list, envelope.traceId());
    }

    private void generateInvoice(MessageEnvelope envelope) {
        Object total = envelope.payload().get("total");
        if (total == null) {
            throw new IllegalArgumentException("La boleta no tiene total");
        }
        log.info("BOLETA simulada (PDF) orderId={} cliente={} total={} traceId={}",
                envelope.payload().get("orderId"), envelope.payload().get("customerEmail"),
                total, envelope.traceId());
    }
}
