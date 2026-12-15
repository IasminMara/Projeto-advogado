package com.projetoadvogado.clientes.domain;

import com.projetoadvogado.shared.audit.EntidadeBaseEscritorio;
import jakarta.persistence.*;

@Entity
@Table(name = "cliente_contatos")
public class ClienteContato extends EntidadeBaseEscritorio {

    public enum CargoFuncao { SOCIO, FINANCEIRO, JURIDICO, OUTRO }

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @Column(name = "nome", nullable = false, length = 180)
    private String nome;

    @Enumerated(EnumType.STRING)
    @Column(name = "cargo_funcao", nullable = false, length = 40)
    private CargoFuncao cargoFuncao = CargoFuncao.OUTRO;

    @Column(name = "email", length = 180)
    private String email;

    @Column(name = "telefone", length = 30)
    private String telefone;

    @Column(name = "whatsapp", length = 30)
    private String whatsapp;

    @Column(name = "principal", nullable = false)
    private boolean principal = false;

    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public CargoFuncao getCargoFuncao() { return cargoFuncao; }
    public void setCargoFuncao(CargoFuncao cargoFuncao) { this.cargoFuncao = cargoFuncao; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = telefone; }
    public String getWhatsapp() { return whatsapp; }
    public void setWhatsapp(String whatsapp) { this.whatsapp = whatsapp; }
    public boolean isPrincipal() { return principal; }
    public void setPrincipal(boolean principal) { this.principal = principal; }
}
