package cl.duoc.pedidos360.kafkaadmin.api;

import jakarta.validation.constraints.Min;

public record PartitionsRequest(@Min(1) int totalPartitions) {
}
