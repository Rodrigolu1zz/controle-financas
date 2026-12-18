package com.financas.auth;

import com.financas.auth.dto.AlterarSenhaRequest;
import com.financas.auth.dto.AuthResponse;
import com.financas.auth.dto.LoginRequest;
import com.financas.auth.dto.RegistroRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/registrar")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse registrar(@Valid @RequestBody RegistroRequest request) {
        return authService.registrar(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PatchMapping("/senha")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void alterarSenha(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody AlterarSenhaRequest request) {
        authService.alterarSenha(UUID.fromString(jwt.getSubject()), request);
    }

    @PatchMapping("/tutorial-concluido")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void marcarTutorialConcluido(@AuthenticationPrincipal Jwt jwt) {
        authService.marcarTutorialConcluido(UUID.fromString(jwt.getSubject()));
    }
}