package com.ait.examen.api.got.assignment.dto;

import com.ait.examen.api.got.driver.dto.DriverResponse;
import com.ait.examen.api.got.order.entity.OrderStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AssignmentResponse(
        UUID orderId,
        OrderStatus orderStatus,
        DriverResponse driver,
        Instant assignedAt,
        List<AssignmentFileResponse> files) {
}
