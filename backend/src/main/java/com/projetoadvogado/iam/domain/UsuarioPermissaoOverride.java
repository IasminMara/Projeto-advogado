package com.projetoadvogado.iam.domain;

import com.projetoadvogado.shared.audit.BaseImmutableTenantEntity;
import jakarta.persistence.*;

@Entity
@Table(name = "usuario_permissoes_override")
public class UsuarioPermissaoOverride extends BaseImmutableTenantEntity {

    public enum Efeito {
        ALLOW, DENY
    }

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "permissao_id", nullable = false)
    private Permissao permissao;

    @Enumerated(EnumType.STRING)
    @Column(name = "efeito", nullable = false, length = 10)
    private Efeito efeito;

    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public Permissao getPermissao() { return permissao; }
    public void setPermissao(Permissao permissao) { this.permissao = permissao; }
    public Efeito getEfeito() { return efeito; }
    public void setEfeito(Efeito efeito) { this.efeito = efeito; }
}
