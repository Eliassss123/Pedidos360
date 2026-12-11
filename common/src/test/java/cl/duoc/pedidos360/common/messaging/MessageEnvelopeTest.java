package cl.duoc.pedidos360.common.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MessageEnvelopeTest {

    @Test
    void carriesTheCommonEnvelopeFields() {
        MessageEnvelope envelope = MessageEnvelope.of("EmailSend", "order-1", Map.of("to", "a@b.cl"));

        assertThat(envelope.type()).isEqualTo("EmailSend");
        assertThat(envelope.eventId()).isNotBlank();
        assertThat(envelope.traceId()).isNotBlank();
        assertThat(envelope.timestamp()).isNotNull();
        assertThat(envelope.correlationId()).isEqualTo("order-1");
    }

    @Test
    void survivesAJsonRoundTrip() throws Exception {
        ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
        MessageEnvelope original = MessageEnvelope.of("KitchenTicket", "order-9", Map.of("orderId", 9));

        MessageEnvelope copy = mapper.readValue(mapper.writeValueAsBytes(original), MessageEnvelope.class);

        assertThat(copy.eventId()).isEqualTo(original.eventId());
        assertThat(copy.payload()).containsEntry("orderId", 9);
    }
}
