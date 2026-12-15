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

import java.util.Locale;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class RhAvancadoEAuditoriaIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void deveRegistrarReajusteOcorrenciasFecharFolhaParaFinanceiroEAuditar() throws Exception {
        String tokenA = registrar("Escritorio RH5 A", "rh5a." + System.nanoTime() + "@adv.com");
        String tokenB = registrar("Escritorio RH5 B", "rh5b." + System.nanoTime() + "@adv.com");

        // 1. Obter tipos de vinculo CLT e TERCEIRO_PJ do Escritorio A
        MvcResult tvRes = mockMvc.perform(get("/api/v1/rh/tipos-vinculo")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andReturn();
        String cltId = null;
        String pjId = null;
        for (JsonNode n : objectMapper.readTree(tvRes.getResponse().getContentAsString())) {
            if ("CLT".equals(n.get("codigo").asText())) cltId = n.get("id").asText();
            if ("TERCEIRO_PJ".equals(n.get("codigo").asText())) pjId = n.get("id").asText();
        }
        assertThat(cltId).isNotNull();
        assertThat(pjId).isNotNull();

        // 2. Criar 1 funcionario CLT (R$ 4.000) e 1 terceiro PJ (R$ 6.000)
        String funcCltId = criarFuncionario(tokenA, cltId, "Carla CLT", 4000.00, 5);
        String funcPjId = criarFuncionario(tokenA, pjId, "Diego PJ", 6000.00, 10);

        // 3. Registrar reajuste salarial para Carla CLT: 4.000 -> 4.500
        mockMvc.perform(post("/api/v1/rh/funcionarios/{id}/reajustes", funcCltId)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "valorNovo": 4500.00,
                                  "dataVigencia": "2026-12-01",
                                  "motivo": "Promocao anual"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.valorAnterior").value(4000.00))
                .andExpect(jsonPath("$.valorNovo").value(4500.00));

        mockMvc.perform(get("/api/v1/rh/funcionarios/{id}/historico-remuneracao", funcCltId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // 4. Registrar ocorrencia BONUS (R$ 500) em dez/2026 para Carla CLT + ocorrencia FERIAS para Diego PJ
        mockMvc.perform(post("/api/v1/rh/funcionarios/{id}/ocorrencias", funcCltId)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tipo": "BONUS",
                                  "dataInicio": "2026-12-10",
                                  "valorImpacto": 500.00,
                                  "observacoes": "Meta alcancada"
                                }
                                """))
                .andExpect(status().isCreated());

        MvcResult feriasRes = mockMvc.perform(post("/api/v1/rh/funcionarios/{id}/ocorrencias", funcPjId)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tipo": "FERIAS",
                                  "dataInicio": "2026-12-15",
                                  "dataFim": "2026-12-25",
                                  "observacoes": "Recesso"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String feriasId = objectMapper.readTree(feriasRes.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(get("/api/v1/rh/funcionarios/{id}/ocorrencias", funcCltId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // Aprovar ferias (muda status do funcionario para FERIAS) e depois concluir (volta para ATIVO)
        mockMvc.perform(patch("/api/v1/rh/ocorrencias/{id}/status?status=APROVADA", feriasId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APROVADA"));
        mockMvc.perform(patch("/api/v1/rh/ocorrencias/{id}/status?status=CONCLUIDA", feriasId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONCLUIDA"));

        // 5. Fechamento de Folha (dez/2026) -> Gera Contas a Pagar (4500+500 = 5000 + 6000 = 11000)
        mockMvc.perform(post("/api/v1/rh/folha/gerar-contas-pagar")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "competencia": "2026-12-01", "dataVencimentoPadrao": "2027-01-05" }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.contasGeradas").value(2))
                .andExpect(jsonPath("$.ignoradasJaExistentes").value(0))
                .andExpect(jsonPath("$.valorTotalGerado").value(11000.00));

        // Rodar 2a vez na mesma competencia -> idempotente (0 geradas, 2 ignoradas)
        mockMvc.perform(post("/api/v1/rh/folha/gerar-contas-pagar")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "competencia": "2026-12-01" }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.contasGeradas").value(0))
                .andExpect(jsonPath("$.ignoradasJaExistentes").value(2));

        // 6. Consultar trilha de Auditoria (LGPD) no Escritorio A e isolamento no Escritorio B
        mockMvc.perform(get("/api/v1/auditoria").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3)); // reajuste + 2 fechamentos

        mockMvc.perform(get("/api/v1/auditoria?entidade=FUNCIONARIO").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].acao").value("REAJUSTE_SALARIAL"));

        mockMvc.perform(get("/api/v1/auditoria").header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    private String registrar(String razao, String email) throws Exception {
        String cnpj = String.format("66777888%06d", Math.abs(UUID.randomUUID().hashCode()) % 1000000);
        MvcResult res = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "razaoSocial": "%s",
                                  "cnpj": "%s",
                                  "adminNome": "Socio RH",
                                  "adminEmail": "%s",
                                  "adminSenha": "senhaSegura123"
                                }
                                """.formatted(razao, cnpj, email)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asText();
    }

    private String criarFuncionario(String token, String tvId, String nome, double salario, int diaPag) throws Exception {
        String cpf = String.format("%011d", Math.abs(UUID.randomUUID().hashCode()) % 1000000000L);
        String body = String.format(Locale.US, """
                {
                  "tipoVinculoId": "%s",
                  "nomeCompleto": "%s",
                  "cpfCnpj": "%s",
                  "dataAdmissao": "2026-01-10",
                  "remuneracaoBase": %.2f,
                  "diaPagamento": %d
                }
                """, tvId, nome, cpf, salario, diaPag);
        MvcResult res = mockMvc.perform(post("/api/v1/rh/funcionarios")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asText();
    }
}
