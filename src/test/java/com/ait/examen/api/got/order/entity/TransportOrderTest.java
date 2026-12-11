package com.ait.examen.api.got.order.entity;

import com.ait.examen.api.got.common.exception.ApiException;
import com.ait.examen.api.got.common.exception.ErrorCode;
import com.ait.examen.api.got.driver.entity.Driver;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TransportOrderTest {

    private static final Instant NOW = Instant.parse("2026-01-15T10:00:00Z");

    private final Driver activeDriver = Driver.create("Ana López", "LIC-001", true);
    private final Driver inactiveDriver = Driver.create("Luis Pérez", "LIC-002", false);

    @Test
    void unaOrdenNuevaNaceEnCreatedSinConductor() {
        TransportOrder order = TransportOrder.create("CDMX", "Puebla");

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CREATED);
        assertThat(order.getOrigin()).isEqualTo("CDMX");
        assertThat(order.getDestination()).isEqualTo("Puebla");
        assertThat(order.getDriver()).isNull();
        assertThat(order.getAssignedAt()).isNull();
    }

    @Test
    void asignaUnConductorActivoAUnaOrdenCreated() {
        TransportOrder order = TransportOrder.create("CDMX", "Puebla");

        order.assignDriver(activeDriver, NOW);

        assertThat(order.getDriver()).isSameAs(activeDriver);
        assertThat(order.getAssignedAt()).isEqualTo(NOW);
    }

    @Test
    void reasignarElMismoConductorNoCambiaLaAsignacion() {
        TransportOrder order = TransportOrder.create("CDMX", "Puebla");
        order.assignDriver(activeDriver, NOW);

        order.assignDriver(activeDriver, NOW.plusSeconds(300));

        assertThat(order.getAssignedAt()).isEqualTo(NOW);
    }

    @Test
    void permiteCambiarDeConductorMientrasLaOrdenSigaEnCreated() {
        TransportOrder order = TransportOrder.create("CDMX", "Puebla");
        Driver otherDriver = Driver.create("Eva Ruiz", "LIC-003", true);
        order.assignDriver(activeDriver, NOW);

        order.assignDriver(otherDriver, NOW.plusSeconds(300));

        assertThat(order.getDriver()).isSameAs(otherDriver);
        assertThat(order.getAssignedAt()).isEqualTo(NOW.plusSeconds(300));
    }

    @Test
    void rechazaAsignarUnConductorInactivo() {
        TransportOrder order = TransportOrder.create("CDMX", "Puebla");

        assertThatThrownBy(() -> order.assignDriver(inactiveDriver, NOW))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.DRIVER_INACTIVE);
        assertThat(order.getDriver()).isNull();
    }

    @Test
    void rechazaAsignarSiLaOrdenNoEstaEnCreated() {
        TransportOrder order = TransportOrder.create("CDMX", "Puebla");
        order.changeStatus(OrderStatus.CANCELLED);

        assertThatThrownBy(() -> order.assignDriver(activeDriver, NOW))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.ORDER_NOT_ASSIGNABLE);
    }

    @Test
    void cambiaDeEstadoSiguiendoElFlujoValido() {
        TransportOrder order = TransportOrder.create("CDMX", "Puebla");
        order.assignDriver(activeDriver, NOW);

        order.changeStatus(OrderStatus.IN_TRANSIT);
        order.changeStatus(OrderStatus.DELIVERED);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.DELIVERED);
    }

    @Test
    void rechazaUnaTransicionInvalida() {
        TransportOrder order = TransportOrder.create("CDMX", "Puebla");

        assertThatThrownBy(() -> order.changeStatus(OrderStatus.DELIVERED))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.INVALID_STATUS_TRANSITION);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CREATED);
    }

    @Test
    void noPasaAInTransitSinConductorAsignado() {
        TransportOrder order = TransportOrder.create("CDMX", "Puebla");

        assertThatThrownBy(() -> order.changeStatus(OrderStatus.IN_TRANSIT))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.DRIVER_REQUIRED);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CREATED);
    }

    @Test
    void exigeAsignacionParaAdjuntarArchivos() {
        TransportOrder order = TransportOrder.create("CDMX", "Puebla");

        assertThatThrownBy(order::requireAssignment)
                .isInstanceOf(ApiException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.ASSIGNMENT_REQUIRED);

        order.assignDriver(activeDriver, NOW);
        order.requireAssignment();
    }
}
