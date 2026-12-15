package com.projetoadvogado;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuditoriaAutoriaEIpIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void devePreencherAutomaticamenteQuemCriouAlterouApagouEosTresIps() throws Exception {
        String cnpj = String.format("77888999%06d", Math.abs(UUID.randomUUID().hashCode()) % 1000000);
        String email = "auditoria7." + System.nanoTime() + "@adv.com";

        // 1. Registrar escritorio informando IP de origem
        MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register")
                        .header("X-Forwarded-For", "198.51.100.1, 10.0.0.1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "razaoSocial": "Escritorio Auditoria V7",
                                  "cnpj": "%s",
                                  "adminNome": "Dra. Iasmin",
                                  "adminEmail": "%s",
                                  "adminSenha": "senhaSegura123"
                                }
                                """.formatted(cnpj, email)))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode regJson = objectMapper.readTree(regRes.getResponse().getContentAsString());
        String token = regJson.get("accessToken").asText();
        String adminId = regJson.get("usuarioId").asText();
        String escritorioId = regJson.get("escritorio").get("id").asText();

        // Conferir plano INICIAL e ip_criacao gravados no MySQL
        Map<String, Object> escRow = jdbcTemplate.queryForMap(
                "SELECT plano, ip_criacao FROM escritorios WHERE id = ?", escritorioId);
        assertThat(escRow.get("plano")).isEqualTo("INICIAL");
        assertThat(escRow.get("ip_criacao")).isEqualTo("198.51.100.1");

        // 2. CRIAR cliente a partir do IP 203.0.113.10
        String cpf = String.format("%011d", Math.abs(UUID.randomUUID().hashCode()) % 1000000000L);
        MvcResult cliRes = mockMvc.perform(post("/api/v1/clientes")
                        .header("Authorization", "Bearer " + token)
                        .header("X-Forwarded-For", "203.0.113.10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tipoPessoa": "PF",
                                  "nomeRazaoSocial": "Cliente Rastreio V7",
                                  "cpfCnpj": "%s"
                                }
                                """.formatted(cpf)))
                .andExpect(status().isCreated())
                .andReturn();
        String clienteId = objectMapper.readTree(cliRes.getResponse().getContentAsString()).get("id").asText();

        Map<String, Object> aposCriar = jdbcTemplate.queryForMap("""
                SELECT criado_por_id, ip_criacao, atualizado_por_id, ip_atualizacao,
                       excluido_em, excluido_por_id, ip_exclusao
                FROM clientes WHERE id = ?
                """, clienteId);
        assertThat(aposCriar.get("criado_por_id")).isEqualTo(adminId);
        assertThat(aposCriar.get("ip_criacao")).isEqualTo("203.0.113.10");
        assertThat(aposCriar.get("atualizado_por_id")).isEqualTo(adminId);
        assertThat(aposCriar.get("ip_atualizacao")).isEqualTo("203.0.113.10");
        assertThat(aposCriar.get("excluido_em")).isNull();
        assertThat(aposCriar.get("excluido_por_id")).isNull();
        assertThat(aposCriar.get("ip_exclusao")).isNull();

        // 3. ALTERAR cliente a partir do IP 198.51.100.25
        mockMvc.perform(put("/api/v1/clientes/{id}", clienteId)
                        .header("Authorization", "Bearer " + token)
                        .header("X-Forwarded-For", "198.51.100.25")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tipoPessoa": "PF",
                                  "nomeRazaoSocial": "Cliente Rastreio V7 Editado",
                                  "cpfCnpj": "%s"
                                }
                                """.formatted(cpf)))
                .andExpect(status().isOk());

        Map<String, Object> aposAlterar = jdbcTemplate.queryForMap("""
                SELECT criado_por_id, ip_criacao, atualizado_por_id, ip_atualizacao,
                       excluido_em, excluido_por_id, ip_exclusao
                FROM clientes WHERE id = ?
                """, clienteId);
        assertThat(aposAlterar.get("criado_por_id")).isEqualTo(adminId);
        assertThat(aposAlterar.get("ip_criacao")).isEqualTo("203.0.113.10");
        assertThat(aposAlterar.get("atualizado_por_id")).isEqualTo(adminId);
        assertThat(aposAlterar.get("ip_atualizacao")).isEqualTo("198.51.100.25");
        assertThat(aposAlterar.get("excluido_em")).isNull();

        // 4. APAGAR (soft delete) cliente a partir do IP 192.0.2.99
        mockMvc.perform(delete("/api/v1/clientes/{id}", clienteId)
                        .header("Authorization", "Bearer " + token)
                        .header("X-Forwarded-For", "192.0.2.99"))
                .andExpect(status().isNoContent());

        Map<String, Object> aposApagar = jdbcTemplate.queryForMap("""
                SELECT criado_por_id, ip_criacao, atualizado_por_id, ip_atualizacao,
                       excluido_em, excluido_por_id, ip_exclusao
                FROM clientes WHERE id = ?
                """, clienteId);
        assertThat(aposApagar.get("criado_por_id")).isEqualTo(adminId);
        assertThat(aposApagar.get("ip_criacao")).isEqualTo("203.0.113.10");
        assertThat(aposApagar.get("atualizado_por_id")).isEqualTo(adminId);
        assertThat(aposApagar.get("ip_atualizacao")).isEqualTo("192.0.2.99");
        assertThat(aposApagar.get("excluido_em")).isNotNull();
        assertThat(aposApagar.get("excluido_por_id")).isEqualTo(adminId);
        assertThat(aposApagar.get("ip_exclusao")).isEqualTo("192.0.2.99");
    }
}
