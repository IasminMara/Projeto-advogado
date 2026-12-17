package com.projetoadvogado;

import com.projetoadvogado.shared.exception.BusinessException;
import com.projetoadvogado.shared.exception.ResourceNotFoundException;
import com.projetoadvogado.shared.storage.ArmazenamentoArquivos;
import com.projetoadvogado.shared.storage.ArmazenamentoLocal;
import com.projetoadvogado.shared.storage.ArmazenamentoS3Config;
import com.projetoadvogado.shared.storage.ArmazenamentoS3Minio;
import com.projetoadvogado.shared.storage.RespostaArquivoUtil;
import com.projetoadvogado.shared.storage.ValidadorArquivoUpload;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketResponse;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ArmazenamentoArquivosUnitTest {

    @Test
    void deveValidarUploadEProtegerMultiTenantEPathTraversal() throws IOException {
        UUID escritorioA = UUID.randomUUID();
        UUID escritorioB = UUID.randomUUID();

        MockMultipartFile pdfValido = new MockMultipartFile(
                "arquivo", "C:\\temp\\Petição Inicial #1.pdf", "application/pdf",
                "%PDF-1.7 teste".getBytes(StandardCharsets.UTF_8));
        ValidadorArquivoUpload.ArquivoValidado validado =
                ValidadorArquivoUpload.validarEPreparar(escritorioA, "processos", pdfValido);
        assertThat(validado.chaveArquivo()).startsWith(escritorioA + "/processos/");
        assertThat(validado.nomeArquivo()).doesNotContain(" ").doesNotContain("\\").endsWith(".pdf");
        assertThat(validado.tipoConteudo()).isEqualTo("application/pdf");

        // Arquivo nulo ou vazio -> BusinessException
        assertThatThrownBy(() -> ValidadorArquivoUpload.validarEPreparar(escritorioA, "processos", null))
                .isInstanceOf(BusinessException.class);
        MockMultipartFile vazio = new MockMultipartFile("arquivo", "vazio.pdf", "application/pdf", new byte[0]);
        assertThatThrownBy(() -> ValidadorArquivoUpload.validarEPreparar(escritorioA, "processos", vazio))
                .isInstanceOf(BusinessException.class);

        // Arquivo maior que 10 MB -> BusinessException
        MultipartFile gigante = mock(MultipartFile.class);
        when(gigante.isEmpty()).thenReturn(false);
        when(gigante.getSize()).thenReturn(ValidadorArquivoUpload.TAMANHO_MAXIMO_BYTES + 1);
        assertThatThrownBy(() -> ValidadorArquivoUpload.validarEPreparar(escritorioA, "processos", gigante))
                .isInstanceOf(BusinessException.class);

        // Tipo MIME nao permitido (.exe) -> BusinessException
        MockMultipartFile executavel = new MockMultipartFile(
                "arquivo", "virus.exe", "application/x-msdownload", "MZ".getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> ValidadorArquivoUpload.validarEPreparar(escritorioA, "processos", executavel))
                .isInstanceOf(BusinessException.class);

        // Erro de leitura IOException -> BusinessException
        MultipartFile comErroIo = mock(MultipartFile.class);
        when(comErroIo.isEmpty()).thenReturn(false);
        when(comErroIo.getSize()).thenReturn(10L);
        when(comErroIo.getContentType()).thenReturn("application/pdf");
        when(comErroIo.getOriginalFilename()).thenReturn(null);
        when(comErroIo.getBytes()).thenThrow(new IOException("disco falhou"));
        assertThatThrownBy(() -> ValidadorArquivoUpload.validarEPreparar(escritorioA, "processos", comErroIo))
                .isInstanceOf(BusinessException.class);

        // Bloqueia acesso cross-tenant e path traversal
        assertThatThrownBy(() -> ValidadorArquivoUpload.validarChaveDoEscritorio(escritorioB, validado.chaveArquivo()))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> ValidadorArquivoUpload.validarChaveDoEscritorio(escritorioA, escritorioA + "/../segredo.txt"))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> ValidadorArquivoUpload.validarChaveDoEscritorio(escritorioA, "   "))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void deveSalvarBaixarEExcluirNoArmazenamentoLocal(@TempDir Path tempDir) {
        UUID escritorioId = UUID.randomUUID();
        ArmazenamentoLocal local = new ArmazenamentoLocal(tempDir.toString());

        byte[] conteudo = "Contrato de honorarios advocaticios".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile arquivo = new MockMultipartFile("arquivo", "contrato.txt", "text/plain", conteudo);

        ArmazenamentoArquivos.ArquivoSalvo salvo = local.salvar(escritorioId, "contratos", arquivo);
        assertThat(salvo.tamanhoEmBytes()).isEqualTo(conteudo.length);

        byte[] baixado = local.baixar(escritorioId, salvo.chaveArquivo());
        assertThat(baixado).isEqualTo(conteudo);

        local.excluir(escritorioId, salvo.chaveArquivo());
        assertThatThrownBy(() -> local.baixar(escritorioId, salvo.chaveArquivo()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deveSalvarBaixarEExcluirNoArmazenamentoS3MinioCriandoBucketQuandoNaoExiste() {
        S3Client s3Client = mock(S3Client.class);
        UUID escritorioId = UUID.randomUUID();
        ArmazenamentoS3Minio s3 = new ArmazenamentoS3Minio(s3Client, "projetoadvogado-docs");

        byte[] conteudo = "%PDF-1.7 minio".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile arquivo = new MockMultipartFile("arquivo", "peticao.pdf", "application/pdf", conteudo);

        // 1. Primeiro upload: bucket ainda nao existe -> cria bucket automaticamente
        when(s3Client.headBucket(any(HeadBucketRequest.class)))
                .thenThrow(NoSuchBucketException.builder().message("nao existe").build());

        ArmazenamentoArquivos.ArquivoSalvo salvo = s3.salvar(escritorioId, "processos", arquivo);
        assertThat(salvo.chaveArquivo()).startsWith(escritorioId + "/processos/");
        verify(s3Client).createBucket(any(CreateBucketRequest.class));
        verify(s3Client).putObject(any(PutObjectRequest.class), any(RequestBody.class));

        // 2. Download no S3/MinIO
        when(s3Client.getObjectAsBytes(any(GetObjectRequest.class)))
                .thenReturn(ResponseBytes.fromByteArray(GetObjectResponse.builder().build(), conteudo));
        byte[] baixado = s3.baixar(escritorioId, salvo.chaveArquivo());
        assertThat(baixado).isEqualTo(conteudo);

        // 3. Exclusao no S3/MinIO
        s3.excluir(escritorioId, salvo.chaveArquivo());
        verify(s3Client).deleteObject(any(DeleteObjectRequest.class));

        // 4. Novo upload quando bucket ja existe -> nao chama createBucket novamente
        S3Client s3Existente = mock(S3Client.class);
        when(s3Existente.headBucket(any(HeadBucketRequest.class)))
                .thenReturn(HeadBucketResponse.builder().build());
        ArmazenamentoS3Minio s3Reuso = new ArmazenamentoS3Minio(s3Existente, "projetoadvogado-docs");
        s3Reuso.salvar(escritorioId, "financeiro", arquivo);
        verify(s3Existente, never()).createBucket(any(CreateBucketRequest.class));
    }

    @Test
    void deveConstruirS3ClientEMontarRespostaDownload() {
        ArmazenamentoS3Config config = new ArmazenamentoS3Config();
        try (S3Client client = config.s3Client("http://localhost:9100", "us-east-1", "key", "secret")) {
            assertThat(client).isNotNull();
        }

        ResponseEntity<byte[]> respPadrao = RespostaArquivoUtil.montarDownload(
                new RespostaArquivoUtil.ArquivoDownload("doc.bin", "", new byte[]{1, 2, 3}));
        assertThat(respPadrao.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_OCTET_STREAM);
        assertThat(RespostaArquivoUtil.extrairNomeDaChave("abc/def/arquivo.pdf")).isEqualTo("arquivo.pdf");
        assertThat(RespostaArquivoUtil.extrairNomeDaChave("simples.pdf")).isEqualTo("simples.pdf");
    }
}
