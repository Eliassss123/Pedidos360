package cl.duoc.pedidos360.kafkaadmin.config;

import cl.duoc.pedidos360.common.messaging.Topology;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.config.TopicConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Tópicos versionados del caso Pedidos360 (3 particiones y 3 réplicas, min.insync.replicas=2).
 * Se crean al iniciar el servicio contra el clúster de 3 brokers.
 */
@Configuration
public class TopicConfiguration {
    private static final String DAYS_7 = "604800000";
    private static final String DAYS_14 = "1209600000";
    private static final String DAYS_30 = "2592000000";

    /** Flujo canónico de eventos de negocio: fuente de verdad de reportería y auditoría. */
    @Bean
    NewTopic ordersEvents() {
        return TopicBuilder.name(Topology.TOPIC_ORDER_EVENTS)
                .partitions(3).replicas(3)
                .config(TopicConfig.CLEANUP_POLICY_CONFIG, TopicConfig.CLEANUP_POLICY_DELETE)
                .config(TopicConfig.RETENTION_MS_CONFIG, DAYS_7)
                .config(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG, "2")
                .build();
    }

    /** Línea de tiempo de auditoría: compact,delete con retención de 30 días. */
    @Bean
    NewTopic auditTimeline() {
        return TopicBuilder.name(Topology.TOPIC_AUDIT_TIMELINE)
                .partitions(3).replicas(3)
                .config(TopicConfig.CLEANUP_POLICY_CONFIG,
                        TopicConfig.CLEANUP_POLICY_COMPACT + "," + TopicConfig.CLEANUP_POLICY_DELETE)
                .config(TopicConfig.RETENTION_MS_CONFIG, DAYS_30)
                .config(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG, "2")
                .build();
    }

    /** Dead Letter Topic del consumidor de reportería. */
    @Bean
    NewTopic reportDlt() {
        return dlt(Topology.DLT_REPORT);
    }

    /** Dead Letter Topic del consumidor de auditoría. */
    @Bean
    NewTopic auditDlt() {
        return dlt(Topology.DLT_AUDIT);
    }

    private static NewTopic dlt(String name) {
        return TopicBuilder.name(name)
                .partitions(3).replicas(3)
                .config(TopicConfig.CLEANUP_POLICY_CONFIG, TopicConfig.CLEANUP_POLICY_DELETE)
                .config(TopicConfig.RETENTION_MS_CONFIG, DAYS_14)
                .build();
    }
}
