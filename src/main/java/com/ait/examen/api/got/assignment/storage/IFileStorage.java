package com.ait.examen.api.got.assignment.storage;

import com.ait.examen.api.got.assignment.entity.FileKind;
import org.springframework.core.io.Resource;

import java.util.UUID;

/** Almacenamiento del contenido de los adjuntos. La implementación local se puede cambiar por S3, etc. */
public interface IFileStorage {

    /** Guarda el contenido y devuelve la clave única con la que se recupera. */
    String store(UUID orderId, FileKind kind, byte[] content);

    Resource load(String key);

    /** Borra el archivo si existe; repetir la llamada no falla. */
    void delete(String key);
}
