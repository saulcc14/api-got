package com.ait.examen.api.got.order.service;

import com.ait.examen.api.got.common.dto.PageResponse;
import com.ait.examen.api.got.order.dto.CreateOrderRequest;
import com.ait.examen.api.got.order.dto.OrderFilter;
import com.ait.examen.api.got.order.dto.OrderResponse;
import com.ait.examen.api.got.order.entity.OrderStatus;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface IOrderService {

    OrderResponse create(CreateOrderRequest request);

    OrderResponse findById(UUID id);

    PageResponse<OrderResponse> search(OrderFilter filter, Pageable pageable);

    OrderResponse changeStatus(UUID id, OrderStatus target);
}
