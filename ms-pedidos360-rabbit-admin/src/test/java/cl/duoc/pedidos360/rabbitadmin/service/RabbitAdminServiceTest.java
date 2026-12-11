package cl.duoc.pedidos360.rabbitadmin.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.pedidos360.common.web.NotFoundException;
import cl.duoc.pedidos360.rabbitadmin.api.BindingRequest;
import cl.duoc.pedidos360.rabbitadmin.api.ExchangeRequest;
import cl.duoc.pedidos360.rabbitadmin.api.QueueRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.Exchange;
import org.springframework.amqp.core.Queue;

class RabbitAdminServiceTest {
    AmqpAdmin admin = mock(AmqpAdmin.class);
    RabbitAdminService service;

    @BeforeEach
    void setUp() {
        service = new RabbitAdminService(admin, mock(RabbitManagementClient.class));
    }

    @Test
    void createsAQueueWithItsDeadLetterArguments() {
        when(admin.declareQueue(any(Queue.class))).thenReturn("q.demo");

        service.createQueue(new QueueRequest("q.demo", true, false, "cmd.dead.dlx", "demo", null));

        ArgumentCaptor<Queue> captor = ArgumentCaptor.forClass(Queue.class);
        verify(admin).declareQueue(captor.capture());
        assertThat(captor.getValue().isDurable()).isTrue();
        assertThat(captor.getValue().getArguments())
                .containsEntry("x-dead-letter-exchange", "cmd.dead.dlx")
                .containsEntry("x-dead-letter-routing-key", "demo");
    }

    @Test
    void createsExchangesOfTheRequestedType() {
        service.createExchange(new ExchangeRequest("ex.demo", "topic", true, false));

        ArgumentCaptor<Exchange> captor = ArgumentCaptor.forClass(Exchange.class);
        verify(admin).declareExchange(captor.capture());
        assertThat(captor.getValue().getType()).isEqualTo("topic");
        assertThat(captor.getValue().getName()).isEqualTo("ex.demo");
    }

    @Test
    void createsAndRemovesBindings() {
        BindingRequest request = new BindingRequest("cmd.topic", "q.demo", "demo.#");

        service.createBinding(request);
        service.deleteBinding(request);

        ArgumentCaptor<Binding> captor = ArgumentCaptor.forClass(Binding.class);
        verify(admin).declareBinding(captor.capture());
        verify(admin).removeBinding(any(Binding.class));
        assertThat(captor.getValue().getExchange()).isEqualTo("cmd.topic");
        assertThat(captor.getValue().getDestination()).isEqualTo("q.demo");
        assertThat(captor.getValue().getRoutingKey()).isEqualTo("demo.#");
    }

    @Test
    void deletingAMissingQueueIsANotFound() {
        when(admin.getQueueProperties("nope")).thenReturn(null);

        assertThatThrownBy(() -> service.deleteQueue("nope")).isInstanceOf(NotFoundException.class);
    }

    @Test
    void deletesExistingQueuesAndExchanges() {
        when(admin.getQueueProperties("q.demo")).thenReturn(new java.util.Properties());
        when(admin.deleteQueue("q.demo")).thenReturn(true);
        when(admin.deleteExchange("ex.demo")).thenReturn(true);

        service.deleteQueue("q.demo");
        service.deleteExchange("ex.demo");

        verify(admin).deleteQueue("q.demo");
        verify(admin).deleteExchange("ex.demo");
    }

    @Test
    void reservedBrokerNamesAreRefused() {
        assertThatThrownBy(() -> service.createQueue(new QueueRequest("amq.gen-x", true, false, null, null, null)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.deleteExchange("amq.direct"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
