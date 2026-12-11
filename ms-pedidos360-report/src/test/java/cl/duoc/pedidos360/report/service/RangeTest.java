package cl.duoc.pedidos360.report.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class RangeTest {
    final Clock clock = Clock.fixed(Instant.parse("2025-06-10T12:00:00Z"), ZoneOffset.UTC);

    @Test
    void parsesHoursAndDays() {
        assertThat(Range.since("last24h", clock)).isEqualTo(Instant.parse("2025-06-09T12:00:00Z"));
        assertThat(Range.since("last7d", clock)).isEqualTo(Instant.parse("2025-06-03T12:00:00Z"));
    }

    @Test
    void defaultsToLast24Hours() {
        assertThat(Range.since(null, clock)).isEqualTo(Instant.parse("2025-06-09T12:00:00Z"));
    }

    @Test
    void rejectsInvalidRanges() {
        assertThatThrownBy(() -> Range.since("ayer", clock)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Range.since("last0d", clock)).isInstanceOf(IllegalArgumentException.class);
    }
}
