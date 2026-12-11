package com.ait.examen.api.got.assignment.mapper;

import com.ait.examen.api.got.assignment.dto.AssignmentFileResponse;
import com.ait.examen.api.got.assignment.dto.AssignmentResponse;
import com.ait.examen.api.got.assignment.entity.AssignmentFile;
import com.ait.examen.api.got.driver.mapper.DriverMapper;
import com.ait.examen.api.got.order.entity.TransportOrder;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(uses = DriverMapper.class, injectionStrategy = InjectionStrategy.CONSTRUCTOR)
public interface AssignmentMapper {

    @Mapping(target = "orderId", source = "order.id")
    @Mapping(target = "orderStatus", source = "order.status")
    @Mapping(target = "driver", source = "order.driver")
    @Mapping(target = "assignedAt", source = "order.assignedAt")
    @Mapping(target = "files", source = "files")
    AssignmentResponse toResponse(TransportOrder order, List<AssignmentFile> files);

    AssignmentFileResponse toFileResponse(AssignmentFile file);
}
