package com.ait.examen.api.got.order.entity;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class OrderStatusTest {

    @ParameterizedTest(name = "{0} -> {1} permitido = {2}")
    @CsvSource({
            "CREATED,    IN_TRANSIT, true",
            "CREATED,    CANCELLED,  true",
            "CREATED,    DELIVERED,  false",
            "CREATED,    CREATED,    false",
            "IN_TRANSIT, DELIVERED,  true",
            "IN_TRANSIT, CANCELLED,  true",
            "IN_TRANSIT, CREATED,    false",
            "IN_TRANSIT, IN_TRANSIT, false",
            "DELIVERED,  CREATED,    false",
            "DELIVERED,  IN_TRANSIT, false",
            "DELIVERED,  CANCELLED,  false",
            "CANCELLED,  CREATED,    false",
            "CANCELLED,  IN_TRANSIT, false",
            "CANCELLED,  DELIVERED,  false"
    })
    void validaElFlujoDeEstados(OrderStatus from, OrderStatus to, boolean allowed) {
        assertThat(from.canTransitionTo(to)).isEqualTo(allowed);
    }
}
