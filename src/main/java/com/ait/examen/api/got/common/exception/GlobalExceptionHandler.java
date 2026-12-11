package com.ait.examen.api.got.common.exception;

import com.ait.examen.api.got.common.logging.CorrelationIdFilter;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.mapping.PropertyReferenceException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.Nullable;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.Instant;
import java.util.List;

/**
 * Traduce cualquier error a RFC 7807 (application/problem+json) con:
 * {@code code} (catálogo {@link ErrorCode}), {@code traceId} (el mismo de los logs),
 * {@code timestamp} y, en validaciones, {@code errors} por campo.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(ApiException.class)
    ResponseEntity<Object> handleApi(ApiException ex, WebRequest request) {
        ErrorCode code = ex.getErrorCode();
        return build(ex, code.status(), code.name(), ex.getMessage(), request);
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ResponseEntity<Object> handleOptimisticLock(ObjectOptimisticLockingFailureException ex, WebRequest request) {
        return build(ex, HttpStatus.CONFLICT, ErrorCode.CONCURRENT_MODIFICATION.name(),
                "El recurso fue modificado por otra petición; vuelve a consultarlo e intenta de nuevo", request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<Object> handleDataIntegrity(DataIntegrityViolationException ex, WebRequest request) {
        return build(ex, HttpStatus.CONFLICT, "DATA_INTEGRITY_VIOLATION",
                "La operación viola una restricción de datos (p. ej. un valor único duplicado)", request);
    }

    @ExceptionHandler(PropertyReferenceException.class)
    ResponseEntity<Object> handlePropertyReference(PropertyReferenceException ex, WebRequest request) {
        return build(ex, HttpStatus.BAD_REQUEST, "INVALID_SORT_PROPERTY",
                "No se puede ordenar por '" + ex.getPropertyName() + "'", request);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> handleUnexpected(Exception ex, WebRequest request) {
        return build(ex, HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "Error inesperado; reporta el traceId a soporte", request);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
                                                                  HttpHeaders headers, HttpStatusCode status,
                                                                  WebRequest request) {
        ProblemDetail problem = ex.getBody();
        problem.setDetail("La petición tiene campos inválidos");
        problem.setProperty("code", "VALIDATION_ERROR");
        List<FieldViolation> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldViolation(error.getField(), error.getDefaultMessage()))
                .toList();
        problem.setProperty("errors", errors);
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    /** Punto único por el que pasan todas las respuestas de error: agrega metadatos y registra el log. */
    @Override
    protected ResponseEntity<Object> createResponseEntity(@Nullable Object body, HttpHeaders headers,
                                                          HttpStatusCode statusCode, WebRequest request) {
        if (body instanceof ProblemDetail problem) {
            if (problem.getProperties() == null || !problem.getProperties().containsKey("code")) {
                problem.setProperty("code", HttpStatus.valueOf(statusCode.value()).name());
            }
            problem.setProperty("traceId", MDC.get(CorrelationIdFilter.MDC_KEY));
            problem.setProperty("timestamp", Instant.now());
        }
        return super.createResponseEntity(body, headers, statusCode, request);
    }

    private ResponseEntity<Object> build(Exception ex, HttpStatus status, String code, String detail,
                                         WebRequest request) {
        logError(ex, status, code);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty("code", code);
        return handleExceptionInternal(ex, problem, new HttpHeaders(), status, request);
    }

    private static void logError(Exception ex, HttpStatus status, String code) {
        if (status.is5xxServerError()) {
            log.atError().setCause(ex).addKeyValue("code", code).addKeyValue("status", status.value())
                    .log("Error no controlado: {}", ex.getMessage());
        } else {
            log.atWarn().addKeyValue("code", code).addKeyValue("status", status.value())
                    .log("Petición rechazada: {}", ex.getMessage());
        }
    }

    /** Error de validación de un campo del cuerpo de la petición. */
    public record FieldViolation(String field, String message) {
    }
}
