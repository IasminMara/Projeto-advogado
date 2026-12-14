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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ProcessosJuridicosIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void deveGerenciarProcessosPartesAndamentosPrazosEIsolarTenants() throws Exception {
        String tokenA = registrarEscritorio("Escritorio Proc A", "proca." + System.nanoTime() + "@adv.com");
        String tokenB = registrarEscritorio("Escritorio Proc B", "procb." + System.nanoTime() + "@adv.com");

        // 1. Criar cliente no Escritorio A
        String docCli = String.format("%011d", Math.abs(UUID.randomUUID().hashCode()) % 1000000000L);
        MvcResult cliRes = mockMvc.perform(post("/api/v1/clientes")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "tipoPessoa": "PF", "nomeRazaoSocial": "Lucas Pereira", "cpfCnpj": "%s" }
                                """.formatted(docCli)))
                .andExpect(status().isCreated())
                .andReturn();
        String clienteId = idOf(cliRes);

        // 2. Criar Processo com numero CNJ
        String cnj = String.format("%07d-12.2026.8.16.0001", Math.abs(UUID.randomUUID().hashCode()) % 9999999);
        MvcResult procRes = mockMvc.perform(post("/api/v1/processos")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "numeroCnj": "%s",
                                  "titulo": "Acao de Indenizacao por Danos Morais",
                                  "clienteId": "%s",
                                  "areaDireito": "CIVEL",
                                  "tribunal": "TJPR",
                                  "varaOrgao": "3a Vara Civel",
                                  "comarca": "Curitiba",
                                  "uf": "pr",
                                  "faseAtual": "INICIAL",
                                  "valorCausa": 50000.00,
                                  "riscoPerda": "POSSIVEL",
                                  "dataDistribuicao": "2026-12-10",
                                  "segredoJustica": false
                                }
                                """.formatted(cnj, clienteId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.uf").value("PR"))
                .andExpect(jsonPath("$.clienteNome").value("Lucas Pereira"))
                .andReturn();
        String processoId = idOf(procRes);

        // Duplicidade de numero CNJ -> 409
        mockMvc.perform(post("/api/v1/processos")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "numeroCnj": "%s",
                                  "titulo": "Duplicado",
                                  "clienteId": "%s",
                                  "areaDireito": "CIVEL"
                                }
                                """.formatted(cnj, clienteId)))
                .andExpect(status().isConflict());

        // Listagens e filtros + Atualizacao
        mockMvc.perform(get("/api/v1/processos").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(get("/api/v1/processos?status=ATIVO").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(get("/api/v1/processos?clienteId={id}", clienteId).header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(put("/api/v1/processos/{id}", processoId)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "numeroCnj": "%s",
                                  "titulo": "Acao de Indenizacao Atualizada",
                                  "clienteId": "%s",
                                  "areaDireito": "CIVEL",
                                  "faseAtual": "INSTRUCAO",
                                  "status": "ATIVO"
                                }
                                """.formatted(cnj, clienteId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.faseAtual").value("INSTRUCAO"));

        // 3. Partes
        mockMvc.perform(post("/api/v1/processos/{id}/partes", processoId)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "clienteId": "%s", "nome": "Lucas Pereira", "papel": "AUTOR", "principal": true }
                                """.formatted(clienteId)))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/processos/{id}/partes", processoId)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "nome": "Empresa Reu S/A", "cpfCnpj": "11222333000181", "papel": "REU", "principal": true }
                                """))
                .andExpect(status().isCreated());
        mockMvc.perform(get("/api/v1/processos/{id}/partes", processoId).header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // 4. Andamentos
        mockMvc.perform(post("/api/v1/processos/{id}/andamentos", processoId)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "titulo": "Peticao inicial protocolada", "descricao": "Distribuido por sorteio" }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.origem").value("MANUAL"));
        mockMvc.perform(get("/api/v1/processos/{id}/andamentos", processoId).header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // 5. Prazos / Audiencias + Agenda geral + Concluir prazo
        MvcResult prazoRes = mockMvc.perform(post("/api/v1/processos/{id}/prazos", processoId)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tipo": "AUDIENCIA",
                                  "titulo": "Audiencia de Conciliacao",
                                  "dataLimite": "2027-01-20T14:00:00Z",
                                  "prioridade": "ALTA"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDENTE"))
                .andReturn();
        String prazoId = idOf(prazoRes);

        mockMvc.perform(get("/api/v1/processos/{id}/prazos", processoId).header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(get("/api/v1/processos/prazos").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(get("/api/v1/processos/prazos?status=PENDENTE").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // Buscar processo completo (trazendo partes, andamentos e prazos)
        mockMvc.perform(get("/api/v1/processos/{id}", processoId).header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.partes.length()").value(2))
                .andExpect(jsonPath("$.andamentos.length()").value(1))
                .andExpect(jsonPath("$.prazos.length()").value(1));

        // Concluir prazo + PATCH status do processo
        mockMvc.perform(post("/api/v1/processos/prazos/{prazoId}/concluir", prazoId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONCLUIDO"));

        mockMvc.perform(patch("/api/v1/processos/{id}/status?status=SUSPENSO&faseAtual=RECURSO", processoId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUSPENSO"))
                .andExpect(jsonPath("$.faseAtual").value("RECURSO"));

        // 6. Isolamento Multi-Tenant no Escritorio B
        mockMvc.perform(get("/api/v1/processos").header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(get("/api/v1/processos/prazos").header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // 7. Arquivar processo -> 204 e depois 404 ao buscar
        mockMvc.perform(delete("/api/v1/processos/{id}", processoId).header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/processos/{id}", processoId).header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNotFound());
    }

    private String registrarEscritorio(String razao, String email) throws Exception {
        String cnpj = String.format("22333444%06d", Math.abs(UUID.randomUUID().hashCode()) % 1000000);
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

    private String idOf(MvcResult res) throws Exception {
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asText();
    }
}
