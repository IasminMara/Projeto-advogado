package com.projetoadvogado.iam.service;

import com.projetoadvogado.iam.domain.SessaoAcesso;
import com.projetoadvogado.iam.domain.TokenRecuperacaoSenha;
import com.projetoadvogado.iam.domain.Usuario;
import com.projetoadvogado.iam.dto.AuthDtos.AlterarSenhaRequest;
import com.projetoadvogado.iam.dto.AuthDtos.EsqueciSenhaRequest;
import com.projetoadvogado.iam.dto.AuthDtos.MensagemResponse;
import com.projetoadvogado.iam.dto.AuthDtos.RedefinirSenhaRequest;
import com.projetoadvogado.iam.repository.SessaoAcessoRepository;
import com.projetoadvogado.iam.repository.TokenRecuperacaoSenhaRepository;
import com.projetoadvogado.iam.repository.UsuarioRepository;
import com.projetoadvogado.shared.audit.AuditService;
import com.projetoadvogado.shared.email.NotificadorEmail;
import com.projetoadvogado.shared.exception.BusinessException;
import com.projetoadvogado.shared.exception.ResourceNotFoundException;
import com.projetoadvogado.shared.security.AuthenticatedUser;
import com.projetoadvogado.shared.security.LoginRateLimiter;
import com.projetoadvogado.shared.tenancy.TenantContext;
import com.projetoadvogado.shared.validation.DocumentoBrValidator;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Servico dedicado a alteracao de senha autenticada e fluxo de recuperacao ("Esqueci minha senha")
 * com anti-enumeracao, codigo temporario (TTL 30 min) armazenado apenas como hash SHA-256 e revogacao de sessoes.
 */
@Service
public class SenhaService {

    private static final String ALFABETO_CODIGO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int TAMANHO_CODIGO = 8;
    private static final long TTL_MINUTOS = 30;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final String MSG_ANTI_ENUMERACAO =
            "Se o e-mail estiver cadastrado e ativo, enviaremos um codigo de recuperacao valido por 30 minutos.";

    private final UsuarioRepository usuarioRepository;
    private final TokenRecuperacaoSenhaRepository tokenRepository;
    private final SessaoAcessoRepository sessaoAcessoRepository;
    private final PasswordEncoder passwordEncoder;
    private final NotificadorEmail notificadorEmail;
    private final LoginRateLimiter loginRateLimiter;
    private final AuditService auditService;
    private final TransactionTemplate transactionTemplate;

    public SenhaService(
            UsuarioRepository usuarioRepository,
            TokenRecuperacaoSenhaRepository tokenRepository,
            SessaoAcessoRepository sessaoAcessoRepository,
            PasswordEncoder passwordEncoder,
            NotificadorEmail notificadorEmail,
            LoginRateLimiter loginRateLimiter,
            AuditService auditService,
            TransactionTemplate transactionTemplate
    ) {
        this.usuarioRepository = usuarioRepository;
        this.tokenRepository = tokenRepository;
        this.sessaoAcessoRepository = sessaoAcessoRepository;
        this.passwordEncoder = passwordEncoder;
        this.notificadorEmail = notificadorEmail;
        this.loginRateLimiter = loginRateLimiter;
        this.auditService = auditService;
        this.transactionTemplate = transactionTemplate;
    }

