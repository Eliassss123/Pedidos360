package cl.duoc.pedidos360.common.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Exchange;
import org.springframework.amqp.core.Queue;

/** La topología debe coincidir con la del enunciado: 3 colas + 3 DLQ, exchanges direct/topic/dlx y sus bindings. */
class RabbitTopologyConfigTest {
    final Declarables topology = new RabbitTopologyConfig().pedidos360Topology();

    @Test
    void declaresSixQueuesWithDeadLettersOnlyOnWorkQueues() {
        List<Queue> queues = topology.getDeclarablesByType(Queue.class);

        assertThat(queues).extracting(Queue::getName).containsExactlyInAnyOrder(
                "q.cmd.email", "q.cmd.kitchen", "q.cmd.invoice",
                "q.cmd.email.dlq", "q.cmd.kitchen.dlq", "q.cmd.invoice.dlq");
        queues.stream().filter(q -> !q.getName().endsWith(".dlq")).forEach(q ->
                assertThat(q.getArguments()).containsEntry("x-dead-letter-exchange", "cmd.dead.dlx")
                        .containsKey("x-dead-letter-routing-key"));
        queues.stream().filter(q -> q.getName().endsWith(".dlq")).forEach(q ->
                assertThat(q.getArguments()).doesNotContainKey("x-dead-letter-exchange"));
    }

    @Test
    void declaresDirectTopicAndDeadLetterExchanges() {
        List<Exchange> exchanges = topology.getDeclarablesByType(Exchange.class);

        assertThat(exchanges).extracting(Exchange::getName, Exchange::getType).containsExactlyInAnyOrder(
                org.assertj.core.groups.Tuple.tuple("cmd.direct", "direct"),
                org.assertj.core.groups.Tuple.tuple("cmd.topic", "topic"),
                org.assertj.core.groups.Tuple.tuple("cmd.dead.dlx", "direct"));
    }

    @Test
    void bindsQueuesWithTheRoutingKeysAndPatternsOfTheCase() {
        List<Binding> bindings = topology.getDeclarablesByType(Binding.class);

        assertThat(bindings).extracting(Binding::getExchange, Binding::getDestination, Binding::getRoutingKey)
                .containsExactlyInAnyOrder(
                        org.assertj.core.groups.Tuple.tuple("cmd.direct", "q.cmd.email", "email.send"),
                        org.assertj.core.groups.Tuple.tuple("cmd.direct", "q.cmd.kitchen", "kitchen.ticket"),
                        org.assertj.core.groups.Tuple.tuple("cmd.direct", "q.cmd.invoice", "invoice.gen"),
                        org.assertj.core.groups.Tuple.tuple("cmd.topic", "q.cmd.email", "email.*"),
                        org.assertj.core.groups.Tuple.tuple("cmd.topic", "q.cmd.kitchen", "kitchen.#"),
                        org.assertj.core.groups.Tuple.tuple("cmd.topic", "q.cmd.invoice", "invoice.*"),
                        org.assertj.core.groups.Tuple.tuple("cmd.dead.dlx", "q.cmd.email.dlq", "email.send"),
                        org.assertj.core.groups.Tuple.tuple("cmd.dead.dlx", "q.cmd.kitchen.dlq", "kitchen.ticket"),
                        org.assertj.core.groups.Tuple.tuple("cmd.dead.dlx", "q.cmd.invoice.dlq", "invoice.gen"));
    }
}
