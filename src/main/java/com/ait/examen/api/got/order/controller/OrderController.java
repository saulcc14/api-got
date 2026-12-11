package com.ait.examen.api.got.order.controller;

import com.ait.examen.api.got.common.dto.PageResponse;
import com.ait.examen.api.got.order.dto.ChangeOrderStatusRequest;
import com.ait.examen.api.got.order.dto.CreateOrderRequest;
import com.ait.examen.api.got.order.dto.OrderFilter;
import com.ait.examen.api.got.order.dto.OrderResponse;
import com.ait.examen.api.got.order.service.IOrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/orders")
@Tag(name = "Órdenes")
public class OrderController {

    private final IOrderService orderService;

    @PostMapping
    @Operation(summary = "Crear una orden (nace en CREATED)")
    public ResponseEntity<OrderResponse> create(@Valid @RequestBody CreateOrderRequest request) {
        OrderResponse created = orderService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar una orden por ID")
    public OrderResponse findById(@PathVariable UUID id) {
        return orderService.findById(id);
    }

    @GetMapping
    @Operation(summary = "Listar órdenes con filtros por estado, fecha de creación, origen o destino")
    public PageResponse<OrderResponse> search(
            @ParameterObject OrderFilter filter,
            @ParameterObject @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return orderService.search(filter, pageable);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Cambiar el estado de una orden validando el flujo")
    public OrderResponse changeStatus(@PathVariable UUID id, @Valid @RequestBody ChangeOrderStatusRequest request) {
        return orderService.changeStatus(id, request.status());
    }
}
