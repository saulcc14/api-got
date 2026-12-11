package com.ait.examen.api.got.order.dto;

import com.ait.examen.api.got.order.entity.OrderStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.OffsetDateTime;

/** Filtros opcionales del listado de órdenes; los que llegan nulos no se aplican. */
public record OrderFilter(
        @Schema(description = "Estado exacto")
        OrderStatus status,

        @Schema(description = "Contiene el texto (sin distinguir mayúsculas)", example = "méxico")
        String origin,

        @Schema(description = "Contiene el texto (sin distinguir mayúsculas)", example = "puebla")
        String destination,

        @Schema(description = "Creadas desde (ISO-8601, inclusive)", example = "2026-01-01T00:00:00Z")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
        OffsetDateTime createdFrom,

        @Schema(description = "Creadas hasta (ISO-8601, inclusive)", example = "2026-12-31T23:59:59Z")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
        OffsetDateTime createdTo) {

    public boolean hasInvertedRange() {
        return createdFrom != null && createdTo != null && createdFrom.isAfter(createdTo);
    }
}
