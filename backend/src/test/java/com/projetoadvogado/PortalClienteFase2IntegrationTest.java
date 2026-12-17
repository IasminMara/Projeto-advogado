package com.projetoadvogado;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "app.storage.diretorio-local=target/test-uploads-portal")
class PortalClienteFase2IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void deveIsolarProcessosDocumentosEContratosPorClienteEBloquearAtaqueIdor() throws Exception {
        // 1. Registrar escritorio
        String adminEmail = "admin.p2." + System.nanoTime() + "@adv.com";
        MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "razaoSocial": "Escritorio Portal Anti-IDOR",
                                  "cnpj": "%s",
                                  "adminNome": "Dra. Iasmin",
                                  "adminEmail": "%s",
                                  "adminSenha": "senhaSegura123"
                                }
                                """.formatted(TestDocumentoHelper.gerarCnpjValido(), adminEmail)))
                .andExpect(status().isCreated())
                .andReturn();
        String adminToken = objectMapper.readTree(regRes.getResponse().getContentAsString())
                .get("accessToken").asString();

        // Admin (EQUIPE, sem PORTAL_CLIENTE:LER) nao pode acessar /api/v1/portal-cliente -> 403
        mockMvc.perform(get("/api/v1/portal-cliente/meus-processos")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden());

        // 2. Criar Cliente A e Cliente B no MESMO escritorio e liberar acesso ao Portal para ambos
        String emailA = "clientea." + System.nanoTime() + "@mail.com";
        String emailB = "clienteb." + System.nanoTime() + "@mail.com";
        String clienteAId = criarCliente(adminToken, "Alice Cliente A", emailA);
        String clienteBId = criarCliente(adminToken, "Bruno Cliente B", emailB);

        liberarPortal(adminToken, clienteAId, emailA, "senhaA123");
        liberarPortal(adminToken, clienteBId, emailB, "senhaB123");

        String tokenA = login(emailA, "senhaA123");
        String tokenB = login(emailB, "senhaB123");

        // 3. Criar Processo A (com andamento, prazo, doc publico e doc sigiloso) + Processo B
        String procAId = criarProcesso(adminToken, clienteAId, "0002211-11.2026.8.26.0100", "Acao Indenizacao Alice");
        String procBId = criarProcesso(adminToken, clienteBId, "0002222-22.2026.8.26.0100", "Acao Trabalhista Bruno");

        mockMvc.perform(post("/api/v1/processos/{id}/andamentos", procAId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "titulo": "Peticao inicial protocolada", "descricao": "Distribuido na 2a Vara Civel" }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/processos/{id}/prazos", procAId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tipo": "AUDIENCIA",
                                  "titulo": "Audiencia de Conciliacao",
                                  "dataLimite": "%s"
                                }
                                """.formatted(Instant.now().plus(5, ChronoUnit.DAYS))))
                .andExpect(status().isCreated());

        byte[] bytesPublico = "%PDF-1.7 peticao publica alice".getBytes(StandardCharsets.UTF_8);
        String docPublicoAId = uploadDoc(adminToken, procAId, "peticao-alice.pdf", bytesPublico, true);
        String docSigilosoAId = uploadDoc(adminToken, procAId, "estrategia-interna.pdf",
                "%PDF-1.7 sigiloso".getBytes(StandardCharsets.UTF_8), false);
        String docPublicoBId = uploadDoc(adminToken, procBId, "peticao-bruno.pdf",
                "%PDF-1.7 bruno".getBytes(StandardCharsets.UTF_8), true);

        // 4. Criar Contrato A (com 2 parcelas) e Contrato B
        String contratoAId = criarContrato(adminToken, clienteAId, "CTR-A-001", "Honorarios Alice", 4000.00);
        mockMvc.perform(post("/api/v1/contratos/{id}/parcelas/gerar", contratoAId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "quantidadeParcelas": 2, "primeiroVencimento": "%s" }
                                """.formatted(LocalDate.now().plusDays(15))))
                .andExpect(status().isCreated());
        criarContrato(adminToken, clienteBId, "CTR-B-001", "Honorarios Bruno", 9000.00);

        // 5. Cliente A consulta seus processos -> ve APENAS Processo A
        mockMvc.perform(get("/api/v1/portal-cliente/meus-processos")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(procAId))
                .andExpect(jsonPath("$[0].titulo").value("Acao Indenizacao Alice"));

        // Cliente A detalha Processo A -> ve andamento, prazo e APENAS o documento visivelCliente=true
        mockMvc.perform(get("/api/v1/portal-cliente/meus-processos/{id}", procAId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.andamentos.length()").value(1))
                .andExpect(jsonPath("$.prazos.length()").value(1))
                .andExpect(jsonPath("$.documentos.length()").value(1))
                .andExpect(jsonPath("$.documentos[0].id").value(docPublicoAId))
                .andExpect(jsonPath("$.documentos[0].nomeArquivo").value("peticao-alice.pdf"));

        // Cliente A baixa seu proprio documento visivel -> 200 OK com bytes exatos
        MvcResult dlPublico = mockMvc.perform(
                        get("/api/v1/portal-cliente/meus-processos/{p}/documentos/{d}/download", procAId, docPublicoAId)
                                .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(dlPublico.getResponse().getContentAsByteArray()).isEqualTo(bytesPublico);

        // Cliente A tenta baixar documento interno sigiloso (visivelCliente=false) do proprio processo -> 404
        mockMvc.perform(
                        get("/api/v1/portal-cliente/meus-processos/{p}/documentos/{d}/download", procAId, docSigilosoAId)
                                .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNotFound());

        // 6. PROTECAO ANTI-IDOR: Cliente A tenta acessar processo e documento do Cliente B -> 404
        mockMvc.perform(get("/api/v1/portal-cliente/meus-processos/{id}", procBId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNotFound());

        mockMvc.perform(
                        get("/api/v1/portal-cliente/meus-processos/{p}/documentos/{d}/download", procBId, docPublicoBId)
                                .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNotFound());

        // 7. Contratos isolados: Cliente A ve apenas Contrato A (com 2 parcelas); Cliente B ve apenas Contrato B
        mockMvc.perform(get("/api/v1/portal-cliente/meus-contratos")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].numeroContrato").value("CTR-A-001"))
                .andExpect(jsonPath("$[0].parcelas.length()").value(2));

        mockMvc.perform(get("/api/v1/portal-cliente/meus-contratos")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].numeroContrato").value("CTR-B-001"));
    }

    private String criarCliente(String token, String nome, String email) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/clientes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tipoPessoa": "PF",
                                  "nomeRazaoSocial": "%s",
                                  "cpfCnpj": "%s",
                                  "email": "%s"
                                }
                                """.formatted(nome, TestDocumentoHelper.gerarCpfValido(), email)))
                .andExpect(status().isCreated())
                .andReturn();
        return idOf(res);
    }

    private void liberarPortal(String token, String clienteId, String email, String senha) throws Exception {
        mockMvc.perform(post("/api/v1/clientes/{id}/acesso-portal", clienteId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "senhaInicial": "%s" }
                                """.formatted(email, senha)))
                .andExpect(status().isCreated());
    }

    private String login(String email, String senha) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "senha": "%s" }
                                """.formatted(email, senha)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asString();
    }

    private String criarProcesso(String token, String clienteId, String cnj, String titulo) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/processos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "numeroCnj": "%s",
                                  "titulo": "%s",
                                  "clienteId": "%s",
                                  "areaDireito": "CIVEL"
                                }
                                """.formatted(cnj, titulo, clienteId)))
                .andExpect(status().isCreated())
                .andReturn();
        return idOf(res);
    }

    private String uploadDoc(String token, String procId, String nome, byte[] bytes, boolean visivel) throws Exception {
        MockMultipartFile file = new MockMultipartFile("arquivo", nome, "application/pdf", bytes);
        MvcResult res = mockMvc.perform(multipart("/api/v1/processos/{id}/documentos/upload", procId)
                        .file(file)
                        .param("visivelCliente", String.valueOf(visivel))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andReturn();
        return idOf(res);
    }

    private String criarContrato(String token, String clienteId, String numero, String titulo, double valor) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/contratos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(Locale.US, """
                                {
                                  "numeroContrato": "%s",
                                  "tipoContrato": "HONORARIOS_CLIENTE",
                                  "clienteId": "%s",
                                  "titulo": "%s",
                                  "modalidadeCobranca": "FIXO_MENSAL",
                                  "valorTotal": %.2f,
                                  "dataInicio": "%s"
                                }
                                """, numero, clienteId, titulo, valor, LocalDate.now())))
                .andExpect(status().isCreated())
                .andReturn();
        return idOf(res);
    }

    private String idOf(MvcResult res) throws Exception {
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asString();
    }
}
