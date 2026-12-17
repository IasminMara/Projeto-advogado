package com.projetoadvogado.portal.dto;

import com.projetoadvogado.contratos.domain.Contrato;
import com.projetoadvogado.contratos.domain.ContratoParcela;
import com.projetoadvogado.processos.domain.Processo;
import com.projetoadvogado.processos.domain.ProcessoPrazo;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * DTOs seguros exibidos no Portal do Cliente (omitem observacoes internas, risco de perda
 * e chaves internas de armazenamento S3/MinIO).
 */
public final class PortalClienteDtos {

    private PortalClienteDtos() {
    }

    public record ProcessoResumoPortal(
            UUID id,
            String numeroCnj,
            String titulo,
            Processo.AreaDireito areaDireito,
            String tribunal,
            String varaOrgao,
            String comarca,
            String uf,
            String faseAtual,
            Processo.Status status,
            LocalDate dataDistribuicao,
            String advogadoResponsavelNome
    ) {
    }

    public record AndamentoPortal(
            UUID id,
            Instant dataAndamento,
            String titulo,
            String descricao
    ) {
    }

    public record PrazoPortal(
            UUID id,
            ProcessoPrazo.Tipo tipo,
            String titulo,
            Instant dataLimite,
            ProcessoPrazo.Status status
    ) {
    }

    public record DocumentoPortal(
            UUID id,
            String nomeArquivo,
            String tipoPeca,
            String tipoConteudo,
            Long tamanhoEmBytes,
            Instant criadoEm
    ) {
    }

    public record ProcessoDetalhePortal(
            UUID id,
            String numeroCnj,
            String titulo,
            Processo.AreaDireito areaDireito,
            String tribunal,
            String varaOrgao,
            String comarca,
            String uf,
            String faseAtual,
            Processo.Status status,
            LocalDate dataDistribuicao,
            String advogadoResponsavelNome,
            List<AndamentoPortal> andamentos,
            List<PrazoPortal> prazos,
            List<DocumentoPortal> documentos
    ) {
    }

    public record ParcelaPortal(
            UUID id,
            Integer numeroParcela,
            LocalDate dataVencimento,
            BigDecimal valor,
            ContratoParcela.Status status
    ) {
    }

    public record ContratoPortal(
            UUID id,
            String numeroContrato,
            String titulo,
            Contrato.ModalidadeCobranca modalidadeCobranca,
            BigDecimal valorTotal,
            LocalDate dataInicio,
            LocalDate dataFim,
            Contrato.Status status,
            List<ParcelaPortal> parcelas
    ) {
    }
}
