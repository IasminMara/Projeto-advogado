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

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PrivacidadeLgpdCompletaIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void deveExportarDadosLgpdEEncerrarEscritorioComConfirmacaoDuplaDeSenhaECnpj() throws Exception {
        // 1. Registrar escritorio
        String cnpjEsc = TestDocumentoHelper.gerarCnpjValido();
        String cnpjOutro = TestDocumentoHelper.gerarCnpjValido();
        String adminEmail = "admin.priv." + System.nanoTime() + "@adv.com";
        MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "razaoSocial": "Escritorio Privacidade LGPD Ltda",
                                  "cnpj": "%s",
                                  "adminNome": "Dra. Iasmin",
                                  "adminEmail": "%s",
                                  "adminSenha": "senhaAdmin123"
                                }
                                """.formatted(cnpjEsc, adminEmail)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode regJson = objectMapper.readTree(regRes.getResponse().getContentAsString());
        String adminToken = regJson.get("accessToken").asString();
        String adminRefresh = regJson.get("refreshToken").asString();

        // 2. Criar Cliente + Processo + Contrato + liberar Portal do Cliente
        String cliEmail = "cli.priv." + System.nanoTime() + "@mail.com";
        MvcResult cliRes = mockMvc.perform(post("/api/v1/clientes")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tipoPessoa": "PF",
                                  "nomeRazaoSocial": "Beatriz Portabilidade LGPD",
                                  "cpfCnpj": "%s",
                                  "email": "%s"
                                }
                                """.formatted(TestDocumentoHelper.gerarCpfValido(), cliEmail)))
                .andExpect(status().isCreated())
                .andReturn();
        String clienteId = objectMapper.readTree(cliRes.getResponse().getContentAsString()).get("id").asString();

        mockMvc.perform(post("/api/v1/processos")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "numeroCnj": "0001717-17.2026.8.26.0100",
                                  "titulo": "Acao Portabilidade Beatriz",
                                  "clienteId": "%s",
                                  "areaDireito": "CIVEL"
                                }
                                """.formatted(clienteId)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/contratos")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "numeroContrato": "LGPD-17-001",
                                  "tipoContrato": "HONORARIOS_CLIENTE",
                                  "clienteId": "%s",
                                  "titulo": "Honorarios Beatriz",
                                  "modalidadeCobranca": "FIXO_MENSAL",
                                  "valorTotal": 3500.00,
                                  "dataInicio": "%s"
                                }
                                """.formatted(clienteId, LocalDate.now())))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/clientes/{id}/acesso-portal", clienteId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "senhaInicial": "cliPass123" }
                                """.formatted(cliEmail)))
                .andExpect(status().isCreated());

        MvcResult cliLogin = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "senha": "cliPass123" }
                                """.formatted(cliEmail)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode cliJson = objectMapper.readTree(cliLogin.getResponse().getContentAsString());
        String cliToken = cliJson.get("accessToken").asString();
        String cliRefresh = cliJson.get("refreshToken").asString();

        // 3. Portabilidade LGPD (Art. 18, V): Cliente exporta seus dados em JSON
        mockMvc.perform(get("/api/v1/auth/minha-conta/exportar")
                        .header("Authorization", "Bearer " + cliToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, org.hamcrest.Matchers.containsString("meus-dados-lgpd.json")))
                .andExpect(jsonPath("$.usuario.tipoAcesso").value("CLIENTE"))
                .andExpect(jsonPath("$.dadosCliente.nomeRazaoSocial").value("Beatriz Portabilidade LGPD"))
                .andExpect(jsonPath("$.meusProcessos.length()").value(1))
                .andExpect(jsonPath("$.meusContratos.length()").value(1));

        // Equipe (Admin) tambem pode exportar seus dados pessoais em JSON
        mockMvc.perform(get("/api/v1/auth/minha-conta/exportar")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.tipoAcesso").value("EQUIPE"))
                .andExpect(jsonPath("$.minhasNotificacoes").isArray());

        // 4. Encerramento de Escritorio: Cliente nao tem permissao -> 403
        mockMvc.perform(post("/api/v1/escritorio/encerrar")
                        .header("Authorization", "Bearer " + cliToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "senhaAtual": "cliPass123", "cnpjConfirmacao": "%s" }
                                """.formatted(cnpjEsc)))
                .andExpect(status().isForbidden());

        // Senha incorreta -> 401
        mockMvc.perform(post("/api/v1/escritorio/encerrar")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "senhaAtual": "errada", "cnpjConfirmacao": "%s" }
                                """.formatted(cnpjEsc)))
                .andExpect(status().isUnauthorized());

        // CNPJ divergente -> 422
        mockMvc.perform(post("/api/v1/escritorio/encerrar")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "senhaAtual": "senhaAdmin123", "cnpjConfirmacao": "%s" }
                                """.formatted(cnpjOutro)))
                .andExpect(status().is(422));

        // 5. Socio Administrador encerra escritorio com senha + CNPJ corretos -> 204 No Content
        mockMvc.perform(post("/api/v1/escritorio/encerrar")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "senhaAtual": "senhaAdmin123",
                                  "cnpjConfirmacao": "%s",
                                  "motivo": "Encerramento definitivo da assinatura SaaS"
                                }
                                """.formatted(cnpjEsc)))
                .andExpect(status().isNoContent());

        // Login e refresh tokens de TODOS os usuarios do escritorio (Admin e Cliente) ficam bloqueados (401)
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "senha": "senhaAdmin123" }
                                """.formatted(adminEmail)))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "refreshToken": "%s" }
                                """.formatted(adminRefresh)))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "refreshToken": "%s" }
                                """.formatted(cliRefresh)))
                .andExpect(status().isUnauthorized());
    }
}
