package cl.duoc.pedidos360.report.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Interpreta rangos relativos como {@code last24h}, {@code last7d} o {@code last30d}. */
public final class Range {
    private static final Pattern PATTERN = Pattern.compile("last(\\d{1,4})([hd])");

    private Range() {
    }

    public static Instant since(String range, Clock clock) {
        String value = range == null || range.isBlank() ? "last24h" : range.trim().toLowerCase();
        Matcher m = PATTERN.matcher(value);
        if (!m.matches()) {
            throw new IllegalArgumentException("Rango inválido: " + range + " (use por ejemplo last24h o last7d)");
        }
        long amount = Long.parseLong(m.group(1));
        if (amount == 0) {
            throw new IllegalArgumentException("El rango debe ser mayor que cero");
        }
        Duration duration = "h".equals(m.group(2)) ? Duration.ofHours(amount) : Duration.ofDays(amount);
        return clock.instant().minus(duration);
    }
}
