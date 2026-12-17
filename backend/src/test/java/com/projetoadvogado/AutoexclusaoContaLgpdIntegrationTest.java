package com.projetoadvogado;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AutoexclusaoContaLgpdIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void deveExecutarAutoexclusaoSeguraComTravaDoUltimoAdminENotificacaoDeCliente() throws Exception {
        // 1. Registrar escritorio (1 unico Socio Administrador ativo)
        String admin1Email = "admin1.lgpd." + System.nanoTime() + "@adv.com";
        MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "razaoSocial": "Escritorio Autoexclusao LGPD",
                                  "cnpj": "%s",
                                  "adminNome": "Dra. Iasmin",
                                  "adminEmail": "%s",
                                  "adminSenha": "senhaAdmin123"
                                }
                                """.formatted(TestDocumentoHelper.gerarCnpjValido(), admin1Email)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode regJson = objectMapper.readTree(regRes.getResponse().getContentAsString());
        String admin1Token = regJson.get("accessToken").asString();
        String admin1Refresh = regJson.get("refreshToken").asString();

        // 2. Senha incorreta -> 401 Unauthorized
        mockMvc.perform(post("/api/v1/auth/minha-conta/excluir")
                        .header("Authorization", "Bearer " + admin1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "senhaAtual": "senhaErrada" }
                                """))
                .andExpect(status().isUnauthorized());

        // 3. Unico Socio Administrador ativo NAO pode excluir a propria conta -> 422
        mockMvc.perform(post("/api/v1/auth/minha-conta/excluir")
                        .header("Authorization", "Bearer " + admin1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "senhaAtual": "senhaAdmin123", "motivo": "Teste trava" }
                                """))
                .andExpect(status().is(422));

        // 4. Criar Cliente + Processo + liberar acesso ao Portal -> Cliente exclui propria conta!
        String clienteEmail = "cliente.lgpd." + System.nanoTime() + "@mail.com";
        MvcResult cliRes = mockMvc.perform(post("/api/v1/clientes")
                        .header("Authorization", "Bearer " + admin1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tipoPessoa": "PF",
                                  "nomeRazaoSocial": "Joao Cliente LGPD",
                                  "cpfCnpj": "%s",
                                  "email": "%s"
                                }
                                """.formatted(TestDocumentoHelper.gerarCpfValido(), clienteEmail)))
                .andExpect(status().isCreated())
                .andReturn();
        String clienteId = objectMapper.readTree(cliRes.getResponse().getContentAsString()).get("id").asString();

        mockMvc.perform(post("/api/v1/processos")
                        .header("Authorization", "Bearer " + admin1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "numeroCnj": "0003315-15.2026.8.26.0100",
                                  "titulo": "Processo Preservado LGPD",
                                  "clienteId": "%s",
                                  "areaDireito": "CIVEL"
                                }
                                """.formatted(clienteId)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/clientes/{id}/acesso-portal", clienteId)
                        .header("Authorization", "Bearer " + admin1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "senhaInicial": "cliSenha123" }
                                """.formatted(clienteEmail)))
                .andExpect(status().isCreated());

        MvcResult cliLoginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "senha": "cliSenha123" }
                                """.formatted(clienteEmail)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode cliLoginJson = objectMapper.readTree(cliLoginRes.getResponse().getContentAsString());
        String cliToken = cliLoginJson.get("accessToken").asString();
        String cliRefresh = cliLoginJson.get("refreshToken").asString();

        // Cliente solicita autoexclusao da propria conta -> 204 No Content
        mockMvc.perform(post("/api/v1/auth/minha-conta/excluir")
                        .header("Authorization", "Bearer " + cliToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "senhaAtual": "cliSenha123", "motivo": "Encerrei acompanhamento" }
                                """))
                .andExpect(status().isNoContent());

        // Login e refresh token do cliente ficam imediatamente bloqueados (401)
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "senha": "cliSenha123" }
                                """.formatted(clienteEmail)))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "refreshToken": "%s" }
                                """.formatted(cliRefresh)))
                .andExpect(status().isUnauthorized());

        // Processo do escritorio permanece preservado (Art. 16 LGPD) e Admin recebeu notificacao!
        mockMvc.perform(get("/api/v1/processos")
                        .header("Authorization", "Bearer " + admin1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/v1/notificacoes")
                        .param("apenasNaoLidas", "true")
                        .header("Authorization", "Bearer " + admin1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tipo").value("SISTEMA"))
                .andExpect(jsonPath("$[0].titulo").value("Cliente encerrou acesso ao Portal"));

        // 5. Criar 2o Socio Administrador -> agora o 1o Admin ja pode excluir a propria conta!
        MvcResult gruposRes = mockMvc.perform(get("/api/v1/grupos")
                        .header("Authorization", "Bearer " + admin1Token))
                .andExpect(status().isOk())
                .andReturn();
        String grupoAdminId = null;
        for (JsonNode g : objectMapper.readTree(gruposRes.getResponse().getContentAsString())) {
            if ("Socio Administrador".equals(g.get("nome").asString())) {
                grupoAdminId = g.get("id").asString();
                break;
            }
        }

        String admin2Email = "admin2.lgpd." + System.nanoTime() + "@adv.com";
        mockMvc.perform(post("/api/v1/usuarios")
                        .header("Authorization", "Bearer " + admin1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Dr. Segundo Socio",
                                  "email": "%s",
                                  "senha": "senhaAdmin456",
                                  "grupoIds": ["%s"]
                                }
                                """.formatted(admin2Email, grupoAdminId)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/auth/minha-conta/excluir")
                        .header("Authorization", "Bearer " + admin1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "senhaAtual": "senhaAdmin123", "motivo": "Saida da sociedade" }
                                """))
                .andExpect(status().isNoContent());

        // Refresh token do 1o Admin tambem foi revogado (401)
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "refreshToken": "%s" }
                                """.formatted(admin1Refresh)))
                .andExpect(status().isUnauthorized());
    }
}
