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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class MerV2CompletoIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void deveExercitarTodasAsEntidadesNovasDoMerV2EValidacaoRealCpfCnpj() throws Exception {
        // 1. Rejeitar CNPJ matematicamente invalido no cadastro (422 Unprocessable Content)
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "razaoSocial": "Escritorio Invalido",
                                  "cnpj": "11222333000100",
                                  "adminNome": "Teste",
                                  "adminEmail": "inv@adv.com",
                                  "adminSenha": "senhaSegura123"
                                }
                                """))
                .andExpect(status().is(422));

        // 2. Registrar escritorio valido e testar Refresh Token (rotacao + logout + revogacao)
        String cnpjEsc = TestDocumentoHelper.gerarCnpjValido();
        String email = "merv2." + System.nanoTime() + "@adv.com";
        MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "razaoSocial": "Escritorio MER v2 Completo",
                                  "cnpj": "%s",
                                  "adminNome": "Dra. Iasmin",
                                  "adminEmail": "%s",
                                  "adminSenha": "senhaSegura123"
                                }
                                """.formatted(cnpjEsc, email)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andReturn();
        JsonNode regJson = objectMapper.readTree(regRes.getResponse().getContentAsString());
        String refreshInicial = regJson.get("refreshToken").asString();

        // Renovar token via /auth/refresh
        MvcResult refRes = mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "refreshToken": "%s", "dispositivo": "Flutter Android" }
                                """.formatted(refreshInicial)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andReturn();
        JsonNode refJson = objectMapper.readTree(refRes.getResponse().getContentAsString());
        String token = refJson.get("accessToken").asString();
        String refreshNovo = refJson.get("refreshToken").asString();
        assertThat(refreshNovo).isNotEqualTo(refreshInicial);

        // Tentar reusar o refresh token antigo ja rotacionado -> 401
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "refreshToken": "%s" }
                                """.formatted(refreshInicial)))
                .andExpect(status().isUnauthorized());

        // 3. Cliente PJ com rgIe + ClienteContatos (CRUD)
        String cnpjCli = TestDocumentoHelper.gerarCnpjValido();
        MvcResult cliRes = mockMvc.perform(post("/api/v1/clientes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tipoPessoa": "PJ",
                                  "nomeRazaoSocial": "Construtora Horizonte Ltda",
                                  "cpfCnpj": "%s",
                                  "rgIe": "123.456.789.000",
                                  "observacoes": "Cliente corporativo prioritario"
                                }
                                """.formatted(cnpjCli)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rgIe").value("123.456.789.000"))
                .andReturn();
        String clienteId = idOf(cliRes);

        MvcResult contatoRes = mockMvc.perform(post("/api/v1/clientes/{id}/contatos", clienteId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Fernanda Financeiro",
                                  "cargoFuncao": "FINANCEIRO",
                                  "email": "financeiro@horizonte.com.br",
                                  "whatsapp": "11999990000",
                                  "principal": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cargoFuncao").value("FINANCEIRO"))
                .andReturn();
        String contatoId = idOf(contatoRes);

        mockMvc.perform(get("/api/v1/clientes/{id}/contatos", clienteId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(put("/api/v1/clientes/{id}/contatos/{cid}", clienteId, contatoId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "nome": "Fernanda Costa", "cargoFuncao": "SOCIO", "principal": true }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cargoFuncao").value("SOCIO"));

        mockMvc.perform(delete("/api/v1/clientes/{id}/contatos/{cid}", clienteId, contatoId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        // 4. Fornecedor + Contrato vinculado a fornecedorId
        String cnpjForn = TestDocumentoHelper.gerarCnpjValido();
        MvcResult fornRes = mockMvc.perform(post("/api/v1/financeiro/fornecedores")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "razaoSocial": "Tech Cloud Juridico Ltda", "cpfCnpj": "%s" }
                                """.formatted(cnpjForn)))
                .andExpect(status().isCreated())
                .andReturn();
        String fornecedorId = idOf(fornRes);

        mockMvc.perform(post("/api/v1/contratos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "numeroContrato": "FORN-2026-001",
                                  "tipoContrato": "FORNECEDOR_SERVICO",
                                  "fornecedorId": "%s",
                                  "titulo": "Licenca de Software Juridico",
                                  "modalidadeCobranca": "FIXO_MENSAL",
                                  "valorTotal": 1200.00,
                                  "dataInicio": "2026-12-01"
                                }
                                """.formatted(fornecedorId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fornecedorId").value(fornecedorId))
                .andExpect(jsonPath("$.fornecedorNome").value("Tech Cloud Juridico Ltda"));

        // 5. Funcionario + Processo + Parte com advogado contrario + Equipe (responsaveis) + Documentos
        MvcResult tvRes = mockMvc.perform(get("/api/v1/rh/tipos-vinculo")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        String tvId = objectMapper.readTree(tvRes.getResponse().getContentAsString()).get(0).get("id").asString();

        MvcResult funcRes = mockMvc.perform(post("/api/v1/rh/funcionarios")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tipoVinculoId": "%s",
                                  "nomeCompleto": "Dr. Rafael Advogado",
                                  "cpfCnpj": "%s",
                                  "dataAdmissao": "2026-01-15",
                                  "remuneracaoBase": 5000.00
                                }
                                """.formatted(tvId, TestDocumentoHelper.gerarCpfValido())))
                .andExpect(status().isCreated())
                .andReturn();
        String funcId = idOf(funcRes);

        MvcResult procRes = mockMvc.perform(post("/api/v1/processos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "numeroCnj": "0001234-56.2026.8.26.0100",
                                  "titulo": "Acao de Cobranca MER v2",
                                  "clienteId": "%s",
                                  "areaDireito": "CIVEL"
                                }
                                """.formatted(clienteId)))
                .andExpect(status().isCreated())
                .andReturn();
        String processoId = idOf(procRes);

        mockMvc.perform(post("/api/v1/processos/{id}/partes", processoId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Reu Exemplo S/A",
                                  "papel": "REU",
                                  "advogadoNome": "Dr. Adversario",
                                  "advogadoOab": "OAB/SP 123456",
                                  "principal": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.advogadoOab").value("OAB/SP 123456"));

        MvcResult respRes = mockMvc.perform(post("/api/v1/processos/{id}/responsaveis", processoId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "funcionarioId": "%s", "papel": "RESPONSAVEL" }
                                """.formatted(funcId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.papel").value("RESPONSAVEL"))
                .andReturn();
        String respId = idOf(respRes);

        mockMvc.perform(get("/api/v1/processos/{id}/responsaveis", processoId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(delete("/api/v1/processos/{id}/responsaveis/{rid}", processoId, respId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        MvcResult docRes = mockMvc.perform(post("/api/v1/processos/{id}/documentos", processoId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nomeArquivo": "peticao-inicial.pdf",
                                  "tipoPeca": "PETICAO_INICIAL",
                                  "chaveArquivo": "processos/2026/peticao-inicial.pdf",
                                  "tipoConteudo": "application/pdf",
                                  "tamanhoEmBytes": 245760
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nomeArquivo").value("peticao-inicial.pdf"))
                .andReturn();
        String docId = idOf(docRes);

        mockMvc.perform(get("/api/v1/processos/{id}/documentos", processoId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(delete("/api/v1/processos/{id}/documentos/{did}", processoId, docId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        // 6. Tarefas (CRUD + filtro por status e responsavel)
        MvcResult tarRes = mockMvc.perform(post("/api/v1/tarefas")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clienteId": "%s",
                                  "processoId": "%s",
                                  "responsavelId": "%s",
                                  "titulo": "Protocolar procuracao assinada",
                                  "prioridade": "ALTA"
                                }
                                """.formatted(clienteId, processoId, funcId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDENTE"))
                .andReturn();
        String tarefaId = idOf(tarRes);

        mockMvc.perform(get("/api/v1/tarefas/{id}", tarefaId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/v1/tarefas/{id}", tarefaId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "responsavelId": "%s",
                                  "titulo": "Protocolar procuracao no PJe",
                                  "prioridade": "URGENTE",
                                  "status": "EM_ANDAMENTO"
                                }
                                """.formatted(funcId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EM_ANDAMENTO"));

        mockMvc.perform(patch("/api/v1/tarefas/{id}/status?status=CONCLUIDA", tarefaId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.concluidaEm").isNotEmpty());

        mockMvc.perform(get("/api/v1/tarefas?status=CONCLUIDA")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(delete("/api/v1/tarefas/{id}", tarefaId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        // 7. Notificacoes (criar, listar nao lidas, marcar lida, ler todas, remover)
        MvcResult notif1Res = mockMvc.perform(post("/api/v1/notificacoes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tipo": "PRAZO",
                                  "titulo": "Prazo fatal amanha",
                                  "mensagem": "Contestacao vence em 24h",
                                  "entidadeReferencia": "PROCESSO",
                                  "entidadeId": "%s"
                                }
                                """.formatted(processoId)))
                .andExpect(status().isCreated())
                .andReturn();
        String notif1Id = idOf(notif1Res);

        mockMvc.perform(post("/api/v1/notificacoes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "tipo": "FINANCEIRO", "titulo": "Boleto vence hoje", "mensagem": "Aluguel R$ 2.500" }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/notificacoes?apenasNaoLidas=true")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(patch("/api/v1/notificacoes/{id}/ler", notif1Id)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lida").value(true));

        mockMvc.perform(patch("/api/v1/notificacoes/ler-todas")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.marcadasComoLidas").value(1));

        mockMvc.perform(delete("/api/v1/notificacoes/{id}", notif1Id)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        // 8. Financeiro: formaPagamento (PIX) e chaveComprovante na baixa
        MvcResult catRes = mockMvc.perform(get("/api/v1/financeiro/categorias")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        String catDespId = null;
        for (JsonNode c : objectMapper.readTree(catRes.getResponse().getContentAsString())) {
            if ("DESPESA".equals(c.get("tipo").asString())) {
                catDespId = c.get("id").asString();
                break;
            }
        }
        MvcResult cbRes = mockMvc.perform(get("/api/v1/financeiro/contas-bancarias")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        String contaBancariaId = objectMapper.readTree(cbRes.getResponse().getContentAsString()).get(0).get("id").asString();

        MvcResult cpRes = mockMvc.perform(post("/api/v1/financeiro/contas-pagar")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fornecedorId": "%s",
                                  "categoriaId": "%s",
                                  "descricao": "Licenca Software",
                                  "valorOriginal": 500.00,
                                  "dataVencimento": "2026-12-20",
                                  "formaPagamento": "BOLETO"
                                }
                                """.formatted(fornecedorId, catDespId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.formaPagamento").value("BOLETO"))
                .andReturn();
        String cpId = idOf(cpRes);

        mockMvc.perform(post("/api/v1/financeiro/contas-pagar/{id}/baixar", cpId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "contaBancariaId": "%s",
                                  "dataPagamento": "2026-12-15",
                                  "valorPago": 500.00,
                                  "formaPagamento": "PIX",
                                  "chaveComprovante": "financeiro/comprovantes/pix-500.pdf"
                                }
                                """.formatted(contaBancariaId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.formaPagamento").value("PIX"))
                .andExpect(jsonPath("$.chaveComprovante").value("financeiro/comprovantes/pix-500.pdf"));

        // 9. Logout revoga refreshNovo
        mockMvc.perform(post("/api/v1/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "refreshToken": "%s" }
                                """.formatted(refreshNovo)))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "refreshToken": "%s" }
                                """.formatted(refreshNovo)))
                .andExpect(status().isUnauthorized());
    }

    private String idOf(MvcResult res) throws Exception {
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asString();
    }
}
