package com.projetoadvogado.financeiro.service;

import com.projetoadvogado.financeiro.domain.CategoriaFinanceira;
import com.projetoadvogado.financeiro.domain.ContaBancaria;
import com.projetoadvogado.financeiro.repository.CategoriaFinanceiraRepository;
import com.projetoadvogado.financeiro.repository.ContaBancariaRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

/**
 * Semeia conta bancaria inicial e plano de contas basico para cada novo escritorio (tenant).
 */
@Service
public class FinanceiroSeedService {

    private final ContaBancariaRepository contaBancariaRepository;
    private final CategoriaFinanceiraRepository categoriaRepository;

    public FinanceiroSeedService(
            ContaBancariaRepository contaBancariaRepository,
            CategoriaFinanceiraRepository categoriaRepository
    ) {
        this.contaBancariaRepository = contaBancariaRepository;
        this.categoriaRepository = categoriaRepository;
    }

    public void seedDefaults() {
        if (contaBancariaRepository.findAllByOrderByNomeAsc().isEmpty()) {
            ContaBancaria principal = new ContaBancaria();
            principal.setNome("Conta Principal");
            principal.setTipo(ContaBancaria.Tipo.CORRENTE);
            principal.setSaldoInicial(BigDecimal.ZERO);
            principal.setSaldoAtual(BigDecimal.ZERO);
            contaBancariaRepository.save(principal);
        }

        if (categoriaRepository.findAllByOrderByCodigoAsc().isEmpty()) {
            categoriaRepository.saveAll(List.of(
                    cat("1.01", "Honorarios Advocaticios", CategoriaFinanceira.Tipo.RECEITA),
                    cat("1.02", "Honorarios de Exito", CategoriaFinanceira.Tipo.RECEITA),
                    cat("1.03", "Reembolso de Custas", CategoriaFinanceira.Tipo.RECEITA),
                    cat("2.01", "Folha de Pagamento / CLT", CategoriaFinanceira.Tipo.DESPESA),
                    cat("2.02", "Prestadores PJ / Terceiros", CategoriaFinanceira.Tipo.DESPESA),
                    cat("2.03", "Custas Processuais", CategoriaFinanceira.Tipo.DESPESA),
                    cat("2.04", "Aluguel e Infraestrutura", CategoriaFinanceira.Tipo.DESPESA),
                    cat("2.05", "Softwares e Assinaturas", CategoriaFinanceira.Tipo.DESPESA),
                    cat("2.06", "Impostos e Taxas", CategoriaFinanceira.Tipo.DESPESA)
            ));
        }
    }

    private CategoriaFinanceira cat(String codigo, String nome, CategoriaFinanceira.Tipo tipo) {
        CategoriaFinanceira c = new CategoriaFinanceira();
        c.setCodigo(codigo);
        c.setNome(nome);
        c.setTipo(tipo);
        c.setAtivo(true);
        return c;
    }
}
