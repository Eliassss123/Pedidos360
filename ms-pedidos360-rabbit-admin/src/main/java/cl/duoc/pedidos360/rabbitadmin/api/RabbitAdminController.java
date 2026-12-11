package cl.duoc.pedidos360.rabbitadmin.api;

import cl.duoc.pedidos360.rabbitadmin.service.RabbitAdminService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClientException;

@RestController
@RequestMapping("/api/admin/rabbit")
@PreAuthorize("hasRole('Admin')")
public class RabbitAdminController {
    private final RabbitAdminService service;

    public RabbitAdminController(RabbitAdminService service) {
        this.service = service;
    }

    // ---- colas ----

    @GetMapping("/queues")
    public List<Map<String, Object>> queues() {
        return service.listQueues();
    }

    @GetMapping("/queues/{name}")
    public Map<String, Object> queue(@PathVariable String name) {
        return service.queueInfo(name);
    }

    @PostMapping("/queues")
    public ResponseEntity<Map<String, String>> createQueue(@Valid @RequestBody QueueRequest request) {
        String name = service.createQueue(request);
        return ResponseEntity.created(URI.create("/api/admin/rabbit/queues/" + name))
                .body(Map.of("message", "Cola declarada", "name", name));
    }

    @DeleteMapping("/queues/{name}")
    public ResponseEntity<Void> deleteQueue(@PathVariable String name) {
        service.deleteQueue(name);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/queues/{name}/purge")
    public Map<String, Object> purgeQueue(@PathVariable String name) {
        return Map.of("queue", name, "purged", service.purgeQueue(name));
    }

    // ---- exchanges ----

    @GetMapping("/exchanges")
    public List<Map<String, Object>> exchanges() {
        return service.listExchanges();
    }

    @PostMapping("/exchanges")
    public ResponseEntity<Map<String, String>> createExchange(@Valid @RequestBody ExchangeRequest request) {
        service.createExchange(request);
        return ResponseEntity.created(URI.create("/api/admin/rabbit/exchanges/" + request.name()))
                .body(Map.of("message", "Exchange declarado", "name", request.name(), "type", request.type()));
    }

    @DeleteMapping("/exchanges/{name}")
    public ResponseEntity<Void> deleteExchange(@PathVariable String name) {
        service.deleteExchange(name);
        return ResponseEntity.noContent().build();
    }

    // ---- bindings ----

    @GetMapping("/bindings")
    public List<Map<String, Object>> bindings() {
        return service.listBindings();
    }

    @PostMapping("/bindings")
    public ResponseEntity<Map<String, String>> createBinding(@Valid @RequestBody BindingRequest request) {
        service.createBinding(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("message", "Binding declarado"));
    }

    @DeleteMapping("/bindings")
    public ResponseEntity<Void> deleteBinding(@Valid @RequestBody BindingRequest request) {
        service.deleteBinding(request);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(RestClientException.class)
    ProblemDetail managementUnavailable(RestClientException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY,
                "No se pudo consultar la API de management de RabbitMQ: " + ex.getMessage());
    }
}
