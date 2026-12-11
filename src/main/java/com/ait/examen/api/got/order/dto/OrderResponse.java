package com.ait.examen.api.got.order.dto;

import com.ait.examen.api.got.order.entity.OrderStatus;

import java.time.Instant;
import java.util.UUID;

public record OrderResponse(
        UUID id,
        OrderStatus status,
        String origin,
        String destination,
        UUID driverId,
        Instant assignedAt,
        Instant createdAt,
        Instant updatedAt) {
}
