package com.ait.examen.api.got.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Catálogo único de errores de negocio: cada código decide aquí su estado HTTP.
 */
public enum ErrorCode {

    ORDER_NOT_FOUND(HttpStatus.NOT_FOUND),
    DRIVER_NOT_FOUND(HttpStatus.NOT_FOUND),
    FILE_NOT_FOUND(HttpStatus.NOT_FOUND),

    INVALID_STATUS_TRANSITION(HttpStatus.CONFLICT),
    DRIVER_REQUIRED(HttpStatus.CONFLICT),
    ORDER_NOT_ASSIGNABLE(HttpStatus.CONFLICT),
    DRIVER_INACTIVE(HttpStatus.CONFLICT),
    ASSIGNMENT_REQUIRED(HttpStatus.CONFLICT),
    DUPLICATE_LICENSE(HttpStatus.CONFLICT),
    CONCURRENT_MODIFICATION(HttpStatus.CONFLICT),

    INVALID_DATE_RANGE(HttpStatus.BAD_REQUEST),
    EMPTY_FILE(HttpStatus.BAD_REQUEST),
    UNSUPPORTED_FILE_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE),
    FILE_STORAGE_ERROR(HttpStatus.INTERNAL_SERVER_ERROR),

    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED);

    private final HttpStatus status;

    ErrorCode(HttpStatus status) {
        this.status = status;
    }

    public HttpStatus status() {
        return status;
    }
}
