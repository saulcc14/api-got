package com.ait.examen.api.got.driver.dto;

import java.time.Instant;
import java.util.UUID;

public record DriverResponse(
        UUID id,
        String name,
        String licenseNumber,
        boolean active,
        Instant createdAt) {
}
