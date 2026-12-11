package com.ait.examen.api.got.security.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record TokenRequest(
        @Schema(example = "admin") @NotBlank String username,
        @Schema(example = "admin123") @NotBlank String password) {
}
