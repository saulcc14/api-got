package com.ait.examen.api.got.order.repository;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OrderSpecificationsTest {

    @Test
    void escapaLosComodinesDeLikeParaBuscarTextoLiteral() {
        assertThat(OrderSpecifications.escapeLike("100%_real\\")).isEqualTo("100\\%\\_real\\\\");
        assertThat(OrderSpecifications.escapeLike("puebla")).isEqualTo("puebla");
    }
}
