package com.ait.examen.api.got.security.service;

import com.ait.examen.api.got.security.dto.TokenRequest;
import com.ait.examen.api.got.security.dto.TokenResponse;

public interface IAuthService {

    TokenResponse issueToken(TokenRequest request);
}
