package com.projetoadvogado.financeiro.service;

import com.projetoadvogado.financeiro.domain.*;
import com.projetoadvogado.financeiro.dto.FinanceiroDtos.*;
import com.projetoadvogado.financeiro.repository.*;
import com.projetoadvogado.shared.exception.ConflictException;
import com.projetoadvogado.shared.validation.DocumentoBrValidator;
import com.projetoadvogado.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class EstruturaFinanceiraService {

    private final FornecedorRepository fornecedorRepository;
    private final ContaBancariaRepository contaBancariaRepository;
    private final CategoriaFinanceiraRepository categoriaRepository;
    private final CentroCustoRepository centroCustoRepository;
    private final FinanceiroSeedService seedService;

    public EstruturaFinanceiraService(
            FornecedorRepository fornecedorRepository,
            ContaBancariaRepository contaBancariaRepository,
            CategoriaFinanceiraRepository categoriaRepository,
            CentroCustoRepository centroCustoRepository,
            FinanceiroSeedService seedService
    ) {
        this.fornecedorRepository = fornecedorRepository;
        this.contaBancariaRepository = contaBancariaRepository;
        this.categoriaRepository = categoriaRepository;
        this.centroCustoRepository = centroCustoRepository;
        this.seedService = seedService;
    }

    @Transactional(readOnly = true)
    public List<FornecedorResponse> listarFornecedores() {
        return fornecedorRepository.findAllByExcluidoEmIsNullOrderByRazaoSocialAsc().stream()
                .map(f -> new FornecedorResponse(
                        f.getId(), f.getRazaoSocial(), f.getNomeFantasia(),
                        f.getCpfCnpj(), f.getEmail(), f.getTelefone(), f.isAtivo()))
                .toList();
    }

    @Transactional
    public FornecedorResponse criarFornecedor(FornecedorRequest req) {
        String doc = DocumentoBrValidator.normalizarEValidarCpfOuCnpj(req.cpfCnpj());
        if (fornecedorRepository.existsByCpfCnpjAndExcluidoEmIsNull(doc)) {
            throw new ConflictException("Ja existe um fornecedor cadastrado com este CPF/CNPJ.");
        }
        Fornecedor f = new Fornecedor();
        f.setRazaoSocial(req.razaoSocial().trim());
        f.setNomeFantasia(req.nomeFantasia());
        f.setCpfCnpj(doc);
        f.setEmail(req.email());
        f.setTelefone(req.telefone());
        f.setDadosBancarios(req.dadosBancarios());
        Fornecedor salvo = fornecedorRepository.save(f);
        return new FornecedorResponse(salvo.getId(), salvo.getRazaoSocial(), salvo.getNomeFantasia(),
                salvo.getCpfCnpj(), salvo.getEmail(), salvo.getTelefone(), salvo.isAtivo());
    }

    @Transactional
    public List<ContaBancariaResponse> listarContasBancarias() {
        // Garante conta padrao para escritorios criados antes da Fase 3
        seedService.seedDefaults();
        return contaBancariaRepository.findAllByOrderByNomeAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ContaBancariaResponse criarContaBancaria(ContaBancariaRequest req) {
        if (contaBancariaRepository.existsByNomeIgnoreCase(req.nome().trim())) {
            throw new ConflictException("Ja existe uma conta bancaria com este nome.");
        }
        BigDecimal saldo = req.saldoInicial() != null ? req.saldoInicial() : BigDecimal.ZERO;
        ContaBancaria cb = new ContaBancaria();
        cb.setNome(req.nome().trim());
        cb.setBancoCodigo(req.bancoCodigo());
        cb.setAgencia(req.agencia());
        cb.setNumeroConta(req.numeroConta());
        cb.setTipo(req.tipo() != null ? req.tipo() : ContaBancaria.Tipo.CORRENTE);
        cb.setSaldoInicial(saldo);
        cb.setSaldoAtual(saldo);
        return toResponse(contaBancariaRepository.save(cb));
    }

    @Transactional
    public List<CategoriaResponse> listarCategorias(CategoriaFinanceira.Tipo tipo) {
        seedService.seedDefaults();
        List<CategoriaFinanceira> lista = tipo != null
                ? categoriaRepository.findAllByTipoOrderByCodigoAsc(tipo)
                : categoriaRepository.findAllByOrderByCodigoAsc();
        return lista.stream()
                .map(c -> new CategoriaResponse(c.getId(), c.getCodigo(), c.getNome(), c.getTipo(), c.isAtivo()))
                .toList();
    }

    @Transactional
    public CategoriaResponse criarCategoria(CategoriaRequest req) {
        if (categoriaRepository.existsByCodigoIgnoreCase(req.codigo().trim())) {
            throw new ConflictException("Ja existe uma categoria com o codigo " + req.codigo());
        }
        CategoriaFinanceira pai = req.categoriaPaiId() != null
                ? categoriaRepository.findById(req.categoriaPaiId())
                .orElseThrow(() -> new ResourceNotFoundException("Categoria pai nao encontrada."))
                : null;
        CategoriaFinanceira c = new CategoriaFinanceira();
        c.setCategoriaPai(pai);
        c.setCodigo(req.codigo().trim());
        c.setNome(req.nome().trim());
        c.setTipo(req.tipo());
        CategoriaFinanceira salva = categoriaRepository.save(c);
        return new CategoriaResponse(salva.getId(), salva.getCodigo(), salva.getNome(), salva.getTipo(), salva.isAtivo());
    }

    @Transactional(readOnly = true)
    public List<CentroCustoResponse> listarCentrosCusto() {
        return centroCustoRepository.findAllByOrderByCodigoAsc().stream()
                .map(cc -> new CentroCustoResponse(cc.getId(), cc.getCodigo(), cc.getNome(), cc.isAtivo()))
                .toList();
    }

    @Transactional
    public CentroCustoResponse criarCentroCusto(CentroCustoRequest req) {
        if (centroCustoRepository.existsByCodigoIgnoreCase(req.codigo().trim())) {
            throw new ConflictException("Ja existe um centro de custo com o codigo " + req.codigo());
        }
        CentroCusto cc = new CentroCusto();
        cc.setCodigo(req.codigo().trim());
        cc.setNome(req.nome().trim());
        CentroCusto salvo = centroCustoRepository.save(cc);
        return new CentroCustoResponse(salvo.getId(), salvo.getCodigo(), salvo.getNome(), salvo.isAtivo());
    }

    private ContaBancariaResponse toResponse(ContaBancaria cb) {
        return new ContaBancariaResponse(
                cb.getId(), cb.getNome(), cb.getBancoCodigo(), cb.getAgencia(),
                cb.getNumeroConta(), cb.getTipo(), cb.getSaldoInicial(), cb.getSaldoAtual(), cb.isAtivo());
    }
}
