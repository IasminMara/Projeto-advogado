package com.projetoadvogado.iam.service;

import com.projetoadvogado.iam.domain.Escritorio;
import com.projetoadvogado.iam.domain.Grupo;
import com.projetoadvogado.iam.domain.Permissao;
import com.projetoadvogado.iam.domain.Usuario;
import com.projetoadvogado.iam.dto.AuthDtos.AuthResponse;
import com.projetoadvogado.iam.dto.AuthDtos.EscritorioResumo;
import com.projetoadvogado.iam.dto.AuthDtos.LoginRequest;
import com.projetoadvogado.iam.dto.AuthDtos.MeResponse;
import com.projetoadvogado.iam.dto.AuthDtos.RegisterEscritorioRequest;
import com.projetoadvogado.iam.repository.EscritorioRepository;
import com.projetoadvogado.iam.repository.GrupoRepository;
import com.projetoadvogado.iam.repository.PermissaoRepository;
import com.projetoadvogado.iam.repository.UsuarioRepository;
import com.projetoadvogado.financeiro.service.FinanceiroSeedService;
import com.projetoadvogado.rh.service.RhSeedService;
import com.projetoadvogado.shared.exception.BusinessException;
import com.projetoadvogado.shared.exception.ConflictException;
import com.projetoadvogado.shared.exception.ResourceNotFoundException;
import com.projetoadvogado.shared.security.AuthenticatedUser;
import com.projetoadvogado.shared.security.JwtService;
import com.projetoadvogado.shared.tenancy.TenantContext;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class AuthService {

    private final EscritorioRepository escritorioRepository;
    private final PermissaoRepository permissaoRepository;
    private final GrupoRepository grupoRepository;
    private final UsuarioRepository usuarioRepository;
    private final PermissionResolverService permissionResolverService;
    private final RhSeedService rhSeedService;
    private final FinanceiroSeedService financeiroSeedService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TransactionTemplate transactionTemplate;

    public AuthService(
            EscritorioRepository escritorioRepository,
            PermissaoRepository permissaoRepository,
            GrupoRepository grupoRepository,
            UsuarioRepository usuarioRepository,
            PermissionResolverService permissionResolverService,
            RhSeedService rhSeedService,
            FinanceiroSeedService financeiroSeedService,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            TransactionTemplate transactionTemplate
    ) {
        this.escritorioRepository = escritorioRepository;
        this.permissaoRepository = permissaoRepository;
        this.grupoRepository = grupoRepository;
        this.usuarioRepository = usuarioRepository;
        this.permissionResolverService = permissionResolverService;
        this.rhSeedService = rhSeedService;
        this.financeiroSeedService = financeiroSeedService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.transactionTemplate = transactionTemplate;
    }

    /**
     * Onboarding de um novo escritorio (tenant) no SaaS:
     * cria o escritorio, semeia grupos padrao + tipos de vinculo RH e cria o socio administrador.
     */
    public AuthResponse registerEscritorio(RegisterEscritorioRequest request) {
        String normalizedCnpj = normalizeCnpj(request.cnpj());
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

                // Semeia tipos de vinculo padrao (CLT, Terceiro PJ, Socio, Estagiario, etc.)
                rhSeedService.seedDefaultTiposVinculo();
                // Semeia conta bancaria inicial e plano de contas basico
                financeiroSeedService.seedDefaults();

                // Semeia grupos padrao do escritorio
                List<Permissao> todasPermissoes = permissaoRepository.findAll();
                Grupo grupoAdmin = createSeedGrupo("Socio Administrador",
                        "Acesso total ao escritorio", true, new HashSet<>(todasPermissoes));
                createSeedGrupo("Advogado", "Gestao de processos, clientes e contratos", true,
                        filterByModules(todasPermissoes, Set.of("PROCESSOS", "CLIENTES", "CONTRATOS")));
                createSeedGrupo("Financeiro", "Gestao de contas a pagar e fluxo de caixa", true,
                        filterByModules(todasPermissoes, Set.of("FINANCEIRO", "CONTRATOS")));
                createSeedGrupo("RH", "Gestao de funcionarios e estrutura de RH", true,
                        filterByModules(todasPermissoes, Set.of("RH")));

                // Cria o usuario administrador inicial
                Usuario admin = new Usuario();
                admin.setNome(request.adminNome().trim());
                admin.setEmail(request.adminEmail().trim().toLowerCase());
                admin.setSenhaCriptografada(passwordEncoder.encode(request.adminSenha()));
                admin.setAtivo(true);
                admin.setUltimoAcesso(Instant.now());
                admin.setGrupos(Set.of(grupoAdmin));
                admin = usuarioRepository.saveAndFlush(admin);

                List<String> permissions = permissionResolverService.resolveEffectivePermissions(admin);
                return buildAuthResponse(admin, escritorio, permissions);
            });
        } finally {
            TenantContext.clear();
        }
    }

    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        String cnpj = request.cnpj() != null && !request.cnpj().isBlank()
                ? normalizeCnpj(request.cnpj())
                : null;

        List<String> tenantIds = transactionTemplate.execute(
                status -> usuarioRepository.findTenantIdsForLogin(email, cnpj)
        );

        if (tenantIds == null || tenantIds.isEmpty()) {
            throw new BadCredentialsException("E-mail ou senha invalidos.");
        }
        if (tenantIds.size() > 1) {
            throw new BusinessException(
                    "Este e-mail esta vinculado a mais de um escritorio. Informe o campo 'cnpj' para selecionar o escritorio.");
        }

        UUID tenantId = UUID.fromString(tenantIds.getFirst());
        TenantContext.setCurrentTenant(tenantId);
        try {
            return transactionTemplate.execute(status -> {
                Usuario usuario = usuarioRepository.findByEmailIgnoreCaseAndExcluidoEmIsNull(email)
                        .orElseThrow(() -> new BadCredentialsException("E-mail ou senha invalidos."));

                if (!usuario.isAtivo()) {
                    throw new BadCredentialsException("Usuario desativado. Contate o administrador do escritorio.");
                }
                if (!passwordEncoder.matches(request.senha(), usuario.getSenhaCriptografada())) {
                    throw new BadCredentialsException("E-mail ou senha invalidos.");
                }

                Escritorio escritorio = escritorioRepository.findById(tenantId)
                        .orElseThrow(() -> new BadCredentialsException("Escritorio nao encontrado."));

                usuario.setUltimoAcesso(Instant.now());
                usuarioRepository.save(usuario);

                List<String> permissions = permissionResolverService.resolveEffectivePermissions(usuario);
                return buildAuthResponse(usuario, escritorio, permissions);
            });
        } finally {
            TenantContext.clear();
        }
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
                toEscritorioResumo(escritorio),
                grupos,
                permissions
        );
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

    private AuthResponse buildAuthResponse(Usuario usuario, Escritorio escritorio, List<String> permissions) {
        String token = jwtService.generateAccessToken(
                usuario.getId(),
                escritorio.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                permissions
        );
        List<String> grupos = usuario.getGrupos().stream()
                .map(Grupo::getNome)
                .sorted()
                .toList();

        return new AuthResponse(
                token,
                "Bearer",
                jwtService.getAccessTokenExpirationSeconds(),
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                toEscritorioResumo(escritorio),
                grupos,
                permissions
        );
    }

    private EscritorioResumo toEscritorioResumo(Escritorio e) {
        return new EscritorioResumo(e.getId(), e.getRazaoSocial(), e.getNomeFantasia(), e.getCnpj(), e.getPlano());
    }

    private String normalizeCnpj(String raw) {
        return raw.replaceAll("\\D", "");
    }
}
