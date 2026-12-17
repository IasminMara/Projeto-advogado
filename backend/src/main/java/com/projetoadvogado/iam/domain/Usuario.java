package com.projetoadvogado.iam.domain;

import com.projetoadvogado.shared.audit.EntidadeBaseEscritorio;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Entity
@Table(name = "usuarios")
public class Usuario extends EntidadeBaseEscritorio {

    @Column(name = "funcionario_id")
    private UUID funcionarioId;

    @Column(name = "cliente_id")
    private UUID clienteId;

    @Column(name = "nome", nullable = false, length = 150)
    private String nome;

    @Column(name = "email", nullable = false, length = 180)
    private String email;

    @Column(name = "senha_criptografada", nullable = false, length = 255)
    private String senhaCriptografada;

    @Column(name = "ativo", nullable = false)
    private boolean ativo = true;

    @Column(name = "autenticacao_dois_fatores", nullable = false)
    private boolean autenticacaoDoisFatores = false;

    @Column(name = "ultimo_acesso")
    private Instant ultimoAcesso;

    @OneToMany(mappedBy = "usuario", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<UsuarioGrupo> vinculosGrupos = new HashSet<>();

    public UUID getFuncionarioId() { return funcionarioId; }
    public void setFuncionarioId(UUID funcionarioId) { this.funcionarioId = funcionarioId; }
    public UUID getClienteId() { return clienteId; }
    public void setClienteId(UUID clienteId) { this.clienteId = clienteId; }
    public boolean isClientePortal() { return clienteId != null; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getSenhaCriptografada() { return senhaCriptografada; }
    public void setSenhaCriptografada(String senhaCriptografada) { this.senhaCriptografada = senhaCriptografada; }
    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }
    public boolean isAutenticacaoDoisFatores() { return autenticacaoDoisFatores; }
    public void setAutenticacaoDoisFatores(boolean autenticacaoDoisFatores) { this.autenticacaoDoisFatores = autenticacaoDoisFatores; }
    public Instant getUltimoAcesso() { return ultimoAcesso; }
    public void setUltimoAcesso(Instant ultimoAcesso) { this.ultimoAcesso = ultimoAcesso; }

    public Set<Grupo> getGrupos() {
        return vinculosGrupos.stream()
                .map(UsuarioGrupo::getGrupo)
                .collect(Collectors.toSet());
    }

    public void setGrupos(Set<Grupo> novosGrupos) {
        Set<UUID> novosIds = novosGrupos == null
                ? Set.of()
                : novosGrupos.stream().map(Grupo::getId).collect(Collectors.toSet());
        this.vinculosGrupos.removeIf(v -> !novosIds.contains(v.getGrupo().getId()));

        if (novosGrupos != null) {
            Set<UUID> existentes = this.vinculosGrupos.stream()
                    .map(v -> v.getGrupo().getId())
                    .collect(Collectors.toSet());
            for (Grupo g : novosGrupos) {
                if (!existentes.contains(g.getId())) {
                    this.vinculosGrupos.add(new UsuarioGrupo(this, g));
                }
            }
        }
    }
}
