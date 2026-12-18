import 'dart:convert';
import 'dart:typed_data';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:projetoadvogado_mobile/services/api_client.dart';
import 'package:projetoadvogado_mobile/services/sessao_storage.dart';

void main() {
  test('login persiste sessao, renova automaticamente no 401 e limpa no logout', () async {
    int tentativasClientes = 0;
    bool chamouLogout = false;

    final mockHttp = MockClient((req) async {
      if (req.url.path == '/api/v1/auth/login') {
        return http.Response(
          jsonEncode({
            'accessToken': 'token-1',
            'refreshToken': 'refresh-1',
            'nome': 'Dra. Iasmin',
            'email': 'iasmin@adv.com',
            'grupos': ['Socio Administrador'],
            'escritorio': {'nomeFantasia': 'Advocacia Modelo'},
          }),
          200,
        );
      }
      if (req.url.path == '/api/v1/auth/refresh') {
        final body = jsonDecode(req.body) as Map<String, dynamic>;
        expect(body['refreshToken'], anyOf('refresh-1', 'refresh-2'));
        return http.Response(
          jsonEncode({
            'accessToken': 'token-2',
            'refreshToken': 'refresh-2',
            'nome': 'Dra. Iasmin',
            'email': 'iasmin@adv.com',
            'grupos': ['Socio Administrador'],
            'escritorio': {'nomeFantasia': 'Advocacia Modelo'},
          }),
          200,
        );
      }
      if (req.url.path == '/api/v1/clientes' && req.method == 'GET') {
        tentativasClientes++;
        if (tentativasClientes == 1) {
          // Simula accessToken expirado -> deve acionar refresh automatico
          return http.Response('{"title":"Unauthorized"}', 401);
        }
        expect(req.headers['Authorization'], 'Bearer token-2');
        return http.Response(jsonEncode([{'id': 'c1', 'nomeRazaoSocial': 'Empresa A'}]), 200);
      }
      if (req.url.path == '/api/v1/auth/logout') {
        chamouLogout = true;
        return http.Response('', 204);
      }
      return http.Response('[]', 200);
    });

    final storage = MemoriaSessaoStorage();
    final api = ProjetoAdvogadoApiClient(
      baseUrl: 'http://localhost:8080',
      httpClient: mockHttp,
      storage: storage,
    );

    // 1. Login salva tokens no storage
    await api.login(email: 'iasmin@adv.com', senha: '123');
    expect(api.isAuthenticated, isTrue);
    expect(await storage.lerRefreshToken(), 'refresh-1');

    // 2. Chamada autenticada recebe 401 -> auto-refresh -> repete com token-2
    final clientes = await api.listarClientes();
    expect(clientes, hasLength(1));
    expect(tentativasClientes, 2);
    expect(await storage.lerRefreshToken(), 'refresh-2');

    // 3. Restaurar sessao ao reabrir app usa refreshToken salvo
    final restaurada = await api.restaurarSessao();
    expect(restaurada, isNotNull);
    expect(restaurada!['nome'], 'Dra. Iasmin');

    // 4. Logout revoga no backend e limpa storage local
    await api.logout();
    expect(chamouLogout, isTrue);
    expect(api.isAuthenticated, isFalse);
    expect(await storage.lerRefreshToken(), isNull);
  });

  test('executa fluxos do Portal do Cliente (gestao pelo advogado e consulta pelo cliente)', () async {
    bool revogado = false;
    final mockHttp = MockClient((req) async {
      if (req.url.path == '/api/v1/clientes/c1/acesso-portal') {
        if (req.method == 'GET') return http.Response('', 404);
        if (req.method == 'POST') {
          return http.Response(
            jsonEncode({'usuarioId': 'u1', 'clienteId': 'c1', 'email': 'cli@mail.com', 'ativo': true}),
            201,
          );
        }
        if (req.method == 'DELETE') {
          revogado = true;
          return http.Response('', 204);
        }
      }
      if (req.url.path == '/api/v1/portal-cliente/meus-processos') {
        return http.Response(
          jsonEncode([{'id': 'p1', 'numeroCnj': '00022111120268260100', 'titulo': 'Acao Alice'}]),
          200,
        );
      }
      if (req.url.path == '/api/v1/portal-cliente/meus-processos/p1') {
        return http.Response(
          jsonEncode({'id': 'p1', 'titulo': 'Acao Alice', 'andamentos': [], 'prazos': [], 'documentos': []}),
          200,
        );
      }
      if (req.url.path == '/api/v1/portal-cliente/meus-processos/p1/documentos/d1/download') {
        return http.Response.bytes(utf8.encode('%PDF-1.7'), 200);
      }
      if (req.url.path == '/api/v1/portal-cliente/meus-contratos') {
        return http.Response(
          jsonEncode([{'id': 'ct1', 'numeroContrato': 'CTR-1', 'valorTotal': 2000.0, 'parcelas': []}]),
          200,
        );
      }
      return http.Response('Not Found', 404);
    });

    final api = ProjetoAdvogadoApiClient(
      baseUrl: 'http://localhost:8080',
      httpClient: mockHttp,
      storage: MemoriaSessaoStorage(),
    );
    api.setToken('jwt-teste');

    expect(await api.consultarAcessoPortalCliente('c1'), isNull);
    final liberado = await api.liberarAcessoPortalCliente(
      clienteId: 'c1',
      email: 'cli@mail.com',
      senhaInicial: 'portal123',
    );
    expect(liberado['ativo'], isTrue);

    final procs = await api.listarMeusProcessosPortal();
    expect(procs, hasLength(1));
    final det = await api.detalharMeuProcessoPortal('p1');
    expect(det['titulo'], 'Acao Alice');

    final bytes = await api.baixarDocumentoPortal('p1', 'd1');
    expect(utf8.decode(bytes), '%PDF-1.7');

    final contratos = await api.listarMeusContratosPortal();
    expect(contratos, hasLength(1));

    await api.revogarAcessoPortalCliente('c1');
    expect(revogado, isTrue);
  });

  test('excluirMinhaConta envia senha ao backend e limpa sessao local', () async {
    bool chamouExcluir = false;
    final mockHttp = MockClient((req) async {
      if (req.url.path == '/api/v1/auth/minha-conta/excluir' && req.method == 'POST') {
        final body = jsonDecode(req.body) as Map<String, dynamic>;
        expect(body['senhaAtual'], 'minhaSenha123');
        expect(body['motivo'], 'Encerrando conta');
        chamouExcluir = true;
        return http.Response('', 204);
      }
      return http.Response('Not Found', 404);
    });

    final storage = MemoriaSessaoStorage();
    await storage.salvar(accessToken: 'jwt-1', refreshToken: 'ref-1', session: const {'nome': 'Alice'});
    final api = ProjetoAdvogadoApiClient(
      baseUrl: 'http://localhost:8080',
      httpClient: mockHttp,
      storage: storage,
    );
    api.setToken('jwt-1');

    await api.excluirMinhaConta(senhaAtual: 'minhaSenha123', motivo: 'Encerrando conta');
    expect(chamouExcluir, isTrue);
    expect(api.isAuthenticated, isFalse);
    expect(await storage.lerRefreshToken(), isNull);
  });

  test('consulta dashboard gerencial e baixa relatorios em PDF', () async {
    final mockHttp = MockClient((req) async {
      switch (req.url.path) {
        case '/api/v1/relatorios/dashboard':
          return http.Response(
            jsonEncode({
              'totalClientesAtivos': 5,
              'totalProcessosAtivos': 8,
              'saldoContasBancarias': 15000.0,
              'processosPorArea': {'CIVEL': 5, 'TRABALHISTA': 3},
              'evolucaoMensal': [
                {'mes': '12/2026', 'entradas': 8000.0, 'saidas': 3000.0},
              ],
            }),
            200,
          );
        case '/api/v1/relatorios/processos/p1/pdf':
        case '/api/v1/relatorios/financeiro/fluxo-caixa/pdf':
        case '/api/v1/portal-cliente/meus-processos/p1/pdf':
          return http.Response.bytes(utf8.encode('%PDF-1.7 ok'), 200);
        default:
          return http.Response('Not Found', 404);
      }
    });

    final api = ProjetoAdvogadoApiClient(
      baseUrl: 'http://localhost:8080',
      httpClient: mockHttp,
      storage: MemoriaSessaoStorage(),
    );
    api.setToken('jwt');

    final dash = await api.obterDashboardGerencial();
    expect(dash['totalClientesAtivos'], 5);
    expect(utf8.decode(await api.baixarFichaProcessoPdf('p1')), '%PDF-1.7 ok');
    expect(utf8.decode(await api.baixarFluxoCaixaPdf(dataInicio: '2026-12-01', dataFim: '2026-12-31')), '%PDF-1.7 ok');
    expect(utf8.decode(await api.baixarMeuProcessoPdfPortal('p1')), '%PDF-1.7 ok');
  });

  test('exporta dados LGPD (JSON) e encerra escritorio limpando sessao', () async {
    bool encerrou = false;
    final mockHttp = MockClient((req) async {
      if (req.url.path == '/api/v1/auth/minha-conta/exportar' && req.method == 'GET') {
        return http.Response.bytes(utf8.encode('{"baseLegal":"LGPD"}'), 200);
      }
      if (req.url.path == '/api/v1/escritorio/encerrar' && req.method == 'POST') {
        final body = jsonDecode(req.body) as Map<String, dynamic>;
        expect(body['cnpjConfirmacao'], '11222333000181');
        encerrou = true;
        return http.Response('', 204);
      }
      return http.Response('Not Found', 404);
    });

    final storage = MemoriaSessaoStorage();
    await storage.salvar(accessToken: 'jwt-1', refreshToken: 'ref-1', session: const {'nome': 'Admin'});
    final api = ProjetoAdvogadoApiClient(
      baseUrl: 'http://localhost:8080',
      httpClient: mockHttp,
      storage: storage,
    );
    api.setToken('jwt-1');

    final dados = await api.exportarMeusDadosLgpd();
    expect(utf8.decode(dados), contains('LGPD'));

    await api.encerrarEscritorio(
      senhaAtual: 'admin123',
      cnpjConfirmacao: '11222333000181',
      motivo: 'Fim da assinatura',
    );
    expect(encerrou, isTrue);
    expect(api.isAuthenticated, isFalse);
    expect(await storage.lerRefreshToken(), isNull);
  });

  test('altera senha, recupera senha e faz upload multipart de documentos', () async {
    int uploads = 0;
    bool alterouSenha = false;
    bool redefiniuSenha = false;

    final mockHttp = MockClient((req) async {
      if (req.url.path == '/api/v1/auth/minha-senha' && req.method == 'PATCH') {
        alterouSenha = true;
        return http.Response('', 204);
      }
      if (req.url.path == '/api/v1/auth/esqueci-senha' && req.method == 'POST') {
        return http.Response(jsonEncode({'mensagem': 'Codigo enviado se cadastrado.'}), 200);
      }
      if (req.url.path == '/api/v1/auth/redefinir-senha' && req.method == 'POST') {
        redefiniuSenha = true;
        return http.Response('', 204);
      }
      if (req.url.path.endsWith('/upload') && req.method == 'POST') {
        uploads++;
        return http.Response(jsonEncode({'id': 'doc-$uploads', 'nomeArquivo': 'teste.pdf'}), 201);
      }
      return http.Response('Not Found', 404);
    });

    final api = ProjetoAdvogadoApiClient(
      baseUrl: 'http://localhost:8080',
      httpClient: mockHttp,
      storage: MemoriaSessaoStorage(),
    );
    api.setToken('jwt-sec');

    await api.alterarMinhaSenha(senhaAtual: 'old123', novaSenha: 'new456');
    expect(alterouSenha, isTrue);

    final msg = await api.solicitarRecuperacaoSenha(email: 'iasmin@adv.com');
    expect(msg, contains('Codigo enviado'));

    await api.redefinirSenhaComCodigo(codigo: 'ABCD1234', novaSenha: 'reset789');
    expect(redefiniuSenha, isTrue);

    final bytes = Uint8List.fromList(utf8.encode('%PDF-1.7'));
    final d1 = await api.uploadDocumentoProcesso(processoId: 'p1', nomeArquivo: 'peticao.pdf', bytes: bytes);
    final d2 = await api.uploadDocumentoContrato(contratoId: 'c1', nomeArquivo: 'contrato.pdf', bytes: bytes);
    final d3 = await api.uploadComprovanteContaPagar(contaPagarId: 'cp1', nomeArquivo: 'boleto.png', bytes: bytes);
    expect(d1['id'], 'doc-1');
    expect(d2['id'], 'doc-2');
    expect(d3['id'], 'doc-3');
    expect(uploads, 3);
  });

  test('gerencia contas a receber, fornecedores e andamentos/prazos/partes de processo', () async {
    bool recebeu = false;
    final mockHttp = MockClient((req) async {
      if (req.url.path == '/api/v1/financeiro/contas-receber') {
        if (req.method == 'GET') {
          return http.Response(jsonEncode([{'id': 'cr1', 'descricao': 'Honorarios', 'valor': 1500.0, 'status': 'PENDENTE'}]), 200);
        }
        if (req.method == 'POST') {
          return http.Response(jsonEncode({'id': 'cr2', 'descricao': 'Consultoria', 'valor': 800.0, 'status': 'PENDENTE'}), 201);
        }
      }
      if (req.url.path == '/api/v1/financeiro/contas-receber/cr1/receber' && req.method == 'POST') {
        recebeu = true;
        return http.Response(jsonEncode({'id': 'cr1', 'status': 'RECEBIDO'}), 200);
      }
      if (req.url.path == '/api/v1/financeiro/fornecedores') {
        if (req.method == 'GET') {
          return http.Response(jsonEncode([{'id': 'forn1', 'nomeRazaoSocial': 'Papelaria Central'}]), 200);
        }
        if (req.method == 'POST') {
          return http.Response(jsonEncode({'id': 'forn2', 'nomeRazaoSocial': 'Cloud Hosting SA'}), 201);
        }
      }
      if (req.url.path == '/api/v1/processos/p1/andamentos') {
        return http.Response(jsonEncode({'id': 'and1', 'titulo': 'Despacho publicado'}), 201);
      }
      if (req.url.path == '/api/v1/processos/p1/prazos') {
        return http.Response(jsonEncode({'id': 'prz1', 'titulo': 'Contestacao'}), 201);
      }
      if (req.url.path == '/api/v1/processos/p1/partes') {
        return http.Response(jsonEncode({'id': 'prt1', 'nome': 'Empresa Re Ltda'}), 201);
      }
      return http.Response('[]', 200);
    });

    final api = ProjetoAdvogadoApiClient(
      baseUrl: 'http://localhost:8080',
      httpClient: mockHttp,
      storage: MemoriaSessaoStorage(),
    );
    api.setToken('jwt-etapa20');

    final crList = await api.listarContasReceber();
    expect(crList, hasLength(1));
    final novaCr = await api.criarContaReceber(
      descricao: 'Consultoria',
      valorOriginal: 800.0,
      dataVencimento: '2026-12-30',
      categoriaId: 'cat1',
    );
    expect(novaCr['id'], 'cr2');

    final baixa = await api.receberContaReceber(
      contaReceberId: 'cr1',
      contaBancariaId: 'cb1',
      dataRecebimento: '2026-12-18',
      valorRecebido: 1500.0,
    );
    expect(recebeu, isTrue);
    expect(baixa['status'], 'RECEBIDO');

    final forns = await api.listarFornecedores();
    expect(forns, hasLength(1));
    final novoForn = await api.criarFornecedor(razaoSocial: 'Cloud Hosting SA');
    expect(novoForn['id'], 'forn2');

    final and = await api.registrarAndamentoProcesso(processoId: 'p1', titulo: 'Despacho publicado');
    expect(and['id'], 'and1');
    final prz = await api.criarPrazoProcesso(
      processoId: 'p1',
      tipo: 'PRAZO_FATAL',
      titulo: 'Contestacao',
      dataLimiteIso: '2026-12-28T18:00:00Z',
    );
    expect(prz['id'], 'prz1');
    final prt = await api.adicionarParteProcesso(
      processoId: 'p1',
      nome: 'Empresa Re Ltda',
      papel: 'REU',
    );
    expect(prt['id'], 'prt1');
  });

  test('gerencia usuarios, grupos RBAC, auditoria LGPD e fechamento de folha RH', () async {
    bool alterouAtivo = false;
    final mockHttp = MockClient((req) async {
      if (req.url.path == '/api/v1/usuarios' && req.method == 'GET') {
        return http.Response(jsonEncode([{'id': 'u1', 'nome': 'Dra. Iasmin', 'email': 'iasmin@adv.com', 'ativo': true}]), 200);
      }
      if (req.url.path == '/api/v1/usuarios' && req.method == 'POST') {
        return http.Response(jsonEncode({'id': 'u2', 'nome': 'Dr. Joao', 'ativo': true}), 201);
      }
      if (req.url.path == '/api/v1/usuarios/u2/ativo' && req.method == 'PATCH') {
        alterouAtivo = true;
        return http.Response(jsonEncode({'id': 'u2', 'ativo': false}), 200);
      }
      if (req.url.path == '/api/v1/permissoes') {
        return http.Response(jsonEncode([{'id': 'p1', 'codigo': 'PROCESSO:LER'}]), 200);
      }
      if (req.url.path == '/api/v1/grupos' && req.method == 'POST') {
        return http.Response(jsonEncode({'id': 'g1', 'nome': 'Estagiario'}), 201);
      }
      if (req.url.path == '/api/v1/auditoria') {
        expect(req.url.queryParameters['entidade'], 'USUARIO');
        return http.Response(jsonEncode([{'id': 'a1', 'acao': 'CRIAR', 'entidade': 'USUARIO', 'ipCriacao': '10.0.0.1'}]), 200);
      }
      if (req.url.path == '/api/v1/rh/folha/gerar-contas-pagar' && req.method == 'POST') {
        return http.Response(jsonEncode({'competencia': '2026-12-01', 'contasGeradas': 2, 'valorTotalGerado': 15000.0}), 201);
      }
      return http.Response('[]', 200);
    });

    final api = ProjetoAdvogadoApiClient(
      baseUrl: 'http://localhost:8080',
      httpClient: mockHttp,
      storage: MemoriaSessaoStorage(),
    );
    api.setToken('jwt-admin');

    expect(await api.listarUsuarios(), hasLength(1));
    final u2 = await api.criarUsuario(nome: 'Dr. Joao', email: 'joao@adv.com', senha: '123456', grupoIds: ['g1']);
    expect(u2['id'], 'u2');
    final desativado = await api.alterarAtivoUsuario('u2', false);
    expect(alterouAtivo, isTrue);
    expect(desativado['ativo'], isFalse);

    expect(await api.listarPermissoes(), hasLength(1));
    final g = await api.criarGrupo(nome: 'Estagiario', codigosPermissoes: ['PROCESSO:LER']);
    expect(g['nome'], 'Estagiario');

    final logs = await api.listarAuditoria(entidade: 'USUARIO');
    expect(logs.first['ipCriacao'], '10.0.0.1');

    final folha = await api.gerarFolhaContasPagar(competencia: '2026-12-01', dataVencimentoPadrao: '2026-12-05');
    expect(folha['contasGeradas'], 2);
  });
}
