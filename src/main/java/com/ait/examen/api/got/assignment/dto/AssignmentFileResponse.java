package com.ait.examen.api.got.assignment.dto;

import com.ait.examen.api.got.assignment.entity.FileCategory;

import java.time.Instant;
import java.util.UUID;

public record AssignmentFileResponse(
        UUID id,
        FileCategory category,
        String contentType,
        String originalFilename,
        long sizeBytes,
        Instant createdAt) {
}
