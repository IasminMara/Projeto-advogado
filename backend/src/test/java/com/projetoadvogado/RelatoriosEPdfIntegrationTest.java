package com.projetoadvogado;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class RelatoriosEPdfIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void deveGerarDashboardGerencialEPdfsComValidacaoDeSeguranca() throws Exception {
        // 1. Registrar escritorio
        String adminEmail = "admin.rel." + System.nanoTime() + "@adv.com";
        MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "razaoSocial": "Escritorio Relatorios e PDF Ltda",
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

        // 2. Criar 2 clientes, 1 processo (com parte, andamento e prazo) e 1 conta a pagar baixada
        String emailA = "rel.a." + System.nanoTime() + "@mail.com";
        String emailB = "rel.b." + System.nanoTime() + "@mail.com";
        String cliAId = criarCliente(adminToken, "Cliente Relatorio A", emailA);
        String cliBId = criarCliente(adminToken, "Cliente Relatorio B", emailB);

        MvcResult procRes = mockMvc.perform(post("/api/v1/processos")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "numeroCnj": "0001616-16.2026.8.26.0100",
                                  "titulo": "Acao Civel Relatorio PDF",
                                  "clienteId": "%s",
                                  "areaDireito": "CIVEL",
                                  "tribunal": "TJSP",
                                  "varaOrgao": "3a Vara Civel",
                                  "comarca": "Sao Paulo",
                                  "uf": "SP",
                                  "valorCausa": 50000.00
                                }
                                """.formatted(cliAId)))
                .andExpect(status().isCreated())
                .andReturn();
        String procId = objectMapper.readTree(procRes.getResponse().getContentAsString()).get("id").asString();

        mockMvc.perform(post("/api/v1/processos/{id}/partes", procId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "nome": "Reu S/A", "papel": "REU", "advogadoNome": "Dr. Oposto", "advogadoOab": "OAB/SP 99999" }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/processos/{id}/andamentos", procId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "titulo": "Citacao realizada", "descricao": "AR juntado aos autos" }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/processos/{id}/prazos", procId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tipo": "PRAZO_FATAL",
                                  "titulo": "Replica a Contestacao",
                                  "dataLimite": "%s"
                                }
                                """.formatted(Instant.now().plus(7, ChronoUnit.DAYS))))
                .andExpect(status().isCreated());

        // Criar e baixar uma conta a pagar para gerar movimentacao de SAIDA no fluxo de caixa
        MvcResult catRes = mockMvc.perform(get("/api/v1/financeiro/categorias")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        String catDespId = null;
        for (JsonNode c : objectMapper.readTree(catRes.getResponse().getContentAsString())) {
            if ("DESPESA".equals(c.get("tipo").asString())) {
                catDespId = c.get("id").asString();
                break;
            }
        }
        MvcResult cbRes = mockMvc.perform(get("/api/v1/financeiro/contas-bancarias")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        String contaBancariaId = objectMapper.readTree(cbRes.getResponse().getContentAsString())
                .get(0).get("id").asString();

        MvcResult cpRes = mockMvc.perform(post("/api/v1/financeiro/contas-pagar")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "categoriaId": "%s",
                                  "descricao": "Custas Processuais PDF",
                                  "dataCompetencia": "%s",
                                  "dataVencimento": "%s",
                                  "valorOriginal": 450.00
                                }
                                """.formatted(catDespId, LocalDate.now(), LocalDate.now())))
                .andExpect(status().isCreated())
                .andReturn();
        String cpId = objectMapper.readTree(cpRes.getResponse().getContentAsString()).get("id").asString();

        mockMvc.perform(post("/api/v1/financeiro/contas-pagar/{id}/baixar", cpId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "contaBancariaId": "%s",
                                  "dataPagamento": "%s",
                                  "valorPago": 450.00
                                }
                                """.formatted(contaBancariaId, LocalDate.now())))
                .andExpect(status().isOk());

        // 3. Consultar Dashboard Gerencial -> KPIs + processosPorArea + 6 meses de evolucao
        mockMvc.perform(get("/api/v1/relatorios/dashboard")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalClientesAtivos").value(2))
                .andExpect(jsonPath("$.totalProcessosAtivos").value(1))
                .andExpect(jsonPath("$.totalPrazosPendentes").value(1))
                .andExpect(jsonPath("$.totalSaidasMes").value(450.0))
                .andExpect(jsonPath("$.processosPorArea.CIVEL").value(1))
                .andExpect(jsonPath("$.evolucaoMensal.length()").value(6));

        // 4. Exportar PDF da Ficha do Processo (equipe) -> valida magic bytes %PDF-
        MvcResult pdfProcRes = mockMvc.perform(get("/api/v1/relatorios/processos/{id}/pdf", procId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, org.hamcrest.Matchers.containsString(".pdf")))
                .andReturn();
        byte[] pdfProcBytes = pdfProcRes.getResponse().getContentAsByteArray();
        assertThat(new String(pdfProcBytes, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");

        // 5. Exportar PDF do Fluxo de Caixa -> valida magic bytes %PDF-
        MvcResult pdfFluxoRes = mockMvc.perform(get("/api/v1/relatorios/financeiro/fluxo-caixa/pdf")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn();
        byte[] pdfFluxoBytes = pdfFluxoRes.getResponse().getContentAsByteArray();
        assertThat(new String(pdfFluxoBytes, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");

        // 6. Portal do Cliente: Cliente A baixa PDF do proprio processo (200), Cliente B recebe 404 (Anti-IDOR),
        // e Cliente nao pode acessar /api/v1/relatorios/dashboard (403)!
        liberarELogar(adminToken, cliAId, emailA, "cliA123");
        String tokenA = login(emailA, "cliA123");
        liberarELogar(adminToken, cliBId, emailB, "cliB123");
        String tokenB = login(emailB, "cliB123");

        mockMvc.perform(get("/api/v1/relatorios/dashboard")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isForbidden());

        MvcResult pdfPortalA = mockMvc.perform(get("/api/v1/portal-cliente/meus-processos/{id}/pdf", procId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn();
        assertThat(new String(pdfPortalA.getResponse().getContentAsByteArray(), 0, 5, StandardCharsets.US_ASCII))
                .isEqualTo("%PDF-");

        mockMvc.perform(get("/api/v1/portal-cliente/meus-processos/{id}/pdf", procId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());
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
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asString();
    }

    private void liberarELogar(String adminToken, String cliId, String email, String senha) throws Exception {
        mockMvc.perform(post("/api/v1/clientes/{id}/acesso-portal", cliId)
                        .header("Authorization", "Bearer " + adminToken)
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
}
