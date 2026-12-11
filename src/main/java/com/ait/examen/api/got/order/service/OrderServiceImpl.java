package com.ait.examen.api.got.order.service;

import com.ait.examen.api.got.common.dto.PageResponse;
import com.ait.examen.api.got.common.exception.ApiException;
import com.ait.examen.api.got.common.exception.ErrorCode;
import com.ait.examen.api.got.order.dto.CreateOrderRequest;
import com.ait.examen.api.got.order.dto.OrderFilter;
import com.ait.examen.api.got.order.dto.OrderResponse;
import com.ait.examen.api.got.order.entity.OrderStatus;
import com.ait.examen.api.got.order.entity.TransportOrder;
import com.ait.examen.api.got.order.mapper.OrderMapper;
import com.ait.examen.api.got.order.repository.IOrderRepository;
import com.ait.examen.api.got.order.repository.OrderSpecifications;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements IOrderService {

    private final IOrderRepository orderRepository;
    private final OrderMapper orderMapper;

    @Override
    @Transactional
    public OrderResponse create(CreateOrderRequest request) {
        TransportOrder order = orderRepository.save(
                TransportOrder.create(request.origin().strip(), request.destination().strip()));
        log.atInfo().addKeyValue("orderId", order.getId()).log("Orden creada");
        return orderMapper.toResponse(order);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse findById(UUID id) {
        return orderMapper.toResponse(getOrder(id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> search(OrderFilter filter, Pageable pageable) {
        if (filter.hasInvertedRange()) {
            throw new ApiException(ErrorCode.INVALID_DATE_RANGE, "createdFrom no puede ser posterior a createdTo");
        }
        return PageResponse.from(orderRepository.findAll(OrderSpecifications.matching(filter), pageable),
                orderMapper::toResponse);
    }

    @Override
    @Transactional
    public OrderResponse changeStatus(UUID id, OrderStatus target) {
        TransportOrder order = getOrder(id);
        OrderStatus previous = order.getStatus();
        order.changeStatus(target);
        // saveAndFlush: detecta conflictos de versión aquí y devuelve updatedAt ya actualizado
        TransportOrder saved = orderRepository.saveAndFlush(order);
        log.atInfo()
                .addKeyValue("orderId", id)
                .addKeyValue("from", previous)
                .addKeyValue("to", target)
                .log("Estado de orden actualizado");
        return orderMapper.toResponse(saved);
    }

    private TransportOrder getOrder(UUID id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ApiException(ErrorCode.ORDER_NOT_FOUND, "No existe la orden " + id));
    }
}
