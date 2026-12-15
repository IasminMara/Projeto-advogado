package com.projetoadvogado.shared.audit;

import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;

import java.time.Instant;
import java.util.UUID;

/**
 * Superclasse JPA com chave primaria UUID e rastreio automatico de quem
 * CRIOU, ALTEROU e APAGOU (exclusao logica / soft delete) + enderecos IP.
 */
@MappedSuperclass
public abstract class EntidadeBaseAuditoria {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    @Column(name = "criado_por_id", updatable = false)
    private UUID criadoPorId;

    @Column(name = "ip_criacao", length = 64, updatable = false)
    private String ipCriacao;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    @Column(name = "atualizado_por_id")
    private UUID atualizadoPorId;

    @Column(name = "ip_atualizacao", length = 64)
    private String ipAtualizacao;

    @Column(name = "excluido_em")
    private Instant excluidoEm;

    @Column(name = "excluido_por_id")
    private UUID excluidoPorId;

    @Column(name = "ip_exclusao", length = 64)
    private String ipExclusao;

    @PrePersist
    protected void aoCriar() {
        Instant agora = Instant.now();
        UUID usuarioAtual = AuditoriaContexto.usuarioAtualId();
        String ipAtual = AuditoriaContexto.ipAtual();

        if (this.id == null) {
            this.id = UUID.randomUUID();
        }
        if (this.criadoEm == null) {
            this.criadoEm = agora;
        }
        if (this.criadoPorId == null) {
            this.criadoPorId = usuarioAtual;
        }
        if (this.ipCriacao == null) {
            this.ipCriacao = ipAtual;
        }
        if (this.atualizadoEm == null) {
            this.atualizadoEm = this.criadoEm;
        }
        if (this.atualizadoPorId == null) {
            this.atualizadoPorId = this.criadoPorId;
        }
        if (this.ipAtualizacao == null) {
            this.ipAtualizacao = this.ipCriacao;
        }
    }

    @PreUpdate
    protected void aoAtualizar() {
        this.atualizadoEm = Instant.now();
        UUID usuarioAtual = AuditoriaContexto.usuarioAtualId();
        String ipAtual = AuditoriaContexto.ipAtual();

        if (usuarioAtual != null) {
            this.atualizadoPorId = usuarioAtual;
        }
        if (ipAtual != null) {
            this.ipAtualizacao = ipAtual;
        }
        if (this.excluidoEm != null) {
            if (this.excluidoPorId == null) {
                this.excluidoPorId = usuarioAtual;
            }
            if (this.ipExclusao == null) {
                this.ipExclusao = ipAtual;
            }
        }
    }

    /**
     * Realiza exclusao logica (soft delete) registrando automaticamente
     * data/hora, usuario responsavel e IP da requisicao.
     */
    public void marcarExcluido() {
        this.excluidoEm = Instant.now();
        this.excluidoPorId = AuditoriaContexto.usuarioAtualId();
        this.ipExclusao = AuditoriaContexto.ipAtual();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public Instant getCriadoEm() { return criadoEm; }
    public UUID getCriadoPorId() { return criadoPorId; }
    public void setCriadoPorId(UUID criadoPorId) { this.criadoPorId = criadoPorId; }
    public String getIpCriacao() { return ipCriacao; }
    public void setIpCriacao(String ipCriacao) { this.ipCriacao = ipCriacao; }
    public Instant getAtualizadoEm() { return atualizadoEm; }
    public UUID getAtualizadoPorId() { return atualizadoPorId; }
    public String getIpAtualizacao() { return ipAtualizacao; }
    public Instant getExcluidoEm() { return excluidoEm; }
    public UUID getExcluidoPorId() { return excluidoPorId; }
    public String getIpExclusao() { return ipExclusao; }
}
