package com.ait.examen.api.got.security.controller;

import com.ait.examen.api.got.security.dto.TokenRequest;
import com.ait.examen.api.got.security.dto.TokenResponse;
import com.ait.examen.api.got.security.service.IAuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticación")
public class AuthController {

    private final IAuthService authService;

    @PostMapping("/token")
    @SecurityRequirements // público: no requiere token
    @Operation(summary = "Obtener un token JWT")
    public TokenResponse token(@Valid @RequestBody TokenRequest request) {
        return authService.issueToken(request);
    }
}
