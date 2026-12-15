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
class CoberturaCompletaApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void deveCobrirFluxosDeIamRhClientesContratosFinanceiroEExcecoes() throws Exception {
        String cnpj = String.format("88999111%06d", Math.abs(UUID.randomUUID().hashCode()) % 1000000);
        String adminEmail = "full." + System.nanoTime() + "@escritorio.com.br";
        String token = registrar(cnpj, adminEmail);

        // --- IAM: /me, /permissoes, /grupos CRUD, /usuarios CRUD + excecoes PERMITIR/NEGAR ---
        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(adminEmail));

        mockMvc.perform(get("/api/v1/permissoes").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(26));

        MvcResult grupoRes = mockMvc.perform(post("/api/v1/grupos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Controladoria",
                                  "descricao": "Equipe de controle",
                                  "codigosPermissoes": ["CLIENTE:LER", "CONTRATO:LER"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String grupoId = idOf(grupoRes);

        mockMvc.perform(get("/api/v1/grupos/{id}", grupoId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Controladoria"));

        mockMvc.perform(put("/api/v1/grupos/{id}", grupoId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Controladoria Juridica",
                                  "descricao": "Atualizado",
                                  "ativo": true,
                                  "codigosPermissoes": ["CLIENTE:LER", "CONTRATO:LER", "FUNCIONARIO:LER"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Controladoria Juridica"));

        String userEmail = "colab." + System.nanoTime() + "@escritorio.com.br";
        MvcResult userRes = mockMvc.perform(post("/api/v1/usuarios")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Colaborador Teste",
                                  "email": "%s",
                                  "senha": "senha123",
                                  "grupoIds": ["%s"]
                                }
                                """.formatted(userEmail, grupoId)))
                .andExpect(status().isCreated())
                .andReturn();
        String userId = idOf(userRes);

        mockMvc.perform(get("/api/v1/usuarios").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/usuarios/{id}", userId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/v1/usuarios/{id}", userId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "nome": "Colaborador Atualizado", "ativo": true, "grupoIds": ["%s"] }
                                """.formatted(grupoId)))
                .andExpect(status().isOk());

        // Excecoes PERMITIR e NEGAR
        mockMvc.perform(post("/api/v1/usuarios/{id}/permissoes-override", userId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "codigoPermissao": "PROCESSO:LER", "efeito": "PERMITIR" }
                                """))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/usuarios/{id}/permissoes-override", userId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "codigoPermissao": "FUNCIONARIO:LER", "efeito": "NEGAR" }
                                """))
                .andExpect(status().isOk());

        // Login do colaborador para exercitar PermissionResolver com PERMITIR/NEGAR
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "senha": "senha123" }
                                """.formatted(userEmail)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.permissions").isArray());

        // --- RH: TipoVinculo, Departamento, Cargo, Funcionario CRUD + Desligar ---
        MvcResult tvRes = mockMvc.perform(post("/api/v1/rh/tipos-vinculo")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "codigo": "CONSULTOR", "nome": "Consultor Externo", "geraFolhaClt": false, "exigeNf": true }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String tvId = idOf(tvRes);

        MvcResult depRes = mockMvc.perform(post("/api/v1/rh/departamentos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "nome": "Contencioso Civel", "descricao": "Area civel" }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String depId = idOf(depRes);
        mockMvc.perform(get("/api/v1/rh/departamentos").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        MvcResult cargoRes = mockMvc.perform(post("/api/v1/rh/cargos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "nome": "Advogado Senior", "nivel": "SENIOR", "descricao": "Lideranca tecnica" }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String cargoId = idOf(cargoRes);
        mockMvc.perform(get("/api/v1/rh/cargos").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        String cpfFunc = String.format("%011d", Math.abs(UUID.randomUUID().hashCode()) % 1000000000L);
        MvcResult funcRes = mockMvc.perform(post("/api/v1/rh/funcionarios")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tipoVinculoId": "%s",
                                  "departamentoId": "%s",
                                  "cargoId": "%s",
                                  "nomeCompleto": "Rafael Mendes",
                                  "cpfCnpj": "%s",
                                  "dataAdmissao": "2026-02-01",
                                  "remuneracaoBase": 9000.00
                                }
                                """.formatted(tvId, depId, cargoId, cpfFunc)))
                .andExpect(status().isCreated())
                .andReturn();
        String funcId = idOf(funcRes);

        mockMvc.perform(get("/api/v1/rh/funcionarios/{id}", funcId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/rh/funcionarios?status=ATIVO").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/rh/funcionarios?tipoVinculoId={tv}", tvId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/v1/rh/funcionarios/{id}", funcId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tipoVinculoId": "%s",
                                  "departamentoId": "%s",
                                  "cargoId": "%s",
                                  "nomeCompleto": "Rafael Mendes Junior",
                                  "cpfCnpj": "%s",
                                  "dataAdmissao": "2026-02-01",
                                  "remuneracaoBase": 9500.00
                                }
                                """.formatted(tvId, depId, cargoId, cpfFunc)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/rh/funcionarios/{id}/desligar", funcId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "dataDemissao": "2026-12-01", "observacoes": "Encerramento amigavel" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DESLIGADO"));

        // --- Clientes & Contratos CRUD ---
        String cpfCli = String.format("%011d", Math.abs(UUID.randomUUID().hashCode()) % 1000000000L);
        MvcResult cliRes = mockMvc.perform(post("/api/v1/clientes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "tipoPessoa": "PF", "nomeRazaoSocial": "Joana Lima", "cpfCnpj": "%s" }
                                """.formatted(cpfCli)))
                .andExpect(status().isCreated())
                .andReturn();
        String cliId = idOf(cliRes);

        mockMvc.perform(get("/api/v1/clientes/{id}", cliId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/clientes?status=ATIVO").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/v1/clientes/{id}", cliId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "tipoPessoa": "PF", "nomeRazaoSocial": "Joana Lima Silva", "cpfCnpj": "%s" }
                                """.formatted(cpfCli)))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/clientes/{id}/status?status=PROSPECTO", cliId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PROSPECTO"));

        MvcResult ctrRes = mockMvc.perform(post("/api/v1/contratos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "numeroContrato": "CTR-FULL-01",
                                  "tipoContrato": "HONORARIOS_CLIENTE",
                                  "clienteId": "%s",
                                  "titulo": "Consultoria Trabalhista",
                                  "modalidadeCobranca": "FIXO_MENSAL",
                                  "valorTotal": 2000.00,
                                  "dataInicio": "2026-12-01"
                                }
                                """.formatted(cliId)))
                .andExpect(status().isCreated())
                .andReturn();
        String ctrId = idOf(ctrRes);

        mockMvc.perform(get("/api/v1/contratos/{id}", ctrId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/contratos?clienteId={id}", cliId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/v1/contratos/{id}", ctrId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "numeroContrato": "CTR-FULL-01",
                                  "tipoContrato": "HONORARIOS_CLIENTE",
                                  "clienteId": "%s",
                                  "titulo": "Consultoria Trabalhista Atualizada",
                                  "modalidadeCobranca": "FIXO_MENSAL",
                                  "valorTotal": 2400.00,
                                  "dataInicio": "2026-12-01"
                                }
                                """.formatted(cliId)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/contratos/{id}/parcelas", ctrId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/v1/contratos/{id}/status?status=SUSPENSO", ctrId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUSPENSO"));
        mockMvc.perform(delete("/api/v1/contratos/{id}", ctrId).header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/v1/clientes/{id}", cliId).header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        // --- Financeiro: Fornecedor, ContaBancaria, Categoria, CentroCusto, Parcial, Cancelar, Movimentacoes ---
        String cnpjForn = String.format("99888777%06d", Math.abs(UUID.randomUUID().hashCode()) % 1000000);
        MvcResult fornRes = mockMvc.perform(post("/api/v1/financeiro/fornecedores")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "razaoSocial": "Imobiliaria Central Ltda", "cpfCnpj": "%s", "email": "fin@imob.com" }
                                """.formatted(cnpjForn)))
                .andExpect(status().isCreated())
                .andReturn();
        String fornId = idOf(fornRes);
        mockMvc.perform(get("/api/v1/financeiro/fornecedores").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        MvcResult cbRes = mockMvc.perform(post("/api/v1/financeiro/contas-bancarias")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "nome": "Banco Itau Empresas", "bancoCodigo": "341", "tipo": "CORRENTE", "saldoInicial": 1000.00 }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String cbId = idOf(cbRes);

        MvcResult catRes = mockMvc.perform(post("/api/v1/financeiro/categorias")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "codigo": "2.99", "nome": "Despesas Diversas", "tipo": "DESPESA" }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String catId = idOf(catRes);

        MvcResult ccRes = mockMvc.perform(post("/api/v1/financeiro/centros-custo")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "codigo": "CC-ADM", "nome": "Administrativo" }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String ccId = idOf(ccRes);
        mockMvc.perform(get("/api/v1/financeiro/centros-custo").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        MvcResult cpRes = mockMvc.perform(post("/api/v1/financeiro/contas-pagar")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fornecedorId": "%s",
                                  "categoriaId": "%s",
                                  "centroCustoId": "%s",
                                  "descricao": "Condominio Dezembro",
                                  "valorOriginal": 500.00,
                                  "dataVencimento": "2026-12-20"
                                }
                                """.formatted(fornId, catId, ccId)))
                .andExpect(status().isCreated())
                .andReturn();
        String cpId = idOf(cpRes);

        mockMvc.perform(get("/api/v1/financeiro/contas-pagar/{id}", cpId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/v1/financeiro/contas-pagar/{id}", cpId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fornecedorId": "%s",
                                  "categoriaId": "%s",
                                  "centroCustoId": "%s",
                                  "descricao": "Condominio Dezembro Corrigido",
                                  "valorOriginal": 520.00,
                                  "dataVencimento": "2026-12-22"
                                }
                                """.formatted(fornId, catId, ccId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.descricao").value("Condominio Dezembro Corrigido"));
        mockMvc.perform(get("/api/v1/financeiro/contas-pagar?status=PENDENTE").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        // Baixa parcial + PATCH cancelar + DELETE soft-delete
        mockMvc.perform(post("/api/v1/financeiro/contas-pagar/{id}/baixar", cpId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "contaBancariaId": "%s", "dataPagamento": "2026-12-14", "valorPago": 200.00 }
                                """.formatted(cbId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PARCIAL"));

        mockMvc.perform(patch("/api/v1/financeiro/contas-pagar/{id}/cancelar", cpId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADO"));
        mockMvc.perform(delete("/api/v1/financeiro/contas-pagar/{id}", cpId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        // CRUD completo de Conta a Receber (POST, GET /{id}, PUT, PATCH cancelar, DELETE)
        MvcResult crCrudRes = mockMvc.perform(post("/api/v1/financeiro/contas-receber")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "categoriaId": "%s", "descricao": "Honorario Avulso", "valorOriginal": 800.00, "dataVencimento": "2026-12-28" }
                                """.formatted(catId)))
                .andExpect(status().isCreated())
                .andReturn();
        String crCrudId = idOf(crCrudRes);
        mockMvc.perform(get("/api/v1/financeiro/contas-receber/{id}", crCrudId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/v1/financeiro/contas-receber/{id}", crCrudId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "categoriaId": "%s", "descricao": "Honorario Avulso Editado", "valorOriginal": 900.00, "dataVencimento": "2026-12-29" }
                                """.formatted(catId)))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/v1/financeiro/contas-receber/{id}/cancelar", crCrudId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADO"));
        mockMvc.perform(delete("/api/v1/financeiro/contas-receber/{id}", crCrudId).header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        // PATCH e DELETE de Usuario e Grupo customizado
        mockMvc.perform(patch("/api/v1/usuarios/{id}/ativo?ativo=false", userId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false));
        mockMvc.perform(delete("/api/v1/usuarios/{id}", userId).header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        mockMvc.perform(patch("/api/v1/grupos/{id}/ativo?ativo=false", grupoId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false));
        mockMvc.perform(delete("/api/v1/grupos/{id}", grupoId).header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/financeiro/contas-receber").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/financeiro/contas-receber?status=PENDENTE").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/financeiro/movimentacoes").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        // --- GlobalExceptionHandler: 400, 401, 404, 409, 422 ---
        mockMvc.perform(post("/api/v1/clientes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "senha": "senhaErrada" }
                                """.formatted(adminEmail)))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/clientes/{id}", UUID.randomUUID())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/v1/rh/departamentos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "nome": "Contencioso Civel" }
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/v1/contratos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "numeroContrato": "CTR-SEM-CLIENTE",
                                  "tipoContrato": "HONORARIOS_CLIENTE",
                                  "titulo": "Sem cliente",
                                  "modalidadeCobranca": "EXITO",
                                  "dataInicio": "2026-12-14"
                                }
                                """))
                .andExpect(status().isUnprocessableContent());
    }

    private String registrar(String cnpj, String email) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "razaoSocial": "Escritorio Cobertura Total",
                                  "cnpj": "%s",
                                  "adminNome": "Admin Full",
                                  "adminEmail": "%s",
                                  "adminSenha": "senhaSegura123"
                                }
                                """.formatted(cnpj, email)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asText();
    }

    private String idOf(MvcResult res) throws Exception {
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asText();
    }
}
