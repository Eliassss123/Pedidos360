package cl.duoc.pedidos360.rabbitadmin.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Lectura (listados) vía la API HTTP del plugin de management; las escrituras se hacen por AMQP. */
@Component
public class RabbitManagementClient {
    private final RestClient rest;

    public RabbitManagementClient(@Value("${pedidos360.rabbit.management-url}") String url,
                                  @Value("${spring.rabbitmq.username}") String user,
                                  @Value("${spring.rabbitmq.password}") String password) {
        this.rest = RestClient.builder().baseUrl(url)
                .defaultHeaders(h -> h.setBasicAuth(user, password)).build();
    }

    public List<Map<String, Object>> get(String path, List<String> fields) {
        List<Map<String, Object>> all = rest.get().uri(path).retrieve()
                .body(new ParameterizedTypeReference<List<Map<String, Object>>>() { });
        if (all == null) {
            return List.of();
        }
        return all.stream().map(row -> {
            Map<String, Object> filtered = new LinkedHashMap<>();
            fields.forEach(f -> {
                if (row.containsKey(f)) {
                    filtered.put(f, row.get(f));
                }
            });
            return filtered;
        }).toList();
    }
}
