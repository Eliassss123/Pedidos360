package cl.duoc.pedidos360.rabbitadmin.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Cola nueva; con {@code deadLetterExchange} queda enlazada a su DLQ (x-dead-letter-exchange / routing key). */
public record QueueRequest(
        @NotBlank @Size(max = 200) @Pattern(regexp = "[A-Za-z0-9._-]+", message = "solo letras, números, . _ -") String name,
        Boolean durable,
        Boolean autoDelete,
        String deadLetterExchange,
        String deadLetterRoutingKey,
        Long messageTtlMs
) {
}
