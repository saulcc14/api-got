package com.ait.examen.api.got.assignment.storage;

import com.ait.examen.api.got.assignment.entity.FileKind;
import com.ait.examen.api.got.common.exception.ApiException;
import com.ait.examen.api.got.common.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LocalFileStorageTest {

    @TempDir
    Path baseDir;

    private LocalFileStorage storage;

    @BeforeEach
    void setUp() {
        storage = new LocalFileStorage(new StorageProperties(baseDir));
    }

    @Test
    void guardaYLeeElMismoContenido() throws Exception {
        UUID orderId = UUID.randomUUID();
        byte[] content = "%PDF-1.4 hola".getBytes(StandardCharsets.US_ASCII);

        String key = storage.store(orderId, FileKind.PDF, content);
        Resource resource = storage.load(key);

        assertThat(key).startsWith(orderId + "/").endsWith(".pdf");
        assertThat(resource.getContentAsByteArray()).isEqualTo(content);
    }

    @Test
    void cadaArchivoRecibeUnaClaveDistinta() {
        UUID orderId = UUID.randomUUID();
        byte[] content = {1, 2, 3};

        assertThat(storage.store(orderId, FileKind.PNG, content))
                .isNotEqualTo(storage.store(orderId, FileKind.PNG, content));
    }

    @Test
    void borrarEsIdempotente() {
        String key = storage.store(UUID.randomUUID(), FileKind.PNG, new byte[]{1});

        storage.delete(key);
        storage.delete(key);

        assertThat(Files.exists(baseDir.resolve(key))).isFalse();
    }

    @Test
    void informaSiElArchivoNoExiste() {
        assertThatThrownBy(() -> storage.load(UUID.randomUUID() + "/no-existe.pdf"))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.FILE_NOT_FOUND);
    }

    @Test
    void noPermiteSalirDelDirectorioBase() {
        assertThatThrownBy(() -> storage.load("../fuera.txt"))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.FILE_NOT_FOUND);
    }
}
