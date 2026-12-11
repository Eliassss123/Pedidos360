package cl.duoc.pedidos360.kafkaadmin.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Map;
import java.util.Set;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.ListTopicsOptions;
import org.apache.kafka.clients.admin.ListTopicsResult;
import org.apache.kafka.common.KafkaFuture;
import org.junit.jupiter.api.Test;

class KafkaAdminServiceTest {
    @Test
    void listsTopicsInStableOrderUsingAdminClient() {
        AdminClient client = mock(AdminClient.class);
        ListTopicsResult topics = mock(ListTopicsResult.class);
        when(client.listTopics(any(ListTopicsOptions.class))).thenReturn(topics);
        when(topics.names()).thenReturn(KafkaFuture.completedFuture(
                Set.of("orders.events", "audit.timeline")));

        assertEquals(
                java.util.List.of("audit.timeline", "orders.events"),
                new KafkaAdminService(client).listTopics());
    }

    @Test
    void onlyAllowsChangingTheManagedTopicConfigs() {
        KafkaAdminService service = new KafkaAdminService(mock(AdminClient.class));

        assertThrows(IllegalArgumentException.class,
                () -> service.updateTopicConfig("orders.events", Map.of("segment.bytes", "1")));
        assertThrows(IllegalArgumentException.class,
                () -> service.updateTopicConfig("orders.events", Map.of()));
    }
}
