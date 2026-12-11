package cl.duoc.pedidos360.orders.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class OrderStatusTest {

    @Test
    void followsTheHappyPath() {
        assertThat(OrderStatus.CREADO.canTransitionTo(OrderStatus.ACEPTADO)).isTrue();
        assertThat(OrderStatus.ACEPTADO.canTransitionTo(OrderStatus.EN_PREPARACION)).isTrue();
        assertThat(OrderStatus.EN_PREPARACION.canTransitionTo(OrderStatus.DESPACHADO)).isTrue();
        assertThat(OrderStatus.DESPACHADO.canTransitionTo(OrderStatus.ENTREGADO)).isTrue();
    }

    @Test
    void cannotDispatchWithoutAccepting() {
        assertThat(OrderStatus.CREADO.canTransitionTo(OrderStatus.DESPACHADO)).isFalse();
        assertThat(OrderStatus.CREADO.canTransitionTo(OrderStatus.EN_PREPARACION)).isFalse();
    }

    @Test
    void finalStatesHaveNoTransitions() {
        assertThat(OrderStatus.ENTREGADO.next()).isEmpty();
        assertThat(OrderStatus.CANCELADO.next()).isEmpty();
    }

    @Test
    void cannotCancelOnceDispatched() {
        assertThat(OrderStatus.DESPACHADO.canTransitionTo(OrderStatus.CANCELADO)).isFalse();
    }

    @Test
    void parseAcceptsAccentsAndLowerCase() {
        assertThat(OrderStatus.parse("EN_PREPARACIÓN")).isEqualTo(OrderStatus.EN_PREPARACION);
        assertThat(OrderStatus.parse("aceptado")).isEqualTo(OrderStatus.ACEPTADO);
        assertThatThrownBy(() -> OrderStatus.parse("INVENTADO"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void mapsEveryStatusToItsKafkaEventType() {
        assertThat(OrderStatus.CREADO.eventType()).isEqualTo("OrderCreated");
        assertThat(OrderStatus.CANCELADO.eventType()).isEqualTo("OrderCancelled");
    }
}
