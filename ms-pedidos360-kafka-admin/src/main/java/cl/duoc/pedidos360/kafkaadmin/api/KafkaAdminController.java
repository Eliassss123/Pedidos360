package cl.duoc.pedidos360.kafkaadmin.api;

import cl.duoc.pedidos360.kafkaadmin.service.KafkaAdminService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/kafka")
@PreAuthorize("hasRole('Admin')")
public class KafkaAdminController {
    private final KafkaAdminService adminService;

    public KafkaAdminController(KafkaAdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/topics")
    public List<String> listTopics() {
        return adminService.listTopics();
    }

    @GetMapping("/topics/{name}")
    public Map<String, Object> describeTopic(@PathVariable String name) {
        return adminService.describeTopic(name);
    }

    @PostMapping("/topics")
    public ResponseEntity<Map<String, String>> createTopic(
            @Valid @RequestBody CreateTopicRequest request) {
        adminService.createTopic(
                request.name(), request.partitions(), request.replicationFactor(), request.configs());
        return ResponseEntity.created(URI.create("/api/admin/kafka/topics/" + request.name()))
                .body(Map.of("message", "Tópico Kafka creado", "name", request.name()));
    }

    @PatchMapping("/topics/{name}/config")
    public ResponseEntity<Void> updateTopicConfig(
            @PathVariable String name,
            @Valid @RequestBody TopicConfigRequest request) {
        adminService.updateTopicConfig(name, request.configs());
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/topics/{name}/partitions")
    public ResponseEntity<Void> increasePartitions(
            @PathVariable String name,
            @Valid @RequestBody PartitionsRequest request) {
        adminService.increasePartitions(name, request.totalPartitions());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/topics/{name}")
    public ResponseEntity<Void> deleteTopic(@PathVariable String name) {
        adminService.deleteTopic(name);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/consumer-groups")
    public List<Map<String, Object>> listConsumerGroups() {
        return adminService.listConsumerGroups();
    }

    @GetMapping("/consumer-groups/{id}")
    public Map<String, Object> describeConsumerGroup(@PathVariable String id) {
        return adminService.describeConsumerGroup(id);
    }

    @GetMapping("/cluster")
    public Map<String, Object> describeCluster() {
        return adminService.describeCluster();
    }
}
