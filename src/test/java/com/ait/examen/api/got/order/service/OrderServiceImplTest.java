package com.ait.examen.api.got.order.service;

import com.ait.examen.api.got.common.dto.PageResponse;
import com.ait.examen.api.got.common.exception.ApiException;
import com.ait.examen.api.got.common.exception.ErrorCode;
import com.ait.examen.api.got.driver.entity.Driver;
import com.ait.examen.api.got.order.dto.CreateOrderRequest;
import com.ait.examen.api.got.order.dto.OrderFilter;
import com.ait.examen.api.got.order.dto.OrderResponse;
import com.ait.examen.api.got.order.entity.OrderStatus;
import com.ait.examen.api.got.order.entity.TransportOrder;
import com.ait.examen.api.got.order.mapper.OrderMapperImpl;
import com.ait.examen.api.got.order.repository.IOrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    private static final UUID ORDER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Mock
    private IOrderRepository orderRepository;

    private OrderServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new OrderServiceImpl(orderRepository, new OrderMapperImpl());
    }

    @Test
    void creaUnaOrdenEnEstadoCreated() {
        when(orderRepository.save(any(TransportOrder.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderResponse response = service.create(new CreateOrderRequest(" CDMX ", "Puebla "));

        assertThat(response.status()).isEqualTo(OrderStatus.CREATED);
        assertThat(response.origin()).isEqualTo("CDMX");
        assertThat(response.destination()).isEqualTo("Puebla");
        assertThat(response.driverId()).isNull();
    }

    @Test
    void consultaUnaOrdenExistente() {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(TransportOrder.create("A", "B")));

        OrderResponse response = service.findById(ORDER_ID);

        assertThat(response.origin()).isEqualTo("A");
    }

    @Test
    void informaCuandoLaOrdenNoExiste() {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(ORDER_ID))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.ORDER_NOT_FOUND);
    }

    @Test
    void cambiaElEstadoYPersisteElCambio() {
        TransportOrder order = TransportOrder.create("A", "B");
        order.assignDriver(Driver.create("Ana", "LIC-1", true), Instant.now());
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));
        when(orderRepository.saveAndFlush(order)).thenReturn(order);

        OrderResponse response = service.changeStatus(ORDER_ID, OrderStatus.IN_TRANSIT);

        assertThat(response.status()).isEqualTo(OrderStatus.IN_TRANSIT);
        verify(orderRepository).saveAndFlush(order);
    }

    @Test
    void noPersisteUnaTransicionInvalida() {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(TransportOrder.create("A", "B")));

        assertThatThrownBy(() -> service.changeStatus(ORDER_ID, OrderStatus.DELIVERED))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.INVALID_STATUS_TRANSITION);
        verify(orderRepository, never()).saveAndFlush(any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void buscaConFiltrosYDevuelveUnaPagina() {
        Pageable pageable = PageRequest.of(0, 20);
        OrderFilter filter = new OrderFilter(OrderStatus.CREATED, "cdmx", null, null, null);
        when(orderRepository.findAll(any(Specification.class), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(TransportOrder.create("CDMX", "Puebla")), pageable, 1));

        PageResponse<OrderResponse> page = service.search(filter, pageable);

        assertThat(page.totalElements()).isEqualTo(1);
        assertThat(page.content()).extracting(OrderResponse::origin).containsExactly("CDMX");
    }

    @Test
    void rechazaUnRangoDeFechasInvertido() {
        OffsetDateTime from = OffsetDateTime.parse("2026-02-01T00:00:00Z");
        OrderFilter filter = new OrderFilter(null, null, null, from, from.minusDays(1));

        assertThatThrownBy(() -> service.search(filter, PageRequest.of(0, 20)))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.INVALID_DATE_RANGE);
        verifyNoInteractions(orderRepository);
    }
}
