package com.ait.examen.api.got.security.service;

import com.ait.examen.api.got.common.exception.ApiException;
import com.ait.examen.api.got.common.exception.ErrorCode;
import com.ait.examen.api.got.security.SecurityProperties;
import com.ait.examen.api.got.security.dto.TokenRequest;
import com.ait.examen.api.got.security.dto.TokenResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements IAuthService {

    static final String ISSUER = "api-got";

    private final UserDetailsService userDetailsService;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final SecurityProperties properties;
    private final Clock clock;

    @Override
    public TokenResponse issueToken(TokenRequest request) {
        UserDetails user = authenticate(request);
        Instant now = Instant.now(clock);
        Duration expiration = properties.jwt().expiration();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .subject(user.getUsername())
                .issuedAt(now)
                .expiresAt(now.plus(expiration))
                .claim("roles", user.getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority)
                        .collect(Collectors.toList()))
                .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        log.atInfo().addKeyValue("username", user.getUsername()).log("Token emitido");
        return TokenResponse.bearer(token, expiration.toSeconds());
    }

    private UserDetails authenticate(TokenRequest request) {
        try {
            UserDetails user = userDetailsService.loadUserByUsername(request.username());
            if (passwordEncoder.matches(request.password(), user.getPassword())) {
                return user;
            }
        } catch (UsernameNotFoundException ignored) {
            // mismo resultado que una contraseña incorrecta para no revelar qué usuarios existen
        }
        log.atWarn().addKeyValue("username", request.username()).log("Credenciales inválidas");
        throw new ApiException(ErrorCode.INVALID_CREDENTIALS, "Usuario o contraseña incorrectos");
    }
}
