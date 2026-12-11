package com.ait.examen.api.got.assignment.storage;

import com.ait.examen.api.got.assignment.entity.FileKind;
import com.ait.examen.api.got.common.exception.ApiException;
import com.ait.examen.api.got.common.exception.ErrorCode;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

/** Guarda los adjuntos en disco bajo {@code app.storage.base-path}/{orderId}/{uuid}.{ext}. */
@Component
@EnableConfigurationProperties(StorageProperties.class)
public class LocalFileStorage implements IFileStorage {

    private final Path baseDir;

    public LocalFileStorage(StorageProperties properties) {
        this.baseDir = properties.basePath().toAbsolutePath().normalize();
    }

    @Override
    public String store(UUID orderId, FileKind kind, byte[] content) {
        String key = orderId + "/" + UUID.randomUUID() + "." + kind.extension();
        Path target = resolve(key);
        try {
            Files.createDirectories(target.getParent());
            Files.write(target, content, StandardOpenOption.CREATE_NEW);
            return key;
        } catch (IOException e) {
            throw new ApiException(ErrorCode.FILE_STORAGE_ERROR, "No se pudo guardar el archivo", e);
        }
    }

    @Override
    public Resource load(String key) {
        Path path = resolve(key);
        if (!Files.isRegularFile(path)) {
            throw notFound(key);
        }
        return new FileSystemResource(path);
    }

    @Override
    public void delete(String key) {
        try {
            Files.deleteIfExists(resolve(key));
        } catch (IOException e) {
            throw new ApiException(ErrorCode.FILE_STORAGE_ERROR, "No se pudo borrar el archivo", e);
        }
    }

    /** Resuelve la clave dentro del directorio base; una clave que intente salir de él no existe. */
    private Path resolve(String key) {
        Path path = baseDir.resolve(key).normalize();
        if (!path.startsWith(baseDir)) {
            throw notFound(key);
        }
        return path;
    }

    private static ApiException notFound(String key) {
        return new ApiException(ErrorCode.FILE_NOT_FOUND, "No existe el archivo " + key);
    }
}
