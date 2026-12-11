package cl.duoc.pedidos360.kafkaadmin.api;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.Map;

public record TopicConfigRequest(@NotEmpty @NotNull Map<String, String> configs) {
}
