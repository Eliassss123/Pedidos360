package cl.duoc.pedidos360.rabbitadmin.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ExchangeRequest(
        @NotBlank @Size(max = 200) @Pattern(regexp = "[A-Za-z0-9._-]+", message = "solo letras, números, . _ -") String name,
        @NotBlank @Pattern(regexp = "direct|topic|fanout|headers", message = "direct, topic, fanout o headers") String type,
        Boolean durable,
        Boolean autoDelete
) {
}
