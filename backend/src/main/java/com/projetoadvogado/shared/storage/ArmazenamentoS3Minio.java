package com.projetoadvogado.shared.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.util.UUID;

/**
 * Implementacao compativel com MinIO (Docker) e AWS S3 / Cloudflare R2 (producao).
 * Ativada configurando app.storage.tipo=s3.
 */
@Service
@ConditionalOnProperty(name = "app.storage.tipo", havingValue = "s3")
public class ArmazenamentoS3Minio implements ArmazenamentoArquivos {

    private final S3Client s3Client;
    private final String bucket;

    public ArmazenamentoS3Minio(
            S3Client s3Client,
            @Value("${app.storage.s3.bucket:projetoadvogado-docs}") String bucket
    ) {
        this.s3Client = s3Client;
        this.bucket = bucket;
    }

    @Override
    public ArquivoSalvo salvar(UUID escritorioId, String pasta, MultipartFile arquivo) {
        ValidadorArquivoUpload.ArquivoValidado validado =
                ValidadorArquivoUpload.validarEPreparar(escritorioId, pasta, arquivo);
        garantirBucket();

        s3Client.putObject(
                PutObjectRequest.builder()
                        .bucket(bucket)
                        .key(validado.chaveArquivo())
                        .contentType(validado.tipoConteudo())
                        .build(),
                RequestBody.fromBytes(validado.bytes())
        );

        return new ArquivoSalvo(
                validado.chaveArquivo(),
                validado.nomeArquivo(),
                validado.tipoConteudo(),
                validado.bytes().length
        );
    }

    @Override
    public byte[] baixar(UUID escritorioId, String chaveArquivo) {
        ValidadorArquivoUpload.validarChaveDoEscritorio(escritorioId, chaveArquivo);
        return s3Client.getObjectAsBytes(
                GetObjectRequest.builder()
                        .bucket(bucket)
                        .key(chaveArquivo)
                        .build()
        ).asByteArray();
    }

    @Override
    public void excluir(UUID escritorioId, String chaveArquivo) {
        ValidadorArquivoUpload.validarChaveDoEscritorio(escritorioId, chaveArquivo);
        s3Client.deleteObject(
                DeleteObjectRequest.builder()
                        .bucket(bucket)
                        .key(chaveArquivo)
                        .build()
        );
    }

    private void garantirBucket() {
        try {
            s3Client.headBucket(HeadBucketRequest.builder().bucket(bucket).build());
        } catch (NoSuchBucketException ex) {
            s3Client.createBucket(CreateBucketRequest.builder().bucket(bucket).build());
        }
    }
}
