package com.projetoadvogado.iam.service;

import com.projetoadvogado.iam.domain.Grupo;
import com.projetoadvogado.iam.domain.Permissao;
import com.projetoadvogado.iam.dto.IamDtos.GrupoRequest;
import com.projetoadvogado.iam.dto.IamDtos.GrupoResponse;
import com.projetoadvogado.iam.dto.IamDtos.PermissaoResponse;
import com.projetoadvogado.iam.repository.GrupoRepository;
import com.projetoadvogado.iam.repository.PermissaoRepository;
import com.projetoadvogado.shared.exception.BusinessException;
import com.projetoadvogado.shared.exception.ConflictException;
import com.projetoadvogado.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class GrupoService {

    private final GrupoRepository grupoRepository;
    private final PermissaoRepository permissaoRepository;

    public GrupoService(GrupoRepository grupoRepository, PermissaoRepository permissaoRepository) {
        this.grupoRepository = grupoRepository;
        this.permissaoRepository = permissaoRepository;
    }

    @Transactional(readOnly = true)
    public List<PermissaoResponse> listarCatalogoPermissoes() {
        return permissaoRepository.findAllByOrderByModuloAscCodigoAsc().stream()
                .map(p -> new PermissaoResponse(
                        p.getId(), p.getCodigo(), p.getModulo(), p.getRecurso(), p.getAcao(), p.getDescricao()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<GrupoResponse> listarGrupos() {
        return grupoRepository.findAllByDeletedAtIsNullOrderByNomeAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public GrupoResponse buscarPorId(UUID id) {
        Grupo grupo = grupoRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Grupo nao encontrado."));
        return toResponse(grupo);
    }

    @Transactional
    public GrupoResponse criar(GrupoRequest request) {
        if (grupoRepository.existsByNomeIgnoreCaseAndDeletedAtIsNull(request.nome().trim())) {
            throw new ConflictException("Ja existe um grupo com este nome no escritorio.");
        }

        Grupo grupo = new Grupo();
        grupo.setNome(request.nome().trim());
        grupo.setDescricao(request.descricao());
        grupo.setAtivo(request.ativo() == null || request.ativo());
        grupo.setPermissoes(resolvePermissoes(request.codigosPermissoes()));

        return toResponse(grupoRepository.save(grupo));
    }

    @Transactional
    public GrupoResponse atualizar(UUID id, GrupoRequest request) {
        Grupo grupo = grupoRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Grupo nao encontrado."));

        grupo.setNome(request.nome().trim());
        grupo.setDescricao(request.descricao());
        if (request.ativo() != null) {
            grupo.setAtivo(request.ativo());
        }
        if (request.codigosPermissoes() != null) {
            grupo.setPermissoes(resolvePermissoes(request.codigosPermissoes()));
        }

        return toResponse(grupoRepository.save(grupo));
    }

    @Transactional
    public GrupoResponse alterarAtivo(UUID id, boolean ativo) {
        Grupo grupo = grupoRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Grupo nao encontrado."));
        grupo.setAtivo(ativo);
        return toResponse(grupoRepository.save(grupo));
    }

    @Transactional
    public void remover(UUID id) {
        Grupo grupo = grupoRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Grupo nao encontrado."));
        if (grupo.isSistemaPadrao()) {
            throw new BusinessException("Grupos padrao do sistema nao podem ser removidos.");
        }
        grupo.setAtivo(false);
        grupo.setDeletedAt(Instant.now());
        grupoRepository.save(grupo);
    }

    private Set<Permissao> resolvePermissoes(Set<String> codigos) {
        if (codigos == null || codigos.isEmpty()) {
            return new HashSet<>();
        }
        List<Permissao> encontradas = permissaoRepository.findAllByCodigoIn(codigos);
        if (encontradas.size() != codigos.size()) {
            throw new BusinessException("Um ou mais codigos de permissao informados sao invalidos.");
        }
        return new HashSet<>(encontradas);
    }

    private GrupoResponse toResponse(Grupo g) {
        List<String> perms = g.getPermissoes().stream()
                .map(Permissao::getCodigo)
                .sorted()
                .toList();
        return new GrupoResponse(g.getId(), g.getNome(), g.getDescricao(), g.isSistemaPadrao(), g.isAtivo(), perms);
    }
}
