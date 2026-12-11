package com.ait.examen.api.got.assignment.entity;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class FileKindTest {

    static final byte[] PDF = "%PDF-1.7\n...".getBytes(StandardCharsets.US_ASCII);
    static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0};
    static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10};

    @Test
    void detectaElTipoRealPorSuFirmaYNoPorElNombre() {
        assertThat(FileKind.detect(PDF)).contains(FileKind.PDF);
        assertThat(FileKind.detect(PNG)).contains(FileKind.PNG);
        assertThat(FileKind.detect(JPEG)).contains(FileKind.JPEG);
    }

    @Test
    void noReconoceContenidoDesconocidoNiVacio() {
        assertThat(FileKind.detect("hola mundo".getBytes(StandardCharsets.UTF_8))).isEmpty();
        assertThat(FileKind.detect(new byte[0])).isEmpty();
        assertThat(FileKind.detect(new byte[]{(byte) 0x89, 'P'})).isEmpty();
    }

    @Test
    void cadaTipoPerteneceASuCategoria() {
        assertThat(FileKind.PDF.category()).isEqualTo(FileCategory.DOCUMENT);
        assertThat(FileKind.PNG.category()).isEqualTo(FileCategory.IMAGE);
        assertThat(FileKind.JPEG.category()).isEqualTo(FileCategory.IMAGE);
        assertThat(FileKind.JPEG.contentType()).isEqualTo("image/jpeg");
        assertThat(FileKind.JPEG.extension()).isEqualTo("jpg");
    }
}
