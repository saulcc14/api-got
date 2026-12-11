package com.ait.examen.api.got.security;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/** Configuración de seguridad; se valida al arrancar para fallar pronto si falta algo. */
@Validated
@ConfigurationProperties(prefix = "app.security")
public record SecurityProperties(@Valid @NotNull Jwt jwt, @Valid @NotNull ApiUser user) {

    /** @param secret clave HMAC-SHA256, mínimo 32 caracteres (256 bits). */
    public record Jwt(@NotBlank @Size(min = 32) String secret, @NotNull Duration expiration) {
    }

    /** Usuario que puede solicitar tokens. */
    public record ApiUser(@NotBlank String name, @NotBlank String password) {
    }
}
