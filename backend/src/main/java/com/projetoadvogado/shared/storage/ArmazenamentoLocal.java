package com.projetoadvogado.shared.storage;

import com.projetoadvogado.shared.exception.BusinessException;
import com.projetoadvogado.shared.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

/**
 * Implementacao em disco local (padrao para desenvolvimento e testes automatizados no CI).
 */
@Service
@Primary
@ConditionalOnProperty(name = "app.storage.tipo", havingValue = "local", matchIfMissing = true)
public class ArmazenamentoLocal implements ArmazenamentoArquivos {

    private final Path diretorioBase;

    public ArmazenamentoLocal(@Value("${app.storage.diretorio-local:./uploads}") String diretorioLocal) {
        this.diretorioBase = Paths.get(diretorioLocal).toAbsolutePath().normalize();
    }

    @Override
    public ArquivoSalvo salvar(UUID escritorioId, String pasta, MultipartFile arquivo) {
        ValidadorArquivoUpload.ArquivoValidado validado =
                ValidadorArquivoUpload.validarEPreparar(escritorioId, pasta, arquivo);
        Path destino = resolverCaminhoSeguro(validado.chaveArquivo());
        try {
            Files.createDirectories(destino.getParent());
            Files.write(destino, validado.bytes());
            return new ArquivoSalvo(
                    validado.chaveArquivo(),
                    validado.nomeArquivo(),
                    validado.tipoConteudo(),
                    validado.bytes().length
            );
        } catch (IOException ex) {
            throw new BusinessException("Erro ao gravar arquivo no armazenamento local.");
        }
    }

    @Override
    public byte[] baixar(UUID escritorioId, String chaveArquivo) {
        ValidadorArquivoUpload.validarChaveDoEscritorio(escritorioId, chaveArquivo);
        Path destino = resolverCaminhoSeguro(chaveArquivo);
        if (!Files.exists(destino)) {
            throw new ResourceNotFoundException("Arquivo nao encontrado no armazenamento.");
        }
        try {
            return Files.readAllBytes(destino);
        } catch (IOException ex) {
            throw new BusinessException("Erro ao ler arquivo do armazenamento local.");
        }
    }

    @Override
    public void excluir(UUID escritorioId, String chaveArquivo) {
        ValidadorArquivoUpload.validarChaveDoEscritorio(escritorioId, chaveArquivo);
        Path destino = resolverCaminhoSeguro(chaveArquivo);
        try {
            Files.deleteIfExists(destino);
        } catch (IOException ex) {
            throw new BusinessException("Erro ao excluir arquivo do armazenamento local.");
        }
    }

    private Path resolverCaminhoSeguro(String chaveArquivo) {
        Path destino = diretorioBase.resolve(chaveArquivo).normalize();
        if (!destino.startsWith(diretorioBase)) {
            throw new BusinessException("Caminho de arquivo invalido.");
        }
        return destino;
    }
}
