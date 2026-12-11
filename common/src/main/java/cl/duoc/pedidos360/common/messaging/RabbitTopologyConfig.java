package cl.duoc.pedidos360.common.messaging;

import static cl.duoc.pedidos360.common.messaging.Topology.*;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Topología RabbitMQ del caso: 3 colas de trabajo con su DLQ, exchanges
 * direct (cmd.direct), topic (cmd.topic) y el DLX direct (cmd.dead.dlx).
 * Debe mantenerse idéntica a infra/mq/definitions.json (si difiere, RabbitMQ
 * responde PRECONDITION_FAILED al redeclarar).
 */
@Configuration
public class RabbitTopologyConfig {

    @Bean
    Declarables pedidos360Topology() {
        DirectExchange direct = new DirectExchange(EX_DIRECT, true, false);
        TopicExchange topic = new TopicExchange(EX_TOPIC, true, false);
        DirectExchange dlx = new DirectExchange(EX_DLX, true, false);

        Queue email = workQueue(Q_EMAIL, RK_EMAIL);
        Queue kitchen = workQueue(Q_KITCHEN, RK_KITCHEN);
        Queue invoice = workQueue(Q_INVOICE, RK_INVOICE);
        Queue emailDlq = QueueBuilder.durable(Q_EMAIL_DLQ).build();
        Queue kitchenDlq = QueueBuilder.durable(Q_KITCHEN_DLQ).build();
        Queue invoiceDlq = QueueBuilder.durable(Q_INVOICE_DLQ).build();

        Binding[] bindings = {
                BindingBuilder.bind(email).to(direct).with(RK_EMAIL),
                BindingBuilder.bind(kitchen).to(direct).with(RK_KITCHEN),
                BindingBuilder.bind(invoice).to(direct).with(RK_INVOICE),
                BindingBuilder.bind(email).to(topic).with("email.*"),
                BindingBuilder.bind(kitchen).to(topic).with("kitchen.#"),
                BindingBuilder.bind(invoice).to(topic).with("invoice.*"),
                BindingBuilder.bind(emailDlq).to(dlx).with(RK_EMAIL),
                BindingBuilder.bind(kitchenDlq).to(dlx).with(RK_KITCHEN),
                BindingBuilder.bind(invoiceDlq).to(dlx).with(RK_INVOICE)
        };
        return new Declarables(direct, topic, dlx, email, kitchen, invoice,
                emailDlq, kitchenDlq, invoiceDlq, bindings[0], bindings[1], bindings[2],
                bindings[3], bindings[4], bindings[5], bindings[6], bindings[7], bindings[8]);
    }

    private static Queue workQueue(String name, String deadLetterRoutingKey) {
        return QueueBuilder.durable(name)
                .deadLetterExchange(EX_DLX)
                .deadLetterRoutingKey(deadLetterRoutingKey)
                .build();
    }
}
