package com.ait.examen.api.got.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateOrderRequest(
        @Schema(example = "Ciudad de México")
        @NotBlank @Size(max = 200)
        String origin,

        @Schema(example = "Puebla")
        @NotBlank @Size(max = 200)
        String destination) {
}
