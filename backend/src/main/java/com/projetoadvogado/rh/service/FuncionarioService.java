package com.projetoadvogado.rh.service;

import com.projetoadvogado.rh.domain.*;
import com.projetoadvogado.rh.dto.RhDtos.DesligamentoRequest;
import com.projetoadvogado.rh.dto.RhDtos.FuncionarioRequest;
import com.projetoadvogado.rh.dto.RhDtos.FuncionarioResponse;
import com.projetoadvogado.rh.repository.CargoRepository;
import com.projetoadvogado.rh.repository.DepartamentoRepository;
import com.projetoadvogado.rh.repository.FuncionarioRepository;
import com.projetoadvogado.rh.repository.TipoVinculoRepository;
import com.projetoadvogado.shared.audit.AuditService;
import com.projetoadvogado.shared.exception.ConflictException;
import com.projetoadvogado.shared.exception.ResourceNotFoundException;
import com.projetoadvogado.shared.security.AuthenticatedUser;
import com.projetoadvogado.shared.validation.DocumentoBrValidator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class FuncionarioService {

    private final FuncionarioRepository funcionarioRepository;
    private final TipoVinculoRepository tipoVinculoRepository;
    private final DepartamentoRepository departamentoRepository;
    private final CargoRepository cargoRepository;
    private final AuditService auditService;

    public FuncionarioService(
            FuncionarioRepository funcionarioRepository,
            TipoVinculoRepository tipoVinculoRepository,
            DepartamentoRepository departamentoRepository,
            CargoRepository cargoRepository,
            AuditService auditService
    ) {
        this.funcionarioRepository = funcionarioRepository;
        this.tipoVinculoRepository = tipoVinculoRepository;
        this.departamentoRepository = departamentoRepository;
        this.cargoRepository = cargoRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<FuncionarioResponse> listar(FuncionarioStatus status, UUID tipoVinculoId) {
        List<Funcionario> lista;
        if (status != null) {
            lista = funcionarioRepository.findAllByStatusAndExcluidoEmIsNullOrderByNomeCompletoAsc(status);
        } else if (tipoVinculoId != null) {
            lista = funcionarioRepository.findAllByTipoVinculoIdAndExcluidoEmIsNullOrderByNomeCompletoAsc(tipoVinculoId);
        } else {
            lista = funcionarioRepository.findAllByExcluidoEmIsNullOrderByNomeCompletoAsc();
        }
        boolean podeVerSalario = AuthenticatedUser.hasPermission("RH:VER_REMUNERACAO");
        return lista.stream().map(f -> toResponse(f, podeVerSalario)).toList();
    }

    @Transactional(readOnly = true)
    public FuncionarioResponse buscarPorId(UUID id) {
        Funcionario f = funcionarioRepository.findByIdAndExcluidoEmIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Funcionario nao encontrado."));
        return toResponse(f, AuthenticatedUser.hasPermission("RH:VER_REMUNERACAO"));
    }

    @Transactional
    public FuncionarioResponse criar(FuncionarioRequest req) {
        String doc = DocumentoBrValidator.normalizarEValidarCpfOuCnpj(req.cpfCnpj());
        if (funcionarioRepository.existsByCpfCnpjAndExcluidoEmIsNull(doc)) {
            throw new ConflictException("Ja existe um funcionario cadastrado com este CPF/CNPJ no escritorio.");
        }

        Funcionario f = new Funcionario();
        applyFields(f, req, doc);
        f.setStatus(FuncionarioStatus.ATIVO);
        return toResponse(funcionarioRepository.save(f), AuthenticatedUser.hasPermission("RH:VER_REMUNERACAO"));
    }

    @Transactional
    public FuncionarioResponse atualizar(UUID id, FuncionarioRequest req) {
        Funcionario f = funcionarioRepository.findByIdAndExcluidoEmIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Funcionario nao encontrado."));
        String doc = DocumentoBrValidator.normalizarEValidarCpfOuCnpj(req.cpfCnpj());
        applyFields(f, req, doc);
        return toResponse(funcionarioRepository.save(f), AuthenticatedUser.hasPermission("RH:VER_REMUNERACAO"));
    }

    @Transactional
    public FuncionarioResponse desligar(UUID id, DesligamentoRequest req) {
        Funcionario f = funcionarioRepository.findByIdAndExcluidoEmIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Funcionario nao encontrado."));
        f.setStatus(FuncionarioStatus.DESLIGADO);
        f.setDataDemissao(req.dataDemissao());
        if (req.observacoes() != null && !req.observacoes().isBlank()) {
            f.setObservacoes(req.observacoes());
        }
        Funcionario salvo = funcionarioRepository.save(f);
        auditService.registrar(
                "FUNCIONARIO",
                salvo.getId(),
                "DESLIGAMENTO",
                Map.of("status", "ATIVO"),
                Map.of("status", "DESLIGADO", "dataDemissao", req.dataDemissao().toString())
        );
        return toResponse(salvo, AuthenticatedUser.hasPermission("RH:VER_REMUNERACAO"));
    }

    private void applyFields(Funcionario f, FuncionarioRequest req, String normalizedDoc) {
        TipoVinculo tv = tipoVinculoRepository.findById(req.tipoVinculoId())
                .orElseThrow(() -> new ResourceNotFoundException("Tipo de vinculo nao encontrado."));
        Departamento dep = req.departamentoId() != null
                ? departamentoRepository.findById(req.departamentoId())
                .orElseThrow(() -> new ResourceNotFoundException("Departamento nao encontrado."))
                : null;
        Cargo cargo = req.cargoId() != null
                ? cargoRepository.findById(req.cargoId())
                .orElseThrow(() -> new ResourceNotFoundException("Cargo nao encontrado."))
                : null;

        f.setTipoVinculo(tv);
        f.setDepartamento(dep);
        f.setCargo(cargo);
        f.setNomeCompleto(req.nomeCompleto().trim());
        f.setCpfCnpj(normalizedDoc);
        f.setRg(req.rg());
        f.setDataNascimento(req.dataNascimento());
        f.setOabNumero(req.oabNumero());
        f.setOabUf(req.oabUf() != null ? req.oabUf().toUpperCase() : null);
        f.setEmailPessoal(req.emailPessoal());
        f.setTelefone(req.telefone());
        f.setDataAdmissao(req.dataAdmissao());
        f.setRemuneracaoBase(req.remuneracaoBase() != null ? req.remuneracaoBase() : BigDecimal.ZERO);
        f.setDiaPagamento(req.diaPagamento());
        f.setDadosBancarios(req.dadosBancarios());
        f.setObservacoes(req.observacoes());
    }

    private FuncionarioResponse toResponse(Funcionario f, boolean podeVerSalario) {
        return new FuncionarioResponse(
                f.getId(),
                f.getNomeCompleto(),
                f.getCpfCnpj(),
                f.getOabNumero(),
                f.getOabUf(),
                f.getEmailPessoal(),
                f.getTelefone(),
                f.getDataAdmissao(),
                f.getDataDemissao(),
                f.getStatus(),
                podeVerSalario ? f.getRemuneracaoBase() : null,
                f.getDiaPagamento(),
                EstruturaRhService.toResponse(f.getTipoVinculo()),
                f.getDepartamento() != null ? EstruturaRhService.toResponse(f.getDepartamento()) : null,
                f.getCargo() != null ? EstruturaRhService.toResponse(f.getCargo()) : null,
                podeVerSalario ? f.getDadosBancarios() : null,
                f.getObservacoes()
        );
    }
}
