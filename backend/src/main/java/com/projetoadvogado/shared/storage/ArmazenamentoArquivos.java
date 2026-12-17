package com.projetoadvogado.shared.storage;

import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

/**
 * Contrato de armazenamento de documentos do SaaS (Principio da Inversao de Dependencia - SOLID).
 * Permite alternar entre disco local (dev/CI) e MinIO/AWS S3 (Docker/producao) via configuracao.
 */
public interface ArmazenamentoArquivos {

    record ArquivoSalvo(
            String chaveArquivo,
            String nomeArquivo,
            String tipoConteudo,
            long tamanhoEmBytes
    ) {
    }

    ArquivoSalvo salvar(UUID escritorioId, String pasta, MultipartFile arquivo);

    byte[] baixar(UUID escritorioId, String chaveArquivo);

    void excluir(UUID escritorioId, String chaveArquivo);
}
