package com.projetoadvogado.iam.controller;

import com.projetoadvogado.iam.dto.AuthDtos.AlterarSenhaRequest;
import com.projetoadvogado.iam.dto.AuthDtos.AuthResponse;
import com.projetoadvogado.iam.dto.AuthDtos.EsqueciSenhaRequest;
import com.projetoadvogado.iam.dto.AuthDtos.ExcluirMinhaContaRequest;
import com.projetoadvogado.iam.dto.AuthDtos.LoginRequest;
import com.projetoadvogado.iam.dto.AuthDtos.MeResponse;
import com.projetoadvogado.iam.dto.AuthDtos.MensagemResponse;
import com.projetoadvogado.iam.dto.AuthDtos.RedefinirSenhaRequest;
import com.projetoadvogado.iam.dto.AuthDtos.RefreshTokenRequest;
import com.projetoadvogado.iam.dto.AuthDtos.RegisterEscritorioRequest;
import com.projetoadvogado.iam.service.AuthService;
import com.projetoadvogado.iam.service.MinhaContaService;
import com.projetoadvogado.iam.service.PrivacidadeLgpdService;
import com.projetoadvogado.iam.service.SenhaService;
import com.projetoadvogado.shared.storage.RespostaArquivoUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticacao & Onboarding", description = "Cadastro de escritorios (tenants), login JWT e perfil autenticado")
public class AuthController {

    private final AuthService authService;
    private final MinhaContaService minhaContaService;
    private final PrivacidadeLgpdService privacidadeLgpdService;
    private final SenhaService senhaService;

    public AuthController(
            AuthService authService,
            MinhaContaService minhaContaService,
            PrivacidadeLgpdService privacidadeLgpdService,
            SenhaService senhaService
    ) {
        this.authService = authService;
        this.minhaContaService = minhaContaService;
        this.privacidadeLgpdService = privacidadeLgpdService;
        this.senhaService = senhaService;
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

    @PostMapping("/refresh")
    @Operation(summary = "Renovar token JWT usando refresh token (com rotacao segura)")
    public AuthResponse refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return authService.refresh(request);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Revogar sessao de acesso (logout do dispositivo)")
    public void logout(@Valid @RequestBody RefreshTokenRequest request) {
        authService.logout(request);
    }

    @GetMapping("/me")
    @Operation(summary = "Consultar dados do usuario autenticado, escritorio e permissoes")
    public MeResponse me() {
        return authService.me();
    }

    @GetMapping("/minha-conta/exportar")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Exportar meus dados pessoais em JSON (Portabilidade LGPD Art. 18, V)")
    public ResponseEntity<byte[]> exportarMeusDados() {
        return RespostaArquivoUtil.montarDownload(privacidadeLgpdService.exportarMeusDados());
    }

    @PostMapping("/minha-conta/excluir")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Solicitar autoexclusao segura da propria conta (LGPD / Google Play / App Store)")
    public void excluirMinhaConta(@Valid @RequestBody ExcluirMinhaContaRequest request) {
        minhaContaService.excluirMinhaConta(request);
    }

    @PatchMapping("/minha-senha")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Alterar a propria senha estando autenticado (equipe ou cliente)")
    public void alterarMinhaSenha(@Valid @RequestBody AlterarSenhaRequest request) {
        senhaService.alterarMinhaSenha(request);
    }

    @PostMapping("/esqueci-senha")
    @Operation(summary = "Solicitar codigo temporario de recuperacao de senha (anti-enumeracao)")
    public MensagemResponse esqueciSenha(@Valid @RequestBody EsqueciSenhaRequest request) {
        return senhaService.solicitarRecuperacaoSenha(request);
    }

    @PostMapping("/redefinir-senha")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Redefinir senha com codigo temporario recebido (revoga sessoes ativas)")
    public void redefinirSenha(@Valid @RequestBody RedefinirSenhaRequest request) {
        senhaService.redefinirSenhaComCodigo(request);
    }
}
