package com.projetoadvogado.shared.storage;

import com.projetoadvogado.shared.exception.BusinessException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;

/**
 * Valida tamanho, tipo MIME, sanitizacao de nome e isolamento multi-tenant das chaves de arquivo.
 */
public final class ValidadorArquivoUpload {

    public static final long TAMANHO_MAXIMO_BYTES = 10L * 1024L * 1024L;

    private static final Set<String> TIPOS_PERMITIDOS = Set.of(
            "application/pdf",
            "image/png",
            "image/jpeg",
            "text/plain",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    );

    private ValidadorArquivoUpload() {
    }

    public static final class ArquivoValidado {
        private final String chaveArquivo;
        private final String nomeArquivo;
        private final String tipoConteudo;
        private final byte[] bytes;

        public ArquivoValidado(String chaveArquivo, String nomeArquivo, String tipoConteudo, byte[] bytes) {
            this.chaveArquivo = chaveArquivo;
            this.nomeArquivo = nomeArquivo;
            this.tipoConteudo = tipoConteudo;
            this.bytes = bytes;
        }

        public String chaveArquivo() {
            return chaveArquivo;
        }

        public String nomeArquivo() {
            return nomeArquivo;
        }

        public String tipoConteudo() {
            return tipoConteudo;
        }

        public byte[] bytes() {
            return bytes;
        }
    }

    public static ArquivoValidado validarEPreparar(UUID escritorioId, String pasta, MultipartFile arquivo) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new BusinessException("Arquivo obrigatorio e nao pode estar vazio.");
        }
        if (arquivo.getSize() > TAMANHO_MAXIMO_BYTES) {
            throw new BusinessException("Arquivo excede o limite maximo permitido de 10 MB.");
        }
        String tipoConteudo = arquivo.getContentType();
        if (tipoConteudo == null || !TIPOS_PERMITIDOS.contains(tipoConteudo.toLowerCase())) {
            throw new BusinessException("Tipo de arquivo nao permitido. Envie PDF, PNG, JPEG, DOCX ou TXT.");
        }

        String nomeOriginal = arquivo.getOriginalFilename() != null ? arquivo.getOriginalFilename() : "documento";
        String nomeLimpo = sanitizarNome(nomeOriginal);
        String pastaLimpa = sanitizarNome(pasta);
        String chave = escritorioId + "/" + pastaLimpa + "/" + UUID.randomUUID() + "-" + nomeLimpo;

        try {
            return new ArquivoValidado(chave, nomeLimpo, tipoConteudo.toLowerCase(), arquivo.getBytes());
        } catch (IOException ex) {
            throw new BusinessException("Falha ao ler o conteudo do arquivo enviado.");
        }
    }

    public static void validarChaveDoEscritorio(UUID escritorioId, String chaveArquivo) {
        if (chaveArquivo == null || chaveArquivo.isBlank() || chaveArquivo.contains("..")) {
            throw new BusinessException("Chave de arquivo invalida.");
        }
        String prefixoEsperado = escritorioId.toString() + "/";
        if (!chaveArquivo.startsWith(prefixoEsperado)) {
            throw new BusinessException("Acesso negado ao arquivo solicitado.");
        }
    }

    static String sanitizarNome(String nome) {
        String base = nome.replace("\\", "/");
        int ultimaBarra = base.lastIndexOf('/');
        if (ultimaBarra >= 0) {
            base = base.substring(ultimaBarra + 1);
        }
        String limpo = base.replaceAll("[^a-zA-Z0-9._-]", "_");
        return limpo.isBlank() ? "arquivo" : limpo;
    }
}
