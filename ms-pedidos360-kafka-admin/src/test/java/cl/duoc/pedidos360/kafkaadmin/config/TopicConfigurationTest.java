package cl.duoc.pedidos360.kafkaadmin.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.apache.kafka.clients.admin.NewTopic;
import org.junit.jupiter.api.Test;

class TopicConfigurationTest {
    final TopicConfiguration topics = new TopicConfiguration();

    @Test
    void businessTopicsHaveThreePartitionsAndThreeReplicas() {
        for (NewTopic topic : new NewTopic[] {topics.ordersEvents(), topics.auditTimeline()}) {
            assertThat(topic.numPartitions()).isEqualTo(3);
            assertThat(topic.replicationFactor()).isEqualTo((short) 3);
            assertThat(topic.configs()).containsEntry("min.insync.replicas", "2");
        }
    }

    @Test
    void auditTimelineIsCompactedAndDeleted() {
        assertThat(topics.auditTimeline().configs()).containsEntry("cleanup.policy", "compact,delete");
        assertThat(topics.ordersEvents().configs()).containsEntry("cleanup.policy", "delete");
    }

    @Test
    void eachConsumerHasItsOwnDeadLetterTopic() {
        assertThat(topics.reportDlt().name()).isEqualTo("orders.events.report.DLT");
        assertThat(topics.auditDlt().name()).isEqualTo("audit.timeline.audit.DLT");
        assertThat(topics.reportDlt().numPartitions()).isEqualTo(3);
    }
}
