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

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class MultiTenantAndRbacIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void deveIsolarTenantsValidarRbacEDocumentarSwagger() throws Exception {
        String suffixA = UUID.randomUUID().toString().substring(0, 6).replaceAll("[^0-9]", "1");
        String suffixB = UUID.randomUUID().toString().substring(0, 6).replaceAll("[^0-9]", "2");
        String cnpjA = String.format("11222333%06d", Math.abs(UUID.randomUUID().hashCode()) % 1000000);
        String cnpjB = String.format("44555666%06d", Math.abs(UUID.randomUUID().hashCode()) % 1000000);
        String emailA = "socio." + suffixA + "." + System.nanoTime() + "@silvaadv.com.br";
        String emailB = "socio." + suffixB + "." + System.nanoTime() + "@souzaadv.com.br";

        // 1. Cadastrar Escritorio A (Tenant A)
        String regA = """
                {
                  "razaoSocial": "Silva & Associados Advocacia",
                  "nomeFantasia": "Silva Adv",
                  "cnpj": "%s",
                  "oabSociedade": "OAB/SP 12345",
                  "adminNome": "Dr. Carlos Silva",
                  "adminEmail": "%s",
                  "adminSenha": "senhaSegura123"
                }
                """.formatted(cnpjA, emailA);

        MvcResult resA = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(regA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.grupos[0]").value("Socio Administrador"))
                .andReturn();

        String tokenA = objectMapper.readTree(resA.getResponse().getContentAsString()).get("accessToken").asText();

        // 2. Cadastrar Escritorio B (Tenant B)
        String regB = """
                {
                  "razaoSocial": "Souza Juridico Ltda",
                  "cnpj": "%s",
                  "adminNome": "Dra. Ana Souza",
                  "adminEmail": "%s",
                  "adminSenha": "senhaSegura123"
                }
                """.formatted(cnpjB, emailB);

        MvcResult resB = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(regB))
                .andExpect(status().isCreated())
                .andReturn();

        String tokenB = objectMapper.readTree(resB.getResponse().getContentAsString()).get("accessToken").asText();

        // 3. Buscar tipos de vinculo semeados no Escritorio A e pegar o CLT
        MvcResult tvRes = mockMvc.perform(get("/api/v1/rh/tipos-vinculo")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode tvArray = objectMapper.readTree(tvRes.getResponse().getContentAsString());
        assertThat(tvArray.size()).isGreaterThanOrEqualTo(6);
        String cltId = null;
        for (JsonNode node : tvArray) {
            if ("CLT".equals(node.get("codigo").asText())) {
                cltId = node.get("id").asText();
                break;
            }
        }
        assertThat(cltId).isNotNull();

        // 4. Criar Funcionario CLT no Escritorio A
        String cpf = String.format("%011d", Math.abs(UUID.randomUUID().hashCode()) % 1000000000L);
        String funcReq = """
                {
                  "tipoVinculoId": "%s",
                  "nomeCompleto": "Mariana Costa",
                  "cpfCnpj": "%s",
                  "oabNumero": "456789",
                  "oabUf": "SP",
                  "dataAdmissao": "2026-01-15",
                  "remuneracaoBase": 7500.00,
                  "diaPagamento": 5
                }
                """.formatted(cltId, cpf);

        mockMvc.perform(post("/api/v1/rh/funcionarios")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(funcReq))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nomeCompleto").value("Mariana Costa"))
                .andExpect(jsonPath("$.remuneracaoBase").value(7500.00));

        // 5. Verificar isolamento Multi-Tenant: Escritorio A ve 1, Escritorio B ve 0
        mockMvc.perform(get("/api/v1/rh/funcionarios")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/v1/rh/funcionarios")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // 6. Verificar RBAC: criar usuario no grupo Advogado (sem permissao de RH) -> 403 ao listar funcionarios
        MvcResult gruposRes = mockMvc.perform(get("/api/v1/grupos")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andReturn();

        String grupoAdvId = null;
        for (JsonNode g : objectMapper.readTree(gruposRes.getResponse().getContentAsString())) {
            if ("Advogado".equals(g.get("nome").asText())) {
                grupoAdvId = g.get("id").asText();
                break;
            }
        }
        assertThat(grupoAdvId).isNotNull();

        String advEmail = "adv." + System.nanoTime() + "@silvaadv.com.br";
        String userReq = """
                {
                  "nome": "Joao Advogado",
                  "email": "%s",
                  "senha": "senhaSegura123",
                  "grupoIds": ["%s"]
                }
                """.formatted(advEmail, grupoAdvId);

        mockMvc.perform(post("/api/v1/usuarios")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userReq))
                .andExpect(status().isCreated());

        MvcResult loginAdvRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "senha": "senhaSegura123" }
                                """.formatted(advEmail)))
                .andExpect(status().isOk())
                .andReturn();

        String tokenAdv = objectMapper.readTree(loginAdvRes.getResponse().getContentAsString()).get("accessToken").asText();

        mockMvc.perform(get("/api/v1/rh/funcionarios")
                        .header("Authorization", "Bearer " + tokenAdv))
                .andExpect(status().isForbidden());

        // 7. Verificar Swagger OpenAPI JSON disponivel
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Projeto Advogado API — SaaS Gestao de Escritorio de Advocacia"));
    }
}
