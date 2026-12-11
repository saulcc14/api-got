package com.ait.examen.api.got.order.dto;

import com.ait.examen.api.got.order.entity.OrderStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record ChangeOrderStatusRequest(
        @Schema(description = "CREATED→IN_TRANSIT|CANCELLED, IN_TRANSIT→DELIVERED|CANCELLED", example = "IN_TRANSIT")
        @NotNull
        OrderStatus status) {
}
