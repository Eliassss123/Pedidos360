package cl.duoc.pedidos360.notify;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Memoria acotada de eventId ya procesados: evita efectos duplicados si RabbitMQ reentrega un comando. */
@Component
public class ProcessedMessages {
    private static final int MAX_ENTRIES = 10_000;

    private final Map<String, Boolean> seen = Collections.synchronizedMap(
            new LinkedHashMap<>(16, 0.75f, false) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, Boolean> eldest) {
                    return size() > MAX_ENTRIES;
                }
            });

    /** @return true si es la primera vez que se ve este eventId. */
    public boolean markIfNew(String eventId) {
        return seen.putIfAbsent(eventId, Boolean.TRUE) == null;
    }

    /** Olvida el eventId (se usa cuando el procesamiento falló y el mensaje irá a la DLQ). */
    public void forget(String eventId) {
        seen.remove(eventId);
    }
}
