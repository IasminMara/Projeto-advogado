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
class FinanceiroFluxoCaixaIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void deveLancarBaixarContasEConsolidarFluxoDeCaixaComIsolamentoMultiTenant() throws Exception {
        String tokenA = registrarEscritorio("Escritorio Fin A", "fina." + System.nanoTime() + "@adv.com");
        String tokenB = registrarEscritorio("Escritorio Fin B", "finb." + System.nanoTime() + "@adv.com");

        // 1. Obter Conta Bancaria e Categorias semeadas automaticamente no onboarding
        MvcResult cbRes = mockMvc.perform(get("/api/v1/financeiro/contas-bancarias")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andReturn();
        String contaBancariaId = objectMapper.readTree(cbRes.getResponse().getContentAsString()).get(0).get("id").asText();

        MvcResult catRecRes = mockMvc.perform(get("/api/v1/financeiro/categorias?tipo=RECEITA")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andReturn();
        String catReceitaId = objectMapper.readTree(catRecRes.getResponse().getContentAsString()).get(0).get("id").asText();

        MvcResult catDespRes = mockMvc.perform(get("/api/v1/financeiro/categorias?tipo=DESPESA")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andReturn();
        String catDespesaId = objectMapper.readTree(catDespRes.getResponse().getContentAsString()).get(0).get("id").asText();

        // 2. Lancar Conta a Receber (R$ 5.000,00) e dar baixa de recebimento
        MvcResult crRes = mockMvc.perform(post("/api/v1/financeiro/contas-receber")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "categoriaId": "%s",
                                  "descricao": "Honorarios Contrato 001",
                                  "valorOriginal": 5000.00,
                                  "dataVencimento": "2026-12-15"
                                }
                                """.formatted(catReceitaId)))
                .andExpect(status().isCreated())
                .andReturn();
        String crId = objectMapper.readTree(crRes.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(post("/api/v1/financeiro/contas-receber/{id}/receber", crId)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "contaBancariaId": "%s",
                                  "dataRecebimento": "2026-12-15",
                                  "valorRecebido": 5000.00
                                }
                                """.formatted(contaBancariaId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RECEBIDO"));

        // 3. Lancar Conta a Pagar #1 (Aluguel R$ 1.200,00) e baixar
        MvcResult cp1Res = mockMvc.perform(post("/api/v1/financeiro/contas-pagar")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "categoriaId": "%s",
                                  "descricao": "Aluguel Sala Comercial",
                                  "valorOriginal": 1200.00,
                                  "dataVencimento": "2026-12-16"
                                }
                                """.formatted(catDespesaId)))
                .andExpect(status().isCreated())
                .andReturn();
        String cp1Id = objectMapper.readTree(cp1Res.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(post("/api/v1/financeiro/contas-pagar/{id}/baixar", cp1Id)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "contaBancariaId": "%s",
                                  "dataPagamento": "2026-12-16",
                                  "valorPago": 1200.00
                                }
                                """.formatted(contaBancariaId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAGO"));

        // 4. Lancar Conta a Pagar #2 (Energia R$ 300,00) PENDENTE (previsto no fluxo de caixa)
        mockMvc.perform(post("/api/v1/financeiro/contas-pagar")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "categoriaId": "%s",
                                  "descricao": "Conta de Energia",
                                  "valorOriginal": 300.00,
                                  "dataVencimento": "2026-12-20"
                                }
                                """.formatted(catDespesaId)))
                .andExpect(status().isCreated());

        // 5. Consultar Fluxo de Caixa Realizado + Projetado do Escritorio A
        MvcResult fcRes = mockMvc.perform(get("/api/v1/financeiro/fluxo-caixa?inicio=2026-12-01&fim=2026-12-31")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saldoAtualContas").value(3800.00))
                .andExpect(jsonPath("$.totalEntradasRealizadas").value(5000.00))
                .andExpect(jsonPath("$.totalSaidasRealizadas").value(1200.00))
                .andExpect(jsonPath("$.saldoRealizadoPeriodo").value(3800.00))
                .andExpect(jsonPath("$.totalAPagarPrevisto").value(300.00))
                .andExpect(jsonPath("$.saldoProjetadoFinal").value(3500.00))
                .andReturn();

        JsonNode linhaDoTempo = objectMapper.readTree(fcRes.getResponse().getContentAsString()).get("linhaDoTempo");
        assertThat(linhaDoTempo.size()).isEqualTo(3);

        // 6. Verificar isolamento Multi-Tenant no Escritorio B
        mockMvc.perform(get("/api/v1/financeiro/contas-pagar").header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/v1/financeiro/fluxo-caixa?inicio=2026-12-01&fim=2026-12-31")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saldoAtualContas").value(0));
    }

    private String registrarEscritorio(String razao, String email) throws Exception {
        String cnpj = String.format("33444555%06d", Math.abs(UUID.randomUUID().hashCode()) % 1000000);
        MvcResult res = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "razaoSocial": "%s",
                                  "cnpj": "%s",
                                  "adminNome": "Socio Admin",
                                  "adminEmail": "%s",
                                  "adminSenha": "senhaSegura123"
                                }
                                """.formatted(razao, cnpj, email)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asText();
    }
}
