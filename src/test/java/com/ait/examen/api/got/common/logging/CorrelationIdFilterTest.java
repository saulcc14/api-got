package com.ait.examen.api.got.common.logging;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CorrelationIdFilterTest {

    @Test
    void respetaUnIdEntranteValido() {
        assertThat(CorrelationIdFilter.resolveTraceId("abc-12345-XYZ")).isEqualTo("abc-12345-XYZ");
    }

    @Test
    void generaUnIdNuevoSiFaltaOEsInseguro() {
        assertThat(CorrelationIdFilter.resolveTraceId(null)).hasSize(36);
        assertThat(CorrelationIdFilter.resolveTraceId("corto")).hasSize(36);
        assertThat(CorrelationIdFilter.resolveTraceId("id-valido\nlinea-falsa-en-log")).hasSize(36);
    }
}
