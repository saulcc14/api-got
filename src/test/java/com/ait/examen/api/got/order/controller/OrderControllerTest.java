package com.ait.examen.api.got.order.controller;

import com.ait.examen.api.got.common.exception.ApiException;
import com.ait.examen.api.got.common.exception.ErrorCode;
import com.ait.examen.api.got.order.dto.OrderResponse;
import com.ait.examen.api.got.order.entity.OrderStatus;
import com.ait.examen.api.got.order.service.IOrderService;
import com.ait.examen.api.got.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
@Import(SecurityConfig.class)
@ActiveProfiles("test")
class OrderControllerTest {

    private static final UUID ORDER_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final Instant NOW = Instant.parse("2026-04-01T08:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private IOrderService orderService;

    private static OrderResponse order(OrderStatus status) {
        return new OrderResponse(ORDER_ID, status, "CDMX", "Puebla", null, null, NOW, NOW);
    }

    @Test
    void exigeToken() throws Exception {
        mockMvc.perform(get("/api/v1/orders/{id}", ORDER_ID))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(orderService);
    }

    @Test
    void creaUnaOrdenYDevuelveLocation() throws Exception {
        when(orderService.create(any())).thenReturn(order(OrderStatus.CREATED));

        mockMvc.perform(post("/api/v1/orders").with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"origin\":\"CDMX\",\"destination\":\"Puebla\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/v1/orders/" + ORDER_ID))
                .andExpect(header().exists("X-Request-Id"))
                .andExpect(jsonPath("$.status").value("CREATED"));
    }

    @Test
    void validaElCuerpoYDetallaLosCamposInvalidos() throws Exception {
        mockMvc.perform(post("/api/v1/orders").with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"origin\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.traceId").isNotEmpty())
                .andExpect(jsonPath("$.errors[?(@.field == 'origin')]").exists())
                .andExpect(jsonPath("$.errors[?(@.field == 'destination')]").exists());
        verifyNoInteractions(orderService);
    }

    @Test
    void traduceUnaTransicionInvalidaA409() throws Exception {
        when(orderService.changeStatus(eq(ORDER_ID), eq(OrderStatus.DELIVERED)))
                .thenThrow(new ApiException(ErrorCode.INVALID_STATUS_TRANSITION, "No se puede pasar de CREATED a DELIVERED"));

        mockMvc.perform(patch("/api/v1/orders/{id}/status", ORDER_ID).with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DELIVERED\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATUS_TRANSITION"))
                .andExpect(jsonPath("$.detail").value("No se puede pasar de CREATED a DELIVERED"));
    }

    @Test
    void rechazaUnEstadoDesconocido() throws Exception {
        mockMvc.perform(patch("/api/v1/orders/{id}/status", ORDER_ID).with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"LOST\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(orderService);
    }

    @Test
    void rechazaUnIdQueNoEsUuid() throws Exception {
        mockMvc.perform(get("/api/v1/orders/no-es-uuid").with(jwt()))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(orderService);
    }
}
