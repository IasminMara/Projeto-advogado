package com.projetoadvogado;

import com.projetoadvogado.shared.email.NotificadorEmail;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SenhaERateLimitIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoSpyBean
    private NotificadorEmail notificadorEmail;

    @Test
    void deveAlterarSenhaBloquearForcaBrutaERecuperarSenhaComTokenSha256() throws Exception {
        String email = "sec19." + System.nanoTime() + "@adv.com";
        MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "razaoSocial": "Escritorio Seguranca Etapa 19",
                                  "cnpj": "%s",
                                  "adminNome": "Dra. Iasmin",
                                  "adminEmail": "%s",
                                  "adminSenha": "senhaInicial1"
                                }
                                """.formatted(TestDocumentoHelper.gerarCnpjValido(), email)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode regJson = objectMapper.readTree(regRes.getResponse().getContentAsString());
        String token = regJson.get("accessToken").asString();
        String refreshAntigo = regJson.get("refreshToken").asString();

        // 1. Alterar senha autenticada: senha atual errada -> 401; mesma senha -> 422; nova valida -> 204
        mockMvc.perform(patch("/api/v1/auth/minha-senha")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "senhaAtual": "errada", "novaSenha": "senhaNova2" }
                                """))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(patch("/api/v1/auth/minha-senha")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "senhaAtual": "senhaInicial1", "novaSenha": "senhaInicial1" }
                                """))
                .andExpect(status().is(422));

        mockMvc.perform(patch("/api/v1/auth/minha-senha")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "senhaAtual": "senhaInicial1", "novaSenha": "senhaNova2" }
                                """))
                .andExpect(status().isNoContent());

        // 2. Protecao contra forca bruta (Rate Limiting): 5 falhas -> 401; 6a tentativa -> 429
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    { "email": "%s", "senha": "senhaErrada%d" }
                                    """.formatted(email, i)))
                    .andExpect(status().isUnauthorized());
        }
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "senha": "senhaNova2" }
                                """.formatted(email)))
                .andExpect(status().isTooManyRequests());

        // 3. Esqueci minha senha: e-mail inexistente retorna 200 generico (anti-enumeracao)
        mockMvc.perform(post("/api/v1/auth/esqueci-senha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "naoexiste@adv.com" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensagem").isNotEmpty());

        // E-mail real dispara envio de codigo temporario (capturado via SpyBean)
        mockMvc.perform(post("/api/v1/auth/esqueci-senha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s" }
                                """.formatted(email)))
                .andExpect(status().isOk());

        ArgumentCaptor<String> codigoCaptor = ArgumentCaptor.forClass(String.class);
        verify(notificadorEmail).enviarCodigoRecuperacaoSenha(eq(email), eq("Dra. Iasmin"), codigoCaptor.capture());
        String codigo = codigoCaptor.getValue();
        assertThat(codigo).hasSize(8);

        // Codigo invalido -> 401
        mockMvc.perform(post("/api/v1/auth/redefinir-senha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "codigo": "INVALIDO", "novaSenha": "senhaReset3" }
                                """))
                .andExpect(status().isUnauthorized());

        // 4. Redefinir senha com codigo valido -> 204, revoga sessoes antigas e desbloqueia Rate Limiter!
        mockMvc.perform(post("/api/v1/auth/redefinir-senha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "codigo": "%s", "novaSenha": "senhaReset3" }
                                """.formatted(codigo)))
                .andExpect(status().isNoContent());

        // Reusar o mesmo codigo -> 401
        mockMvc.perform(post("/api/v1/auth/redefinir-senha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "codigo": "%s", "novaSenha": "outraSenha4" }
                                """.formatted(codigo)))
                .andExpect(status().isUnauthorized());

        // Refresh token antigo foi revogado -> 401
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "refreshToken": "%s" }
                                """.formatted(refreshAntigo)))
                .andExpect(status().isUnauthorized());

        // Novo login com a senha redefinida funciona imediatamente (Rate Limit limpo!) -> 200
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "senha": "senhaReset3" }
                                """.formatted(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());
    }
}
