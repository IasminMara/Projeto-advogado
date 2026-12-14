package com.projetoadvogado.iam.service;

import com.projetoadvogado.iam.domain.Grupo;
import com.projetoadvogado.iam.domain.Permissao;
import com.projetoadvogado.iam.domain.Usuario;
import com.projetoadvogado.iam.domain.UsuarioPermissaoOverride;
import com.projetoadvogado.iam.dto.IamDtos.PermissaoOverrideRequest;
import com.projetoadvogado.iam.dto.IamDtos.UsuarioCreateRequest;
import com.projetoadvogado.iam.dto.IamDtos.UsuarioResponse;
import com.projetoadvogado.iam.dto.IamDtos.UsuarioUpdateRequest;
import com.projetoadvogado.iam.repository.GrupoRepository;
import com.projetoadvogado.iam.repository.PermissaoRepository;
import com.projetoadvogado.iam.repository.UsuarioPermissaoOverrideRepository;
import com.projetoadvogado.iam.repository.UsuarioRepository;
import com.projetoadvogado.rh.repository.FuncionarioRepository;
import com.projetoadvogado.shared.exception.BusinessException;
import com.projetoadvogado.shared.exception.ConflictException;
import com.projetoadvogado.shared.exception.ResourceNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final GrupoRepository grupoRepository;
    private final PermissaoRepository permissaoRepository;
    private final UsuarioPermissaoOverrideRepository overrideRepository;
    private final FuncionarioRepository funcionarioRepository;
    private final PermissionResolverService permissionResolverService;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            GrupoRepository grupoRepository,
            PermissaoRepository permissaoRepository,
            UsuarioPermissaoOverrideRepository overrideRepository,
            FuncionarioRepository funcionarioRepository,
            PermissionResolverService permissionResolverService,
            PasswordEncoder passwordEncoder
    ) {
        this.usuarioRepository = usuarioRepository;
        this.grupoRepository = grupoRepository;
        this.permissaoRepository = permissaoRepository;
        this.overrideRepository = overrideRepository;
        this.funcionarioRepository = funcionarioRepository;
        this.permissionResolverService = permissionResolverService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() {
        return usuarioRepository.findAllByDeletedAtIsNullOrderByNomeAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public UsuarioResponse buscarPorId(UUID id) {
        Usuario u = usuarioRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario nao encontrado."));
        return toResponse(u);
    }

    @Transactional
    public UsuarioResponse criar(UsuarioCreateRequest request) {
        String email = request.email().trim().toLowerCase();
        if (usuarioRepository.existsByEmailIgnoreCaseAndDeletedAtIsNull(email)) {
            throw new ConflictException("Ja existe um usuario com este e-mail neste escritorio.");
        }
        validateFuncionarioIfPresent(request.funcionarioId());

        Usuario usuario = new Usuario();
        usuario.setNome(request.nome().trim());
        usuario.setEmail(email);
        usuario.setSenhaHash(passwordEncoder.encode(request.senha()));
        usuario.setFuncionarioId(request.funcionarioId());
        usuario.setAtivo(true);
        usuario.setGrupos(resolveGrupos(request.grupoIds()));

        return toResponse(usuarioRepository.save(usuario));
    }

    @Transactional
    public UsuarioResponse atualizar(UUID id, UsuarioUpdateRequest request) {
        Usuario usuario = usuarioRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario nao encontrado."));

        if (request.nome() != null && !request.nome().isBlank()) {
            usuario.setNome(request.nome().trim());
        }
        if (request.funcionarioId() != null) {
            validateFuncionarioIfPresent(request.funcionarioId());
            usuario.setFuncionarioId(request.funcionarioId());
        }
        if (request.ativo() != null) {
            usuario.setAtivo(request.ativo());
        }
        if (request.grupoIds() != null) {
            usuario.setGrupos(resolveGrupos(request.grupoIds()));
        }

        return toResponse(usuarioRepository.save(usuario));
    }

    @Transactional
    public UsuarioResponse definirPermissaoOverride(UUID usuarioId, PermissaoOverrideRequest request) {
        Usuario usuario = usuarioRepository.findByIdAndDeletedAtIsNull(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario nao encontrado."));
        Permissao permissao = permissaoRepository.findByCodigo(request.codigoPermissao())
                .orElseThrow(() -> new BusinessException("Codigo de permissao invalido: " + request.codigoPermissao()));

        UsuarioPermissaoOverride override = overrideRepository
                .findByUsuarioIdAndPermissaoId(usuario.getId(), permissao.getId())
                .orElseGet(() -> {
                    UsuarioPermissaoOverride novo = new UsuarioPermissaoOverride();
                    novo.setUsuario(usuario);
                    novo.setPermissao(permissao);
                    return novo;
                });
        override.setEfeito(request.efeito());
        overrideRepository.save(override);

        return toResponse(usuario);
    }

    @Transactional
    public UsuarioResponse alterarAtivo(UUID id, boolean ativo) {
        Usuario usuario = usuarioRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario nao encontrado."));
        usuario.setAtivo(ativo);
        return toResponse(usuarioRepository.save(usuario));
    }

    @Transactional
    public void remover(UUID id) {
        Usuario usuario = usuarioRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario nao encontrado."));
        usuario.setAtivo(false);
        usuario.setDeletedAt(Instant.now());
        usuarioRepository.save(usuario);
    }

    private void validateFuncionarioIfPresent(UUID funcionarioId) {
        if (funcionarioId != null && funcionarioRepository.findByIdAndDeletedAtIsNull(funcionarioId).isEmpty()) {
            throw new BusinessException("Funcionario informado nao existe neste escritorio.");
        }
    }

    private Set<Grupo> resolveGrupos(Set<UUID> grupoIds) {
        if (grupoIds == null || grupoIds.isEmpty()) {
            return new HashSet<>();
        }
        List<Grupo> encontrados = grupoRepository.findAllById(grupoIds);
        if (encontrados.size() != grupoIds.size()) {
            throw new BusinessException("Um ou mais grupos informados nao existem neste escritorio.");
        }
        return new HashSet<>(encontrados);
    }

    private UsuarioResponse toResponse(Usuario u) {
        List<String> grupos = u.getGrupos().stream().map(Grupo::getNome).sorted().toList();
        List<String> efetivas = permissionResolverService.resolveEffectivePermissions(u);
        return new UsuarioResponse(
                u.getId(),
                u.getFuncionarioId(),
                u.getNome(),
                u.getEmail(),
                u.isAtivo(),
                u.getUltimoAcesso(),
                grupos,
                efetivas
        );
    }
}
