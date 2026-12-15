package com.projetoadvogado.iam.domain;

import com.projetoadvogado.shared.audit.EntidadeBaseEscritorio;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "sessoes_acesso")
public class SessaoAcesso extends EntidadeBaseEscritorio {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "codigo_renovacao_criptografado", nullable = false, unique = true, length = 128)
    private String codigoRenovacaoCriptografado;

    @Column(name = "dispositivo", length = 200)
    private String dispositivo;

    @Column(name = "expira_em", nullable = false)
    private Instant expiraEm;

    @Column(name = "revogada", nullable = false)
    private boolean revogada = false;

    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public String getCodigoRenovacaoCriptografado() { return codigoRenovacaoCriptografado; }
    public void setCodigoRenovacaoCriptografado(String codigoRenovacaoCriptografado) { this.codigoRenovacaoCriptografado = codigoRenovacaoCriptografado; }
    public String getDispositivo() { return dispositivo; }
    public void setDispositivo(String dispositivo) { this.dispositivo = dispositivo; }
    public Instant getExpiraEm() { return expiraEm; }
    public void setExpiraEm(Instant expiraEm) { this.expiraEm = expiraEm; }
    public boolean isRevogada() { return revogada; }
    public void setRevogada(boolean revogada) { this.revogada = revogada; }
}
