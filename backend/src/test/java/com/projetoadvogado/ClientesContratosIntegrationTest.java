package com.projetoadvogado;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ClientesContratosIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void deveCriarClienteContratoGerarParcelasComCentavosEIsolarTenants() throws Exception {
        String tokenA = registrarEscritorio("Escritorio Alfa", "alfa." + System.nanoTime() + "@adv.com");
        String tokenB = registrarEscritorio("Escritorio Beta", "beta." + System.nanoTime() + "@adv.com");

        // 1. Cadastrar Cliente PJ no Escritorio A
        String cnpjCliente = String.format("55666777%06d", Math.abs(UUID.randomUUID().hashCode()) % 1000000);
        MvcResult cliRes = mockMvc.perform(post("/api/v1/clientes")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tipoPessoa": "PJ",
                                  "nomeRazaoSocial": "Tech Comercio Ltda",
                                  "cpfCnpj": "%s",
                                  "email": "financeiro@techcomercio.com.br"
                                }
                                """.formatted(cnpjCliente)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nomeRazaoSocial").value("Tech Comercio Ltda"))
                .andReturn();

        String clienteId = objectMapper.readTree(cliRes.getResponse().getContentAsString()).get("id").asText();

        // 2. Criar Contrato de Honorarios de R$ 1.000,00
        String numeroContrato = "CTR-" + Math.abs(UUID.randomUUID().hashCode() % 100000);
        MvcResult ctrRes = mockMvc.perform(post("/api/v1/contratos")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "numeroContrato": "%s",
                                  "tipoContrato": "HONORARIOS_CLIENTE",
                                  "clienteId": "%s",
                                  "titulo": "Assessoria Juridica Empresarial",
                                  "modalidadeCobranca": "PARCELADO",
                                  "valorTotal": 1000.00,
                                  "dataInicio": "2026-12-14"
                                }
                                """.formatted(numeroContrato, clienteId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.clienteNome").value("Tech Comercio Ltda"))
                .andReturn();

        String contratoId = objectMapper.readTree(ctrRes.getResponse().getContentAsString()).get("id").asText();

        // 3. Gerar 3 parcelas (333.33 + 333.33 + 333.34 = 1000.00)
        mockMvc.perform(post("/api/v1/contratos/{id}/parcelas/gerar", contratoId)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "quantidadeParcelas": 3,
                                  "primeiroVencimento": "2027-01-10"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].valor").value(333.33))
                .andExpect(jsonPath("$[1].valor").value(333.33))
                .andExpect(jsonPath("$[2].valor").value(333.34))
                .andExpect(jsonPath("$[2].dataVencimento").value("2027-03-10"));

        // 4. Verificar isolamento Multi-Tenant: Escritorio B ve 0 clientes e 0 contratos
        mockMvc.perform(get("/api/v1/clientes").header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/v1/contratos").header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    private String registrarEscritorio(String razao, String email) throws Exception {
        String cnpj = String.format("77888999%06d", Math.abs(UUID.randomUUID().hashCode()) % 1000000);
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
