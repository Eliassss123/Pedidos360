package cl.duoc.pedidos360.common.messaging;

/** Nombres de la topología RabbitMQ y Kafka compartidos por todos los servicios. */
public final class Topology {
    // RabbitMQ: exchanges
    public static final String EX_DIRECT = "cmd.direct";
    public static final String EX_TOPIC = "cmd.topic";
    public static final String EX_DLX = "cmd.dead.dlx";

    // RabbitMQ: colas de trabajo y DLQ
    public static final String Q_EMAIL = "q.cmd.email";
    public static final String Q_KITCHEN = "q.cmd.kitchen";
    public static final String Q_INVOICE = "q.cmd.invoice";
    public static final String Q_EMAIL_DLQ = "q.cmd.email.dlq";
    public static final String Q_KITCHEN_DLQ = "q.cmd.kitchen.dlq";
    public static final String Q_INVOICE_DLQ = "q.cmd.invoice.dlq";

    // RabbitMQ: routing keys
    public static final String RK_EMAIL = "email.send";
    public static final String RK_KITCHEN = "kitchen.ticket";
    public static final String RK_KITCHEN_THERMAL = "kitchen.ticket.thermal";
    public static final String RK_INVOICE = "invoice.gen";

    // Kafka
    public static final String TOPIC_ORDER_EVENTS = "orders.events";
    public static final String TOPIC_AUDIT_TIMELINE = "audit.timeline";
    public static final String DLT_REPORT = "orders.events.report.DLT";
    public static final String DLT_AUDIT = "audit.timeline.audit.DLT";

    private Topology() {
    }
}
