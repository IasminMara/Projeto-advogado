package com.projetoadvogado.iam.controller;

import com.projetoadvogado.iam.dto.AuthDtos.AuthResponse;
import com.projetoadvogado.iam.dto.AuthDtos.LoginRequest;
import com.projetoadvogado.iam.dto.AuthDtos.MeResponse;
import com.projetoadvogado.iam.dto.AuthDtos.RegisterEscritorioRequest;
import com.projetoadvogado.iam.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticacao & Onboarding", description = "Cadastro de escritorios (tenants), login JWT e perfil autenticado")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cadastrar novo escritorio e socio administrador")
    public AuthResponse register(@Valid @RequestBody RegisterEscritorioRequest request) {
        return authService.registerEscritorio(request);
    }

    @PostMapping("/login")
    @Operation(summary = "Autenticar usuario e obter token JWT")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    @Operation(summary = "Consultar dados do usuario autenticado, escritorio e permissoes")
    public MeResponse me() {
        return authService.me();
    }
}
