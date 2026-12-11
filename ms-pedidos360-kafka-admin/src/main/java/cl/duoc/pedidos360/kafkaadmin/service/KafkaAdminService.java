package cl.duoc.pedidos360.kafkaadmin.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.admin.NewPartitions;
import org.apache.kafka.clients.admin.ListTopicsOptions;
import org.apache.kafka.clients.admin.OffsetSpec;
import org.apache.kafka.clients.admin.AlterConfigOp;
import org.apache.kafka.clients.admin.Config;
import org.apache.kafka.clients.admin.ConfigEntry;
import org.apache.kafka.clients.admin.ConsumerGroupListing;
import org.apache.kafka.clients.admin.ConsumerGroupDescription;
import org.apache.kafka.clients.admin.TopicDescription;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.config.ConfigResource;
import org.apache.kafka.common.config.ConfigResource.Type;
import org.apache.kafka.common.config.TopicConfig;
import org.apache.kafka.common.Node;
import org.springframework.stereotype.Service;

@Service
public class KafkaAdminService {
    private static final long TIMEOUT_SECONDS = 10;
    private static final Set<String> MANAGED_CONFIGS = Set.of(
            TopicConfig.RETENTION_MS_CONFIG,
            TopicConfig.CLEANUP_POLICY_CONFIG,
            TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG);

    private final AdminClient adminClient;

    public KafkaAdminService(AdminClient adminClient) {
        this.adminClient = adminClient;
    }

    public List<String> listTopics() {
        return await(adminClient.listTopics(new ListTopicsOptions().listInternal(false)).names())
                .stream().sorted().toList();
    }

    public Map<String, Object> describeTopic(String name) {
        TopicDescription description = await(adminClient.describeTopics(List.of(name))
                .allTopicNames()).get(name);
        ConfigResource resource = new ConfigResource(Type.TOPIC, name);
        Config config = await(adminClient.describeConfigs(List.of(resource)).all()).get(resource);
        List<Map<String, Object>> partitions = description.partitions().stream().map(partition -> {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("partition", partition.partition());
            data.put("leader", node(partition.leader()));
            data.put("replicas", partition.replicas().stream().map(Node::id).toList());
            data.put("isr", partition.isr().stream().map(Node::id).toList());
            return data;
        }).toList();
        Map<String, String> configs = new LinkedHashMap<>();
        for (ConfigEntry entry : config.entries()) {
            configs.put(entry.name(), entry.value());
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("name", description.name());
        result.put("partitions", partitions);
        result.put("configs", configs);
        return result;
    }

    public void createTopic(String name, int partitions, short replicationFactor, Map<String, String> configs) {
        NewTopic topic = new NewTopic(name, partitions, replicationFactor).configs(configs);
        await(adminClient.createTopics(List.of(topic)).all());
    }

    public void updateTopicConfig(String name, Map<String, String> configs) {
        if (configs == null || configs.isEmpty() || !MANAGED_CONFIGS.containsAll(configs.keySet())) {
            throw new IllegalArgumentException("Solo se permite modificar retention.ms, cleanup.policy y min.insync.replicas");
        }
        List<AlterConfigOp> operations = configs.entrySet().stream()
                .map(entry -> new AlterConfigOp(
                        new ConfigEntry(entry.getKey(), entry.getValue()),
                        AlterConfigOp.OpType.SET))
                .toList();
        ConfigResource resource = new ConfigResource(Type.TOPIC, name);
        await(adminClient.incrementalAlterConfigs(Map.of(resource, operations)).all());
    }

    public void increasePartitions(String name, int totalPartitions) {
        if (totalPartitions < 1) {
            throw new IllegalArgumentException("totalPartitions debe ser mayor que cero");
        }
        await(adminClient.createPartitions(Map.of(name, NewPartitions.increaseTo(totalPartitions))).all());
    }

    public void deleteTopic(String name) {
        await(adminClient.deleteTopics(List.of(name)).all());
    }

    public List<Map<String, Object>> listConsumerGroups() {
        return await(adminClient.listConsumerGroups().all()).stream()
                .sorted((first, second) -> first.groupId().compareTo(second.groupId()))
                .map(this::consumerGroupSummary)
                .toList();
    }

    public Map<String, Object> describeConsumerGroup(String groupId) {
        ConsumerGroupDescription description = await(adminClient.describeConsumerGroups(List.of(groupId))
                .describedGroups().get(groupId));
        Map<TopicPartition, org.apache.kafka.clients.consumer.OffsetAndMetadata> committed =
                await(adminClient.listConsumerGroupOffsets(groupId).partitionsToOffsetAndMetadata());
        Set<TopicPartition> partitions = new HashSet<>(committed.keySet());
        description.members().forEach(member -> partitions.addAll(member.assignment().topicPartitions()));
        Map<TopicPartition, OffsetSpec> endOffsetRequests = new LinkedHashMap<>();
        partitions.forEach(partition -> endOffsetRequests.put(partition, OffsetSpec.latest()));
        Map<TopicPartition, org.apache.kafka.clients.admin.ListOffsetsResult.ListOffsetsResultInfo> endOffsets =
                endOffsetRequests.isEmpty()
                        ? Map.of()
                        : await(adminClient.listOffsets(endOffsetRequests).all());
        List<Map<String, Object>> offsets = new ArrayList<>();
        partitions.stream().sorted(java.util.Comparator
                        .comparing(TopicPartition::topic).thenComparingInt(TopicPartition::partition))
                .forEach(partition -> {
            var offset = committed.get(partition);
            long end = endOffsets.containsKey(partition) ? endOffsets.get(partition).offset() : -1;
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("topic", partition.topic());
            item.put("partition", partition.partition());
            item.put("committedOffset", offset == null ? null : offset.offset());
            item.put("endOffset", end);
            item.put("lag", end < 0 || offset == null ? null : Math.max(0, end - offset.offset()));
            offsets.add(item);
        });
        List<Map<String, Object>> members = description.members().stream().map(member -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("memberId", member.consumerId());
            item.put("clientId", member.clientId());
            item.put("host", member.host());
            item.put("assignments", member.assignment().topicPartitions().stream()
                    .map(partition -> Map.of("topic", partition.topic(), "partition", partition.partition()))
                    .toList());
            return item;
        }).toList();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("groupId", description.groupId());
        result.put("state", description.state().toString());
        result.put("members", members);
        result.put("offsets", offsets);
        return result;
    }

    public Map<String, Object> describeCluster() {
        var cluster = adminClient.describeCluster();
        List<Map<String, Object>> brokers = await(cluster.nodes()).stream().map(KafkaAdminService::node).toList();
        Node controller = await(cluster.controller());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("clusterId", await(cluster.clusterId()));
        result.put("controller", node(controller));
        result.put("brokers", brokers);
        return result;
    }

    private Map<String, Object> consumerGroupSummary(ConsumerGroupListing group) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("groupId", group.groupId());
        result.put("state", group.state().map(Enum::name).orElse("UNKNOWN"));
        result.put("simpleConsumerGroup", group.isSimpleConsumerGroup());
        return result;
    }

    private static Map<String, Object> node(Node node) {
        if (node == null) {
            return Map.of();
        }
        return Map.of("id", node.id(), "host", node.host(), "port", node.port());
    }

    private static <T> T await(org.apache.kafka.common.KafkaFuture<T> future) {
        try {
            return future.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrumpida la operación de administración Kafka", exception);
        } catch (ExecutionException | java.util.concurrent.TimeoutException exception) {
            throw new IllegalStateException("Falló la operación de administración Kafka", exception);
        }
    }
}
