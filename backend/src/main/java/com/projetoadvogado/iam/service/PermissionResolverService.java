package com.projetoadvogado.iam.service;

import com.projetoadvogado.iam.domain.Grupo;
import com.projetoadvogado.iam.domain.Permissao;
import com.projetoadvogado.iam.domain.Usuario;
import com.projetoadvogado.iam.domain.UsuarioPermissaoOverride;
import com.projetoadvogado.iam.repository.UsuarioPermissaoOverrideRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Calcula as permissoes efetivas de um usuario:
 * (uniao das permissoes dos grupos ativos) + (excecoes PERMITIR) - (excecoes NEGAR).
 */
@Service
public class PermissionResolverService {

    private final UsuarioPermissaoOverrideRepository overrideRepository;

    public PermissionResolverService(UsuarioPermissaoOverrideRepository overrideRepository) {
        this.overrideRepository = overrideRepository;
    }

    public List<String> resolveEffectivePermissions(Usuario usuario) {
        Set<String> effective = new TreeSet<>();

        for (Grupo grupo : usuario.getGrupos()) {
            if (grupo.isAtivo() && grupo.getExcluidoEm() == null) {
                for (Permissao p : grupo.getPermissoes()) {
                    effective.add(p.getCodigo());
                }
            }
        }

        List<UsuarioPermissaoOverride> overrides = overrideRepository.findAllByUsuarioId(usuario.getId());
        for (UsuarioPermissaoOverride ov : overrides) {
            String code = ov.getPermissao().getCodigo();
            if (ov.getEfeito() == UsuarioPermissaoOverride.Efeito.PERMITIR) {
                effective.add(code);
            } else {
                effective.remove(code);
            }
        }

        return List.copyOf(effective);
    }
}
