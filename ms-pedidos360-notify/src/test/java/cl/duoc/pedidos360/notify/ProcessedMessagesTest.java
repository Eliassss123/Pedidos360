package cl.duoc.pedidos360.notify;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ProcessedMessagesTest {

    @Test
    void onlyTheFirstOccurrenceOfAnEventIdIsNew() {
        ProcessedMessages processed = new ProcessedMessages();

        assertThat(processed.markIfNew("evt-1")).isTrue();
        assertThat(processed.markIfNew("evt-1")).isFalse();
        assertThat(processed.markIfNew("evt-2")).isTrue();
    }

    @Test
    void forgottenIdsCanBeProcessedAgain() {
        ProcessedMessages processed = new ProcessedMessages();
        processed.markIfNew("evt-1");

        processed.forget("evt-1");

        assertThat(processed.markIfNew("evt-1")).isTrue();
    }
}
