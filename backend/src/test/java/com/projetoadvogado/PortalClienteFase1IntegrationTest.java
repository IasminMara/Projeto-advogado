package com.projetoadvogado;

import com.projetoadvogado.shared.security.AuthenticatedUser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PortalClienteFase1IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void deveGerenciarAcessoPortalDoClienteEEmitirJwtIsoladoComSeguranca() throws Exception {
        // 1. Registrar escritorio e validar tipoAcesso = EQUIPE no login/register
        String cnpjEsc = TestDocumentoHelper.gerarCnpjValido();
        String emailAdmin = "admin.p1." + System.nanoTime() + "@adv.com";
        MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "razaoSocial": "Escritorio Portal Fase 1",
                                  "cnpj": "%s",
                                  "adminNome": "Dra. Iasmin",
                                  "adminEmail": "%s",
                                  "adminSenha": "senhaSegura123"
                                }
                                """.formatted(cnpjEsc, emailAdmin)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipoAcesso").value("EQUIPE"))
                .andExpect(jsonPath("$.clienteId").doesNotExist())
                .andReturn();
        String adminToken = objectMapper.readTree(regRes.getResponse().getContentAsString())
                .get("accessToken").asString();

        // 2. Criar cliente sem e-mail e validar erro 422 ao liberar portal sem informar e-mail
        MvcResult cliRes = mockMvc.perform(post("/api/v1/clientes")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tipoPessoa": "PF",
                                  "nomeRazaoSocial": "Maria Silva Cliente Portal",
                                  "cpfCnpj": "%s"
                                }
                                """.formatted(TestDocumentoHelper.gerarCpfValido())))
                .andExpect(status().isCreated())
                .andReturn();
        String clienteId = objectMapper.readTree(cliRes.getResponse().getContentAsString())
                .get("id").asString();

        mockMvc.perform(get("/api/v1/clientes/{id}/acesso-portal", clienteId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/v1/clientes/{id}/acesso-portal", clienteId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "senhaInicial": "portal123" }
                                """))
                .andExpect(status().is(422));

        // Nao pode reusar e-mail ja usado pelo admin (409 Conflict)
        mockMvc.perform(post("/api/v1/clientes/{id}/acesso-portal", clienteId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "senhaInicial": "portal123" }
                                """.formatted(emailAdmin)))
                .andExpect(status().isConflict());

        // 3. Liberar acesso ao Portal com e-mail exclusivo do cliente
        String emailCliente = "maria.portal." + System.nanoTime() + "@cliente.com";
        mockMvc.perform(post("/api/v1/clientes/{id}/acesso-portal", clienteId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "senhaInicial": "portal123" }
                                """.formatted(emailCliente)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.clienteId").value(clienteId))
                .andExpect(jsonPath("$.email").value(emailCliente))
                .andExpect(jsonPath("$.ativo").value(true));

        mockMvc.perform(get("/api/v1/clientes/{id}/acesso-portal", clienteId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(true));

        // 4. Cliente faz login -> recebe tipoAcesso=CLIENTE, clienteId e APENAS PORTAL_CLIENTE:LER
        MvcResult loginCli = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "senha": "portal123" }
                                """.formatted(emailCliente)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipoAcesso").value("CLIENTE"))
                .andExpect(jsonPath("$.clienteId").value(clienteId))
                .andExpect(jsonPath("$.permissions.length()").value(1))
                .andExpect(jsonPath("$.permissions[0]").value("PORTAL_CLIENTE:LER"))
                .andReturn();
        JsonNode loginJson = objectMapper.readTree(loginCli.getResponse().getContentAsString());
        String clienteToken = loginJson.get("accessToken").asString();

        // /auth/me tambem devolve tipoAcesso=CLIENTE e clienteId
        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + clienteToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipoAcesso").value("CLIENTE"))
                .andExpect(jsonPath("$.clienteId").value(clienteId));

        // 5. Seguranca: Cliente NAO pode acessar rotas internas do escritorio (403 Forbidden)
        mockMvc.perform(get("/api/v1/clientes")
                        .header("Authorization", "Bearer " + clienteToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/processos")
                        .header("Authorization", "Bearer " + clienteToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/financeiro/contas-pagar")
                        .header("Authorization", "Bearer " + clienteToken))
                .andExpect(status().isForbidden());

        // 6. Redefinir senha do cliente + testar revogacao do acesso
        mockMvc.perform(post("/api/v1/clientes/{id}/acesso-portal", clienteId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "senhaInicial": "novaSenha456" }
                                """.formatted(emailCliente)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ativo").value(true));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "senha": "novaSenha456" }
                                """.formatted(emailCliente)))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/v1/clientes/{id}/acesso-portal", clienteId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        // Apos revogacao, login do cliente deve ser bloqueado (401)
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "senha": "novaSenha456" }
                                """.formatted(emailCliente)))
                .andExpect(status().isUnauthorized());

        // 7. Validar flag visivelCliente em processo_documentos
        MvcResult procRes = mockMvc.perform(post("/api/v1/processos")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "numeroCnj": "0001212-12.2026.8.26.0100",
                                  "titulo": "Processo Teste Visibilidade Documento",
                                  "clienteId": "%s",
                                  "areaDireito": "CIVEL"
                                }
                                """.formatted(clienteId)))
                .andExpect(status().isCreated())
                .andReturn();
        String procId = objectMapper.readTree(procRes.getResponse().getContentAsString()).get("id").asString();

        mockMvc.perform(post("/api/v1/processos/{id}/documentos", procId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nomeArquivo": "nota-interna-sigilosa.pdf",
                                  "tipoPeca": "NOTA_INTERNA",
                                  "chaveArquivo": "processos/nota-interna.pdf",
                                  "visivelCliente": false
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.visivelCliente").value(false));
    }

    @Test
    void deveValidarHelpersDeClienteNoAuthenticatedUser() {
        UUID userId = UUID.randomUUID();
        UUID tenantId = UUID.randomUUID();
        UUID clienteId = UUID.randomUUID();

        try {
            Jwt jwtCliente = new Jwt("tok", Instant.now(), Instant.now().plusSeconds(60),
                    Map.of("alg", "HS256"),
                    Map.of("sub", userId.toString(), "tenant_id", tenantId.toString(),
                            "tipo_acesso", "CLIENTE", "cliente_id", clienteId.toString(),
                            "permissions", List.of("PORTAL_CLIENTE:LER")));
            SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(jwtCliente, null));

            assertThat(AuthenticatedUser.currentTipoAcesso()).isEqualTo("CLIENTE");
            assertThat(AuthenticatedUser.currentClienteId()).contains(clienteId);
            assertThat(AuthenticatedUser.requireClienteId()).isEqualTo(clienteId);

            Jwt jwtEquipe = new Jwt("tok2", Instant.now(), Instant.now().plusSeconds(60),
                    Map.of("alg", "HS256"),
                    Map.of("sub", userId.toString(), "tenant_id", tenantId.toString(),
                            "tipo_acesso", "EQUIPE", "permissions", List.of("CLIENTE:LER")));
            SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(jwtEquipe, null));

            assertThat(AuthenticatedUser.currentTipoAcesso()).isEqualTo("EQUIPE");
            assertThat(AuthenticatedUser.currentClienteId()).isEmpty();
            assertThatThrownBy(AuthenticatedUser::requireClienteId).isInstanceOf(AccessDeniedException.class);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
