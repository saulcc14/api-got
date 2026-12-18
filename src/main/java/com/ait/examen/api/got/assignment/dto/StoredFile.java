package com.ait.examen.api.got.assignment.dto;

import org.springframework.core.io.Resource;

public record StoredFile(Resource content, String contentType, String filename, long sizeBytes) {
}
