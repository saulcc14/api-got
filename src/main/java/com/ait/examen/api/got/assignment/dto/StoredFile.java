package com.ait.examen.api.got.assignment.dto;

import org.springframework.core.io.Resource;

/** Contenido y metadatos de un adjunto listo para descargarse. */
public record StoredFile(Resource content, String contentType, String filename, long sizeBytes) {
}