    @Transactional
    public void alterarMinhaSenha(AlterarSenhaRequest request) {
        UUID usuarioId = AuthenticatedUser.currentUserId();
        Usuario usuario = usuarioRepository.findByIdAndExcluidoEmIsNull(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado nao encontrado."));

        if (!passwordEncoder.matches(request.senhaAtual(), usuario.getSenhaCriptografada())) {
            throw new BadCredentialsException("Senha atual incorreta.");
        }
        if (passwordEncoder.matches(request.novaSenha(), usuario.getSenhaCriptografada())) {
            throw new BusinessException("A nova senha deve ser diferente da senha atual.");
        }

        usuario.setSenhaCriptografada(passwordEncoder.encode(request.novaSenha()));
        usuarioRepository.save(usuario);

        auditService.registrar("USUARIO", usuario.getId(), "ALTERACAO_SENHA", null, Map.of("email", usuario.getEmail()));
    }

    public MensagemResponse solicitarRecuperacaoSenha(EsqueciSenhaRequest request) {
        String email = request.email().trim().toLowerCase();
        String cnpj = request.cnpj() != null && !request.cnpj().isBlank()
                ? DocumentoBrValidator.normalizarEValidarCnpj(request.cnpj())
                : null;

        List<String> tenantIds = transactionTemplate.execute(
                status -> usuarioRepository.findTenantIdsForLogin(email, cnpj)
        );
        if (tenantIds.size() != 1) {
            return new MensagemResponse(MSG_ANTI_ENUMERACAO);
        }

        UUID tenantId = UUID.fromString(tenantIds.getFirst());
        TenantContext.setCurrentTenant(tenantId);
        try {
            transactionTemplate.executeWithoutResult(status ->
                    usuarioRepository.findByEmailIgnoreCaseAndExcluidoEmIsNull(email)
                            .filter(Usuario::isAtivo)
                            .ifPresent(usuario -> {
                                String codigo = gerarCodigoSeguro();
                                TokenRecuperacaoSenha token = new TokenRecuperacaoSenha();
                                token.setUsuario(usuario);
                                token.setCodigoHash(hashSha256(codigo));
                                token.setExpiraEm(Instant.now().plus(TTL_MINUTOS, ChronoUnit.MINUTES));
                                token.setUtilizado(false);
                                tokenRepository.save(token);

                                notificadorEmail.enviarCodigoRecuperacaoSenha(
                                        usuario.getEmail(), usuario.getNome(), codigo);
                                auditService.registrar(
                                        "USUARIO", usuario.getId(), "SOLICITACAO_RECUPERACAO_SENHA",
                                        null, Map.of("email", usuario.getEmail()));
                            })
            );
        } finally {
            TenantContext.clear();
        }
        return new MensagemResponse(MSG_ANTI_ENUMERACAO);
    }

    public void redefinirSenhaComCodigo(RedefinirSenhaRequest request) {
        String codigoNormalizado = request.codigo().trim().toUpperCase();
        String hash = hashSha256(codigoNormalizado);

        UUID tenantId = buscarTenantPorHashToken(hash)
                .orElseThrow(() -> new BadCredentialsException("Codigo de recuperacao invalido ou expirado."));

        TenantContext.setCurrentTenant(tenantId);
        try {
            transactionTemplate.executeWithoutResult(status -> {
                TokenRecuperacaoSenha token = tokenRepository.findByCodigoHashAndExcluidoEmIsNull(hash)
                        .orElseThrow(() -> new BadCredentialsException("Codigo de recuperacao invalido ou expirado."));

                if (token.isUtilizado() || token.getExpiraEm().isBefore(Instant.now())) {
                    throw new BadCredentialsException("Codigo de recuperacao ja utilizado ou expirado.");
                }

                Usuario usuario = usuarioRepository.findByIdAndExcluidoEmIsNull(token.getUsuario().getId())
                        .orElseThrow(() -> new BadCredentialsException("Usuario nao encontrado."));
                if (!usuario.isAtivo()) {
                    throw new BadCredentialsException("Usuario desativado.");
                }

                usuario.setSenhaCriptografada(passwordEncoder.encode(request.novaSenha()));
                usuarioRepository.save(usuario);

                token.setUtilizado(true);
                tokenRepository.save(token);

                // Revoga todas as sessoes ativas apos redefinicao de senha
                List<SessaoAcesso> sessoes =
                        sessaoAcessoRepository.findAllByUsuarioIdAndRevogadaFalseAndExcluidoEmIsNull(usuario.getId());
                for (SessaoAcesso s : sessoes) {
                    s.setRevogada(true);
                }
                sessaoAcessoRepository.saveAll(sessoes);

                loginRateLimiter.limparFalhas(usuario.getEmail());
                auditService.registrar(
                        "USUARIO", usuario.getId(), "REDEFINICAO_SENHA",
                        null, Map.of("sessoesRevogadas", sessoes.size()));
            });
        } finally {
            TenantContext.clear();
        }
    }

    private Optional<UUID> buscarTenantPorHashToken(String hash) {
        Optional<String> encontrado = transactionTemplate.execute(
                status -> tokenRepository.findTenantIdByCodigoHash(hash)
        );
        return encontrado.map(UUID::fromString);
    }

    private String gerarCodigoSeguro() {
        StringBuilder sb = new StringBuilder(TAMANHO_CODIGO);
        for (int i = 0; i < TAMANHO_CODIGO; i++) {
            sb.append(ALFABETO_CODIGO.charAt(SECURE_RANDOM.nextInt(ALFABETO_CODIGO.length())));
        }
        return sb.toString();
    }

    private String hashSha256(String valor) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(valor.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Algoritmo SHA-256 indisponivel.", ex);
        }
    }
}
