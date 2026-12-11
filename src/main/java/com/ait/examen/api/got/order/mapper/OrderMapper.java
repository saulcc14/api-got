package com.ait.examen.api.got.order.mapper;

import com.ait.examen.api.got.order.dto.OrderResponse;
import com.ait.examen.api.got.order.entity.TransportOrder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface OrderMapper {

    @Mapping(target = "driverId", source = "driver.id")
    OrderResponse toResponse(TransportOrder order);
}
