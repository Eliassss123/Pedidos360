package cl.duoc.pedidos360.rabbitadmin.api;

import jakarta.validation.constraints.NotBlank;

public record BindingRequest(@NotBlank String exchange, @NotBlank String queue, String routingKey) {
}
