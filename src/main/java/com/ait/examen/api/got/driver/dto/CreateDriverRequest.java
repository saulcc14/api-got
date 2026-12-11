package com.ait.examen.api.got.driver.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateDriverRequest(
        @Schema(example = "Ana López")
        @NotBlank @Size(max = 150)
        String name,

        @Schema(example = "LIC-CDMX-0001")
        @NotBlank @Size(max = 50)
        @Pattern(regexp = "^\\s*[A-Za-z0-9-]+\\s*$", message = "solo admite letras, números y guiones")
        String licenseNumber,

        @Schema(description = "Si se omite, el conductor se crea activo", example = "true")
        Boolean active) {
}
