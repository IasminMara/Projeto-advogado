package com.projetoadvogado.iam.domain;

import com.projetoadvogado.shared.audit.EntidadeBaseEscritorio;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Entity
@Table(name = "grupos")
public class Grupo extends EntidadeBaseEscritorio {

    @Column(name = "nome", nullable = false, length = 100)
    private String nome;

    @Column(name = "descricao", length = 255)
    private String descricao;

    @Column(name = "sistema_padrao", nullable = false)
    private boolean sistemaPadrao = false;

    @Column(name = "ativo", nullable = false)
    private boolean ativo = true;

    @OneToMany(mappedBy = "grupo", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<GrupoPermissao> vinculosPermissoes = new HashSet<>();

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public boolean isSistemaPadrao() { return sistemaPadrao; }
    public void setSistemaPadrao(boolean sistemaPadrao) { this.sistemaPadrao = sistemaPadrao; }
    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }

    public Set<Permissao> getPermissoes() {
        return vinculosPermissoes.stream()
                .map(GrupoPermissao::getPermissao)
                .collect(Collectors.toSet());
    }

    public void setPermissoes(Set<Permissao> novasPermissoes) {
        Set<UUID> novosIds = novasPermissoes == null
                ? Set.of()
                : novasPermissoes.stream().map(Permissao::getId).collect(Collectors.toSet());
        this.vinculosPermissoes.removeIf(v -> !novosIds.contains(v.getPermissao().getId()));

        if (novasPermissoes != null) {
            Set<UUID> existentes = this.vinculosPermissoes.stream()
                    .map(v -> v.getPermissao().getId())
                    .collect(Collectors.toSet());
            for (Permissao p : novasPermissoes) {
                if (!existentes.contains(p.getId())) {
                    this.vinculosPermissoes.add(new GrupoPermissao(this, p));
                }
            }
        }
    }
}
