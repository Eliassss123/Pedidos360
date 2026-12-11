package cl.duoc.pedidos360.kafkaadmin.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.Map;

public record CreateTopicRequest(
        @NotBlank @Pattern(regexp = "[a-zA-Z0-9._-]+") String name,
        @Min(1) @Max(32767) int partitions,
        @Min(1) @Max(32767) short replicationFactor,
        @NotNull Map<String, String> configs) {
}
