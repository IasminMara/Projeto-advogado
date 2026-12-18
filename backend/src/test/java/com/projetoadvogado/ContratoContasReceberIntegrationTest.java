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

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ContratoContasReceberIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void deveGerarContasAReceberAutomaticamenteAoParcelarContratoDeHonorarios() throws Exception {
        String email = "fin20." + System.nanoTime() + "@adv.com";
        MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "razaoSocial": "Escritorio Integracao Contrato Financeiro",
                                  "cnpj": "%s",
                                  "adminNome": "Dra. Iasmin",
                                  "adminEmail": "%s",
                                  "adminSenha": "senhaSegura123"
                                }
                                """.formatted(TestDocumentoHelper.gerarCnpjValido(), email)))
                .andExpect(status().isCreated())
                .andReturn();
        String token = objectMapper.readTree(regRes.getResponse().getContentAsString())
                .get("accessToken").asString();

        MvcResult cliRes = mockMvc.perform(post("/api/v1/clientes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tipoPessoa": "PF",
                                  "nomeRazaoSocial": "Lucas Honorarios Integrados",
                                  "cpfCnpj": "%s"
                                }
                                """.formatted(TestDocumentoHelper.gerarCpfValido())))
                .andExpect(status().isCreated())
                .andReturn();
        String clienteId = objectMapper.readTree(cliRes.getResponse().getContentAsString()).get("id").asString();

        MvcResult ctrRes = mockMvc.perform(post("/api/v1/contratos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "numeroContrato": "HON-20-001",
                                  "tipoContrato": "HONORARIOS_CLIENTE",
                                  "clienteId": "%s",
                                  "titulo": "Honorarios Inventario",
                                  "modalidadeCobranca": "FIXO_MENSAL",
                                  "valorTotal": 3000.00,
                                  "dataInicio": "%s"
                                }
                                """.formatted(clienteId, LocalDate.now())))
                .andExpect(status().isCreated())
                .andReturn();
        String contratoId = objectMapper.readTree(ctrRes.getResponse().getContentAsString()).get("id").asString();

        // Gerar 3 parcelas -> deve criar automaticamente 3 titulos em Contas a Receber!
        mockMvc.perform(post("/api/v1/contratos/{id}/parcelas/gerar", contratoId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "quantidadeParcelas": 3, "primeiroVencimento": "%s" }
                                """.formatted(LocalDate.now())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(3));

        MvcResult crRes = mockMvc.perform(get("/api/v1/financeiro/contas-receber")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].valorOriginal").value(1000.0))
                .andExpect(jsonPath("$[0].descricao").value("Parcela 1/3 - Honorarios Inventario"))
                .andReturn();
        String primeiraCrId = objectMapper.readTree(crRes.getResponse().getContentAsString()).get(0).get("id").asString();

        // Dar baixa (receber) na 1a parcela -> entra R$ 1.000,00 no Fluxo de Caixa!
        MvcResult cbRes = mockMvc.perform(get("/api/v1/financeiro/contas-bancarias")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        String contaBancariaId = objectMapper.readTree(cbRes.getResponse().getContentAsString()).get(0).get("id").asString();

        mockMvc.perform(post("/api/v1/financeiro/contas-receber/{id}/receber", primeiraCrId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "contaBancariaId": "%s",
                                  "dataRecebimento": "%s",
                                  "valorRecebido": 1000.00,
                                  "formaPagamento": "PIX"
                                }
                                """.formatted(contaBancariaId, LocalDate.now())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RECEBIDO"));

        mockMvc.perform(get("/api/v1/financeiro/fluxo-caixa")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalEntradasRealizadas").value(1000.0));
    }
}
