package com.projetoadvogado;

import com.projetoadvogado.iam.service.AlertasAgendadosService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "app.storage.diretorio-local=target/test-uploads")
class UploadEAlertasIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AlertasAgendadosService alertasAgendadosService;

    @Test
    void deveFazerUploadDownloadDeArquivosEGerarAlertasIdempotentes() throws Exception {
        // 1. Registrar escritorio novo e obter token JWT
        String cnpjEsc = TestDocumentoHelper.gerarCnpjValido();
        String email = "etapa10." + System.nanoTime() + "@adv.com";
        MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "razaoSocial": "Escritorio Etapa 10 Upload e Alertas",
                                  "cnpj": "%s",
                                  "adminNome": "Dra. Iasmin",
                                  "adminEmail": "%s",
                                  "adminSenha": "senhaSegura123"
                                }
                                """.formatted(cnpjEsc, email)))
                .andExpect(status().isCreated())
                .andReturn();
        String token = objectMapper.readTree(regRes.getResponse().getContentAsString())
                .get("accessToken").asString();

        // 2. Criar cliente, contrato e processo
        MvcResult cliRes = mockMvc.perform(post("/api/v1/clientes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tipoPessoa": "PF",
                                  "nomeRazaoSocial": "Carlos Cliente Etapa 10",
                                  "cpfCnpj": "%s"
                                }
                                """.formatted(TestDocumentoHelper.gerarCpfValido())))
                .andExpect(status().isCreated())
                .andReturn();
        String clienteId = idOf(cliRes);

        MvcResult contratoRes = mockMvc.perform(post("/api/v1/contratos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "numeroContrato": "CONT-10-001",
                                  "tipoContrato": "HONORARIOS_CLIENTE",
                                  "clienteId": "%s",
                                  "titulo": "Contrato Honorarios Etapa 10",
                                  "modalidadeCobranca": "FIXO_MENSAL",
                                  "valorTotal": 3000.00,
                                  "dataInicio": "%s"
                                }
                                """.formatted(clienteId, LocalDate.now())))
                .andExpect(status().isCreated())
                .andReturn();
        String contratoId = idOf(contratoRes);

        // Tentar baixar documento do contrato antes do upload -> 404
        mockMvc.perform(get("/api/v1/contratos/{id}/documento/download", contratoId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());

        // Upload real do PDF assinado no contrato + download verificando bytes exatos
        byte[] bytesContrato = "%PDF-1.7 contrato assinado".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile pdfContrato = new MockMultipartFile(
                "arquivo", "contrato-assinado.pdf", "application/pdf", bytesContrato);

        mockMvc.perform(multipart("/api/v1/contratos/{id}/documento/upload", contratoId)
                        .file(pdfContrato)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chaveDocumento").isNotEmpty());

        MvcResult dlContrato = mockMvc.perform(get("/api/v1/contratos/{id}/documento/download", contratoId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, org.hamcrest.Matchers.containsString("contrato-assinado.pdf")))
                .andReturn();
        assertThat(dlContrato.getResponse().getContentAsByteArray()).isEqualTo(bytesContrato);

        // 3. Criar processo, anexar peca via upload multipart, baixar e rejeitar tipo invalido
        MvcResult procRes = mockMvc.perform(post("/api/v1/processos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "numeroCnj": "0009910-10.2026.8.26.0100",
                                  "titulo": "Acao Teste Upload e Alertas",
                                  "clienteId": "%s",
                                  "areaDireito": "CIVEL"
                                }
                                """.formatted(clienteId)))
                .andExpect(status().isCreated())
                .andReturn();
        String processoId = idOf(procRes);

        byte[] bytesPeticao = "%PDF-1.7 peticao inicial real".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile pdfPeticao = new MockMultipartFile(
                "arquivo", "peticao-inicial.pdf", "application/pdf", bytesPeticao);

        MvcResult docUploadRes = mockMvc.perform(multipart("/api/v1/processos/{id}/documentos/upload", processoId)
                        .file(pdfPeticao)
                        .param("tipoPeca", "PETICAO_INICIAL")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nomeArquivo").value("peticao-inicial.pdf"))
                .andExpect(jsonPath("$.tipoConteudo").value("application/pdf"))
                .andReturn();
        String docId = idOf(docUploadRes);

        MvcResult dlPeticao = mockMvc.perform(
                        get("/api/v1/processos/{id}/documentos/{docId}/download", processoId, docId)
                                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(dlPeticao.getResponse().getContentAsByteArray()).isEqualTo(bytesPeticao);

        // Arquivo com tipo bloqueado (.exe) deve retornar 422
        MockMultipartFile arqProibido = new MockMultipartFile(
                "arquivo", "malware.exe", "application/x-msdownload", "MZ".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/v1/processos/{id}/documentos/upload", processoId)
                        .file(arqProibido)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().is(422));

        // 4. Criar conta a pagar vencendo amanha + upload/download de comprovante
        MvcResult catRes = mockMvc.perform(get("/api/v1/financeiro/categorias")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode categorias = objectMapper.readTree(catRes.getResponse().getContentAsString());
        String categoriaDespesaId = null;
        for (JsonNode cat : categorias) {
            if ("DESPESA".equals(cat.get("tipo").asString())) {
                categoriaDespesaId = cat.get("id").asString();
                break;
            }
        }
        assertThat(categoriaDespesaId).isNotNull();

        LocalDate amanha = LocalDate.now().plusDays(1);
        MvcResult cpRes = mockMvc.perform(post("/api/v1/financeiro/contas-pagar")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "categoriaId": "%s",
                                  "descricao": "Aluguel do Escritorio Etapa 10",
                                  "dataCompetencia": "%s",
                                  "dataVencimento": "%s",
                                  "valorOriginal": 2500.00
                                }
                                """.formatted(categoriaDespesaId, LocalDate.now(), amanha)))
                .andExpect(status().isCreated())
                .andReturn();
        String contaPagarId = idOf(cpRes);

        // Baixar comprovante antes do upload -> 404
        mockMvc.perform(get("/api/v1/financeiro/contas-pagar/{id}/comprovante/download", contaPagarId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());

        byte[] bytesBoleto = "PNG-COMPROVANTE-PIX".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile imgBoleto = new MockMultipartFile(
                "arquivo", "comprovante-pix.png", "image/png", bytesBoleto);

        mockMvc.perform(multipart("/api/v1/financeiro/contas-pagar/{id}/comprovante/upload", contaPagarId)
                        .file(imgBoleto)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chaveComprovante").isNotEmpty());

        MvcResult dlComprovante = mockMvc.perform(
                        get("/api/v1/financeiro/contas-pagar/{id}/comprovante/download", contaPagarId)
                                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(dlComprovante.getResponse().getContentAsByteArray()).isEqualTo(bytesBoleto);

        // 5. Criar prazo processual fatal vencendo em 24h
        Instant limiteAmanha = Instant.now().plus(1, ChronoUnit.DAYS);
        mockMvc.perform(post("/api/v1/processos/{id}/prazos", processoId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tipo": "PRAZO_FATAL",
                                  "titulo": "Protocolar Contestacao Urgente",
                                  "dataLimite": "%s",
                                  "prioridade": "URGENTE"
                                }
                                """.formatted(limiteAmanha)))
                .andExpect(status().isCreated());

        // 6. Disparar verificacao de alertas: 1a execucao gera 2 notificacoes (1 PRAZO + 1 FINANCEIRO)
        mockMvc.perform(post("/api/v1/notificacoes/verificar-alertas")
                        .param("diasAntecedencia", "3")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.prazosEncontrados").value(1))
                .andExpect(jsonPath("$.contasEncontradas").value(1))
                .andExpect(jsonPath("$.notificacoesGeradas").value(2));

        // 2a execucao imediata deve ser idempotente (0 novas notificacoes duplicadas!)
        mockMvc.perform(post("/api/v1/notificacoes/verificar-alertas")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notificacoesGeradas").value(0));

        // Confirmar que as 2 notificacoes nao lidas estao na central do usuario
        mockMvc.perform(get("/api/v1/notificacoes")
                        .param("apenasNaoLidas", "true")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // 7. Exercitar diretamente o metodo @Scheduled (rotina diaria multi-tenant)
        alertasAgendadosService.executarRotinaDiaria();
    }

    private String idOf(MvcResult res) throws Exception {
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asString();
    }
}
