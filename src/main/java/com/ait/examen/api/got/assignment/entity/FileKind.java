package com.ait.examen.api.got.assignment.entity;

import java.util.Arrays;
import java.util.Optional;

/**
 * Formatos de archivo aceptados. El tipo se detecta por la firma (magic bytes) del contenido,
 * nunca por el nombre ni por el Content-Type que envía el cliente.
 */
public enum FileKind {

    PDF(FileCategory.DOCUMENT, "application/pdf", "pdf", new byte[]{'%', 'P', 'D', 'F', '-'}),
    PNG(FileCategory.IMAGE, "image/png", "png",
            new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A}),
    JPEG(FileCategory.IMAGE, "image/jpeg", "jpg", new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF});

    /** Bytes suficientes para reconocer cualquier firma de esta lista. */
    public static final int SIGNATURE_LENGTH = 8;

    private final FileCategory category;
    private final String contentType;
    private final String extension;
    private final byte[] signature;

    FileKind(FileCategory category, String contentType, String extension, byte[] signature) {
        this.category = category;
        this.contentType = contentType;
        this.extension = extension;
        this.signature = signature;
    }

    public static Optional<FileKind> detect(byte[] header) {
        return Arrays.stream(values())
                .filter(kind -> kind.matches(header))
                .findFirst();
    }

    private boolean matches(byte[] header) {
        return header.length >= signature.length
                && Arrays.equals(header, 0, signature.length, signature, 0, signature.length);
    }

    public FileCategory category() {
        return category;
    }

    public String contentType() {
        return contentType;
    }

    public String extension() {
        return extension;
    }
}
