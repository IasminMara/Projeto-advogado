package com.projetoadvogado.iam.service;

import com.projetoadvogado.financeiro.service.FinanceiroSeedService;
import com.projetoadvogado.iam.domain.Escritorio;
import com.projetoadvogado.iam.domain.Grupo;
import com.projetoadvogado.iam.domain.Permissao;
import com.projetoadvogado.iam.domain.SessaoAcesso;
import com.projetoadvogado.iam.domain.Usuario;
import com.projetoadvogado.iam.dto.AuthDtos.AuthResponse;
import com.projetoadvogado.iam.dto.AuthDtos.EscritorioResumo;
import com.projetoadvogado.iam.dto.AuthDtos.LoginRequest;
import com.projetoadvogado.iam.dto.AuthDtos.MeResponse;
import com.projetoadvogado.iam.dto.AuthDtos.RefreshTokenRequest;
import com.projetoadvogado.iam.dto.AuthDtos.RegisterEscritorioRequest;
import com.projetoadvogado.iam.repository.EscritorioRepository;
import com.projetoadvogado.iam.repository.GrupoRepository;
import com.projetoadvogado.iam.repository.PermissaoRepository;
import com.projetoadvogado.iam.repository.SessaoAcessoRepository;
import com.projetoadvogado.iam.repository.UsuarioRepository;
import com.projetoadvogado.rh.service.RhSeedService;
import com.projetoadvogado.shared.exception.BusinessException;
import com.projetoadvogado.shared.exception.ConflictException;
import com.projetoadvogado.shared.exception.ResourceNotFoundException;
import com.projetoadvogado.shared.security.AuthenticatedUser;
import com.projetoadvogado.shared.security.JwtService;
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
import java.util.Base64;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class AuthService {

    private static final long REFRESH_TOKEN_DIAS = 30;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final EscritorioRepository escritorioRepository;
    private final PermissaoRepository permissaoRepository;
    private final GrupoRepository grupoRepository;
    private final UsuarioRepository usuarioRepository;
    private final SessaoAcessoRepository sessaoAcessoRepository;
    private final PermissionResolverService permissionResolverService;
    private final RhSeedService rhSeedService;
    private final FinanceiroSeedService financeiroSeedService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final LoginRateLimiter loginRateLimiter;
    private final TransactionTemplate transactionTemplate;

    public AuthService(
            EscritorioRepository escritorioRepository,
            PermissaoRepository permissaoRepository,
            GrupoRepository grupoRepository,
            UsuarioRepository usuarioRepository,
            SessaoAcessoRepository sessaoAcessoRepository,
            PermissionResolverService permissionResolverService,
            RhSeedService rhSeedService,
            FinanceiroSeedService financeiroSeedService,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            LoginRateLimiter loginRateLimiter,
            TransactionTemplate transactionTemplate
    ) {
        this.escritorioRepository = escritorioRepository;
        this.permissaoRepository = permissaoRepository;
        this.grupoRepository = grupoRepository;
        this.usuarioRepository = usuarioRepository;
        this.sessaoAcessoRepository = sessaoAcessoRepository;
        this.permissionResolverService = permissionResolverService;
        this.rhSeedService = rhSeedService;
        this.financeiroSeedService = financeiroSeedService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.loginRateLimiter = loginRateLimiter;
        this.transactionTemplate = transactionTemplate;
    }

    /**
     * Onboarding de um novo escritorio (tenant) no SaaS:
     * valida CNPJ, cria escritorio, semeia grupos + RH + Financeiro e emite access + refresh token.
     */
    public AuthResponse registerEscritorio(RegisterEscritorioRequest request) {
        String normalizedCnpj = DocumentoBrValidator.normalizarEValidarCnpj(request.cnpj());
        UUID novoEscritorioId = UUID.randomUUID();

        TenantContext.setCurrentTenant(novoEscritorioId);
        try {
            return transactionTemplate.execute(status -> {
                if (escritorioRepository.existsByCnpj(normalizedCnpj)) {
                    throw new ConflictException("Ja existe um escritorio cadastrado com este CNPJ.");
                }

                Escritorio escritorio = new Escritorio();
                escritorio.setId(novoEscritorioId);
                escritorio.setRazaoSocial(request.razaoSocial().trim());
                escritorio.setNomeFantasia(
                        request.nomeFantasia() != null && !request.nomeFantasia().isBlank()
                                ? request.nomeFantasia().trim()
                                : request.razaoSocial().trim()
                );
                escritorio.setCnpj(normalizedCnpj);
                escritorio.setOabSociedade(request.oabSociedade());
                escritorio = escritorioRepository.saveAndFlush(escritorio);

                rhSeedService.seedDefaultTiposVinculo();
                financeiroSeedService.seedDefaults();

                List<Permissao> todasPermissoes = permissaoRepository.findAll();
                Set<Permissao> permissoesEquipe = todasPermissoes.stream()
                        .filter(p -> !"PORTAL_CLIENTE".equals(p.getModulo()))
                        .collect(java.util.stream.Collectors.toSet());
                Grupo grupoAdmin = createSeedGrupo("Socio Administrador",
                        "Acesso total ao escritorio", true, permissoesEquipe);
                createSeedGrupo("Advogado", "Gestao de processos, clientes e contratos", true,
                        filterByModules(todasPermissoes, Set.of("PROCESSOS", "CLIENTES", "CONTRATOS")));
                createSeedGrupo("Financeiro", "Gestao de contas a pagar e fluxo de caixa", true,
                        filterByModules(todasPermissoes, Set.of("FINANCEIRO", "CONTRATOS")));
                createSeedGrupo("RH", "Gestao de funcionarios e estrutura de RH", true,
                        filterByModules(todasPermissoes, Set.of("RH")));
                createSeedGrupo("Cliente Portal", "Acesso do cliente aos proprios processos e contratos", true,
                        filterByModules(todasPermissoes, Set.of("PORTAL_CLIENTE")));

                Usuario admin = new Usuario();
                admin.setNome(request.adminNome().trim());
                admin.setEmail(request.adminEmail().trim().toLowerCase());
                admin.setSenhaCriptografada(passwordEncoder.encode(request.adminSenha()));
                admin.setAtivo(true);
                admin.setUltimoAcesso(Instant.now());
                admin.setGrupos(Set.of(grupoAdmin));
                admin = usuarioRepository.saveAndFlush(admin);

                String refreshToken = criarSessaoRefresh(admin, "Onboarding Web/API");
                List<String> permissions = permissionResolverService.resolveEffectivePermissions(admin);
                return buildAuthResponse(admin, escritorio, permissions, refreshToken);
            });
        } finally {
            TenantContext.clear();
        }
    }

    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        loginRateLimiter.verificarBloqueio(email);

        String cnpj = request.cnpj() != null && !request.cnpj().isBlank()
                ? DocumentoBrValidator.normalizarEValidarCnpj(request.cnpj())
                : null;

        List<String> tenantIds = transactionTemplate.execute(
                status -> usuarioRepository.findTenantIdsForLogin(email, cnpj)
        );

        if (tenantIds == null || tenantIds.isEmpty()) {
            loginRateLimiter.registrarFalha(email);
            throw new BadCredentialsException("E-mail ou senha invalidos.");
        }
        if (tenantIds.size() > 1) {
            throw new BusinessException(
                    "Este e-mail esta vinculado a mais de um escritorio. Informe o campo 'cnpj' para selecionar o escritorio.");
        }

        UUID tenantId = UUID.fromString(tenantIds.getFirst());
        TenantContext.setCurrentTenant(tenantId);
        try {
            AuthResponse response = transactionTemplate.execute(status -> {
                Usuario usuario = usuarioRepository.findByEmailIgnoreCaseAndExcluidoEmIsNull(email)
                        .orElseThrow(() -> new BadCredentialsException("E-mail ou senha invalidos."));

                if (!usuario.isAtivo()) {
                    throw new BadCredentialsException("Usuario desativado. Contate o administrador do escritorio.");
                }
                if (!passwordEncoder.matches(request.senha(), usuario.getSenhaCriptografada())) {
                    loginRateLimiter.registrarFalha(email);
                    throw new BadCredentialsException("E-mail ou senha invalidos.");
                }

                Escritorio escritorio = escritorioRepository.findById(tenantId)
                        .orElseThrow(() -> new BadCredentialsException("Escritorio nao encontrado."));

                usuario.setUltimoAcesso(Instant.now());
                usuarioRepository.save(usuario);

                String refreshToken = criarSessaoRefresh(usuario, "Login API");
                List<String> permissions = permissionResolverService.resolveEffectivePermissions(usuario);
                return buildAuthResponse(usuario, escritorio, permissions, refreshToken);
            });
            loginRateLimiter.limparFalhas(email);
            return response;
        } finally {
            TenantContext.clear();
        }
    }

    public AuthResponse refresh(RefreshTokenRequest request) {
        String hash = hashSha256(request.refreshToken().trim());
        UUID tenantId = buscarTenantPorHashSessao(hash)
                .orElseThrow(() -> new BadCredentialsException("Refresh token invalido ou expirado."));
        TenantContext.setCurrentTenant(tenantId);
        try {
            return transactionTemplate.execute(status -> {
                SessaoAcesso sessao = sessaoAcessoRepository.findByCodigoRenovacaoCriptografadoAndExcluidoEmIsNull(hash)
                        .orElseThrow(() -> new BadCredentialsException("Refresh token invalido ou expirado."));

                if (sessao.isRevogada() || sessao.getExpiraEm().isBefore(Instant.now())) {
                    throw new BadCredentialsException("Refresh token revogado ou expirado. Faca login novamente.");
                }

                Usuario usuario = usuarioRepository.findByIdAndExcluidoEmIsNull(sessao.getUsuario().getId())
                        .orElseThrow(() -> new BadCredentialsException("Usuario nao encontrado."));
                if (!usuario.isAtivo()) {
                    throw new BadCredentialsException("Usuario desativado.");
                }
                Escritorio escritorio = escritorioRepository.findById(tenantId)
                        .orElseThrow(() -> new BadCredentialsException("Escritorio nao encontrado."));

                // Rotacao segura: revoga a sessao usada e emite uma nova
                sessao.setRevogada(true);
                sessaoAcessoRepository.save(sessao);

                String dispositivo = (request.dispositivo() != null && !request.dispositivo().isBlank())
                        ? request.dispositivo().trim()
                        : sessao.getDispositivo();
                String novoRefreshToken = criarSessaoRefresh(usuario, dispositivo);

                usuario.setUltimoAcesso(Instant.now());
                usuarioRepository.save(usuario);

                List<String> permissions = permissionResolverService.resolveEffectivePermissions(usuario);
                return buildAuthResponse(usuario, escritorio, permissions, novoRefreshToken);
            });
        } finally {
            TenantContext.clear();
        }
    }

    public void logout(RefreshTokenRequest request) {
        String hash = hashSha256(request.refreshToken().trim());
        Optional<UUID> tenantIdOpt = buscarTenantPorHashSessao(hash);
        if (tenantIdOpt.isEmpty()) {
            return;
        }
        TenantContext.setCurrentTenant(tenantIdOpt.get());
        try {
            transactionTemplate.executeWithoutResult(status ->
                    sessaoAcessoRepository.findByCodigoRenovacaoCriptografadoAndExcluidoEmIsNull(hash)
                            .ifPresent(s -> {
                                s.setRevogada(true);
                                sessaoAcessoRepository.save(s);
                            }));
        } finally {
            TenantContext.clear();
        }
    }

    private Optional<UUID> buscarTenantPorHashSessao(String hash) {
        Optional<String> encontrado = transactionTemplate.execute(
                status -> sessaoAcessoRepository.findTenantIdByCodigoHash(hash)
        );
        return encontrado.map(UUID::fromString);
    }

    @Transactional(readOnly = true)
    public MeResponse me() {
        UUID userId = AuthenticatedUser.currentUserId();
        UUID tenantId = AuthenticatedUser.currentTenantId();

        Usuario usuario = usuarioRepository.findByIdAndExcluidoEmIsNull(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado nao encontrado."));
        Escritorio escritorio = escritorioRepository.findById(tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Escritorio nao encontrado."));

        List<String> grupos = usuario.getGrupos().stream()
                .map(Grupo::getNome)
                .sorted()
                .toList();
        List<String> permissions = permissionResolverService.resolveEffectivePermissions(usuario);

        return new MeResponse(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getFuncionarioId(),
                usuario.getClienteId(),
                usuario.isClientePortal() ? "CLIENTE" : "EQUIPE",
                toEscritorioResumo(escritorio),
                grupos,
                permissions
        );
    }

    private String criarSessaoRefresh(Usuario usuario, String dispositivo) {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        String tokenPlano = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        SessaoAcesso sessao = new SessaoAcesso();
        sessao.setUsuario(usuario);
        sessao.setCodigoRenovacaoCriptografado(hashSha256(tokenPlano));
        sessao.setDispositivo(dispositivo);
        sessao.setExpiraEm(Instant.now().plus(REFRESH_TOKEN_DIAS, ChronoUnit.DAYS));
        sessao.setRevogada(false);
        sessaoAcessoRepository.save(sessao);
        return tokenPlano;
    }

    private String hashSha256(String valor) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(valor.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Algoritmo SHA-256 indisponivel.", ex);
        }
    }

    private Grupo createSeedGrupo(String nome, String descricao, boolean padrao, Set<Permissao> permissoes) {
        Grupo g = new Grupo();
        g.setNome(nome);
        g.setDescricao(descricao);
        g.setSistemaPadrao(padrao);
        g.setAtivo(true);
        g.setPermissoes(permissoes);
        return grupoRepository.save(g);
    }

    private Set<Permissao> filterByModules(List<Permissao> all, Set<String> modules) {
        Set<Permissao> filtered = new HashSet<>();
        for (Permissao p : all) {
            if (modules.contains(p.getModulo())) {
                filtered.add(p);
            }
        }
        return filtered;
    }

    private AuthResponse buildAuthResponse(
            Usuario usuario, Escritorio escritorio, List<String> permissions, String refreshToken
    ) {
        String token = jwtService.generateAccessToken(
                usuario.getId(),
                escritorio.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getClienteId(),
                permissions
        );
        List<String> grupos = usuario.getGrupos().stream()
                .map(Grupo::getNome)
                .sorted()
                .toList();

        return new AuthResponse(
                token,
                refreshToken,
                "Bearer",
                jwtService.getAccessTokenExpirationSeconds(),
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.isClientePortal() ? "CLIENTE" : "EQUIPE",
                usuario.getClienteId(),
                toEscritorioResumo(escritorio),
                grupos,
                permissions
        );
    }

    private EscritorioResumo toEscritorioResumo(Escritorio e) {
        return new EscritorioResumo(e.getId(), e.getRazaoSocial(), e.getNomeFantasia(), e.getCnpj(), e.getPlano());
    }
}
