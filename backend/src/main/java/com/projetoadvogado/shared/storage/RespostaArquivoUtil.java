package com.projetoadvogado.shared.storage;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

public final class RespostaArquivoUtil {

    public static final class ArquivoDownload {
        private final String nomeArquivo;
        private final String tipoConteudo;
        private final byte[] conteudo;

        public ArquivoDownload(String nomeArquivo, String tipoConteudo, byte[] conteudo) {
            this.nomeArquivo = nomeArquivo;
            this.tipoConteudo = tipoConteudo;
            this.conteudo = conteudo;
        }

        public String nomeArquivo() {
            return nomeArquivo;
        }

        public String tipoConteudo() {
            return tipoConteudo;
        }

        public byte[] conteudo() {
            return conteudo;
        }
    }

    private RespostaArquivoUtil() {
    }

    public static ResponseEntity<byte[]> montarDownload(ArquivoDownload arquivo) {
        MediaType mediaType = (arquivo.tipoConteudo() != null && !arquivo.tipoConteudo().isBlank())
                ? MediaType.parseMediaType(arquivo.tipoConteudo())
                : MediaType.APPLICATION_OCTET_STREAM;
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + arquivo.nomeArquivo() + "\"")
                .body(arquivo.conteudo());
    }

    public static String extrairNomeDaChave(String chaveArquivo) {
        int ultimaBarra = chaveArquivo.lastIndexOf('/');
        return ultimaBarra >= 0 ? chaveArquivo.substring(ultimaBarra + 1) : chaveArquivo;
    }
}
