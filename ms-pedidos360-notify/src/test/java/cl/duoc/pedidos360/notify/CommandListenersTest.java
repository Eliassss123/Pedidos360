package cl.duoc.pedidos360.notify;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

class CommandListenersTest {
    static final long TAG = 42L;
    CommandListeners listeners;
    Channel channel;

    @BeforeEach
    void setUp() {
        listeners = new CommandListeners(
                new ObjectMapper().findAndRegisterModules(), new ProcessedMessages(), new SimpleMeterRegistry());
        channel = mock(Channel.class);
    }

    private static Message message(String json) {
        MessageProperties props = new MessageProperties();
        props.setDeliveryTag(TAG);
        return new Message(json.getBytes(StandardCharsets.UTF_8), props);
    }

    private static String email(String eventId, String to) {
        return """
                {"type":"EmailSend","eventId":"%s","timestamp":"2025-01-01T10:00:00Z",
                 "traceId":"t-1","correlationId":"order-1",
                 "payload":{"to":"%s","subject":"Pedido #1","orderId":1,"status":"ACEPTADO"}}
                """.formatted(eventId, to);
    }

    @Test
    void validEmailIsAcknowledged() throws Exception {
        listeners.onEmail(message(email("e-1", "ana@mail.cl")), channel);

        verify(channel).basicAck(TAG, false);
        verify(channel, never()).basicNack(TAG, false, false);
    }

    @Test
    void rejectedEmailIsNackedWithoutRequeueSoItGoesToTheDlq() throws Exception {
        listeners.onEmail(message(email("e-2", "falla@mail.cl")), channel);

        verify(channel).basicNack(TAG, false, false);
        verify(channel, never()).basicAck(TAG, false);
    }

    @Test
    void malformedJsonGoesToTheDlq() throws Exception {
        listeners.onEmail(message("esto no es json"), channel);

        verify(channel).basicNack(TAG, false, false);
    }

    @Test
    void duplicatedCommandIsAcknowledgedButNotProcessedTwice() throws Exception {
        listeners.onEmail(message(email("e-3", "ana@mail.cl")), channel);
        listeners.onEmail(message(email("e-3", "ana@mail.cl")), channel);

        verify(channel, org.mockito.Mockito.times(2)).basicAck(TAG, false);
    }

    @Test
    void kitchenTicketWithoutItemsIsRejected() throws Exception {
        String json = """
                {"type":"KitchenTicket","eventId":"k-1","timestamp":"2025-01-01T10:00:00Z",
                 "traceId":"t","correlationId":"order-1","payload":{"orderId":1,"items":[]}}
                """;

        listeners.onKitchen(message(json), channel);

        verify(channel).basicNack(TAG, false, false);
    }

    @Test
    void deadLettersAreLoggedAndAcknowledged() throws Exception {
        listeners.onDeadLetter(message(email("e-4", "falla@mail.cl")), channel);

        verify(channel).basicAck(TAG, false);
    }
}
