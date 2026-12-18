import 'dart:convert';
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:projetoadvogado_mobile/main.dart';
import 'package:projetoadvogado_mobile/screens/admin_screen.dart';
import 'package:projetoadvogado_mobile/screens/dashboard_screen.dart';
import 'package:projetoadvogado_mobile/screens/home_screen.dart';
import 'package:projetoadvogado_mobile/services/api_client.dart';
import 'package:projetoadvogado_mobile/services/sessao_storage.dart';

void main() {
  testWidgets('Renderiza tela inicial de login e alterna para cadastro com mascara CNPJ', (tester) async {
    final api = ProjetoAdvogadoApiClient(storage: MemoriaSessaoStorage());
    await tester.pumpWidget(ProjetoAdvogadoApp(api: api));
    await tester.pumpAndSettle();

    expect(find.text('Acessar Escritorio'), findsOneWidget);
    expect(find.text('Entrar'), findsOneWidget);
    expect(find.text('Esqueci minha senha'), findsOneWidget);

    await tester.tap(find.text('Primeiro acesso? Cadastrar escritorio'));
    await tester.pumpAndSettle();
    expect(find.text('Cadastrar Escritorio'), findsOneWidget);

    await tester.enterText(find.widgetWithText(TextField, 'CNPJ (00.000.000/0001-00)'), '11222333000181');
    expect(find.text('11.222.333/0001-81'), findsOneWidget);

    // Exige aceite dos Termos LGPD antes de cadastrar e abre modal de Termos
    await tester.scrollUntilVisible(
      find.text('Criar Escritorio e Entrar'),
      200,
      scrollable: find.byType(Scrollable).first,
    );
    await tester.tap(find.text('Criar Escritorio e Entrar'));
    await tester.pumpAndSettle();
    expect(find.textContaining('Aceite os Termos de Uso'), findsOneWidget);

    await tester.ensureVisible(find.text('Termos de Uso e Politica de Privacidade (LGPD)'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Termos de Uso e Politica de Privacidade (LGPD)'));
    await tester.pumpAndSettle();
    expect(find.text('Termos de Uso e Privacidade (LGPD)'), findsOneWidget);
    await tester.tap(find.text('Li e Aceito'));
    await tester.pumpAndSettle();
  });

  testWidgets('HomeScreen exibe notificacoes, mascaras BR, busca e abas de Clientes e Juridico/Tarefas',
      (tester) async {
    final mockHttp = MockClient((req) async {
      switch (req.url.path) {
        case '/api/v1/rh/funcionarios':
          return http.Response(
            jsonEncode([
              {
                'id': 'f1',
                'nomeCompleto': 'Dr. Carlos Silva',
                'cpfCnpj': '12345678901',
                'status': 'ATIVO',
                'remuneracaoBase': 8500.0,
                'tipoVinculo': {'id': 'tv1', 'nome': 'Socio', 'codigo': 'SOCIO'},
              },
            ]),
            200,
          );
        case '/api/v1/clientes':
          return http.Response(
            jsonEncode([
              {
                'id': 'c1',
                'tipoPessoa': 'PJ',
                'nomeRazaoSocial': 'Construtora Alpha Ltda',
                'cpfCnpj': '11222333000181',
                'status': 'ATIVO',
              },
              {
                'id': 'c2',
                'tipoPessoa': 'PF',
                'nomeRazaoSocial': 'Maria Oliveira',
                'cpfCnpj': '12345678901',
                'status': 'ATIVO',
              },
            ]),
            200,
          );
        case '/api/v1/financeiro/fluxo-caixa':
          return http.Response(
            jsonEncode({
              'dataInicio': '2026-12-01',
              'dataFim': '2026-12-31',
              'saldoAtualContas': 12500.0,
              'totalEntradasRealizadas': 5000.0,
              'totalSaidasRealizadas': 1200.0,
              'totalAPagarPrevisto': 800.0,
              'saldoProjetadoFinal': 11700.0,
            }),
            200,
          );
        case '/api/v1/tarefas':
          return http.Response(
            jsonEncode([
              {
                'id': 't1',
                'titulo': 'Protocolar peticao inicial',
                'prioridade': 'ALTA',
                'status': 'PENDENTE',
              },
            ]),
            200,
          );
        case '/api/v1/notificacoes':
          return http.Response(
            jsonEncode([
              {
                'id': 'n1',
                'tipo': 'PRAZO',
                'titulo': 'Prazo fatal amanha',
                'mensagem': 'Contestacao vence em 24h',
                'lida': false,
              },
            ]),
            200,
          );
        case '/api/v1/financeiro/contas-receber':
          return http.Response(
            jsonEncode([
              {
                'id': 'cr1',
                'descricao': 'Honorarios Parcela 1/3',
                'valorOriginal': 1500.0,
                'dataVencimento': '2026-12-25',
                'status': 'PENDENTE',
              },
            ]),
            200,
          );
        case '/api/v1/financeiro/fornecedores':
          return http.Response(
            jsonEncode([
              {
                'id': 'forn1',
                'razaoSocial': 'Papelaria Juridica Ltda',
                'cpfCnpj': '11222333000181',
                'email': 'contato@papelaria.com',
              },
            ]),
            200,
          );
        default:
          return http.Response('[]', 200);
      }
    });

    final api = ProjetoAdvogadoApiClient(
      baseUrl: 'http://localhost:8080',
      httpClient: mockHttp,
      storage: MemoriaSessaoStorage(),
    );
    api.setToken('fake-jwt');

    await tester.pumpWidget(
      MaterialApp(
        home: HomeScreen(
          api: api,
          session: const {
            'nome': 'Dra. Iasmin',
            'email': 'iasmin@adv.com',
            'grupos': ['Socio Administrador'],
            'escritorio': {'nomeFantasia': 'Advocacia Teste'},
          },
        ),
      ),
    );
    await tester.pumpAndSettle();

    // Verifica formatacao em R$ e CPF na aba Equipe + badge de 1 notificacao
    expect(find.text('R\$ 8.500,00'), findsOneWidget);
    expect(find.textContaining('123.456.789-01'), findsOneWidget);
    expect(find.text('1'), findsOneWidget);

    // Navega para aba Clientes e testa busca em tempo real
    await tester.tap(find.text('Clientes'));
    await tester.pumpAndSettle();
    expect(find.text('Construtora Alpha Ltda'), findsOneWidget);
    expect(find.text('Maria Oliveira'), findsOneWidget);
    expect(find.textContaining('11.222.333/0001-81'), findsOneWidget);

    await tester.enterText(find.byType(TextField), 'Alpha');
    await tester.pumpAndSettle();
    expect(find.text('Construtora Alpha Ltda'), findsOneWidget);
    expect(find.text('Maria Oliveira'), findsNothing);

    // Navega para aba Juridico -> Tarefas
    await tester.tap(find.text('Juridico'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Tarefas (1)'));
    await tester.pumpAndSettle();
    expect(find.text('Protocolar peticao inicial'), findsOneWidget);

    // Navega para aba Financeiro -> A Receber -> Fornecedores
    await tester.tap(find.text('Financeiro'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('A Receber (1)'));
    await tester.pumpAndSettle();
    expect(find.text('Honorarios Parcela 1/3'), findsOneWidget);
    expect(find.textContaining('R\$ 1.500,00'), findsOneWidget);
    await tester.tap(find.text('Fornecedores (1)'));
    await tester.pumpAndSettle();
    expect(find.text('Papelaria Juridica Ltda'), findsOneWidget);
  });

  testWidgets('Login de Cliente abre PortalClienteScreen com processos, detalhes/download e contratos',
      (tester) async {
    final mockHttp = MockClient((req) async {
      switch (req.url.path) {
        case '/api/v1/auth/login':
          return http.Response(
            jsonEncode({
              'accessToken': 'jwt-cliente',
              'refreshToken': 'ref-cliente',
              'nome': 'Alice Cliente',
              'email': 'alice@mail.com',
              'tipoAcesso': 'CLIENTE',
              'clienteId': 'cli-1',
              'escritorio': {'nomeFantasia': 'Iasmin Advocacia'},
            }),
            200,
          );
        case '/api/v1/portal-cliente/meus-processos':
          return http.Response(
            jsonEncode([
              {
                'id': 'p1',
                'numeroCnj': '00022111120268260100',
                'titulo': 'Acao de Indenizacao Alice',
                'areaDireito': 'CIVEL',
                'faseAtual': 'CONHECIMENTO',
                'status': 'EM_ANDAMENTO',
              },
            ]),
            200,
          );
        case '/api/v1/portal-cliente/meus-processos/p1':
          return http.Response(
            jsonEncode({
              'id': 'p1',
              'numeroCnj': '00022111120268260100',
              'titulo': 'Acao de Indenizacao Alice',
              'areaDireito': 'CIVEL',
              'status': 'EM_ANDAMENTO',
              'advogadoResponsavelNome': 'Dra. Iasmin',
              'andamentos': [
                {
                  'id': 'a1',
                  'dataAndamento': '2026-12-17T10:00:00Z',
                  'titulo': 'Peticao inicial protocolada',
                  'descricao': 'Protocolo concluido',
                },
              ],
              'prazos': [
                {
                  'id': 'pr1',
                  'tipo': 'AUDIENCIA',
                  'titulo': 'Audiencia de Conciliacao',
                  'dataLimite': '2026-12-22T14:00:00Z',
                  'status': 'PENDENTE',
                },
              ],
              'documentos': [
                {
                  'id': 'd1',
                  'nomeArquivo': 'peticao-alice.pdf',
                  'tipoPeca': 'PETICAO_INICIAL',
                },
              ],
            }),
            200,
          );
        case '/api/v1/portal-cliente/meus-processos/p1/documentos/d1/download':
          return http.Response.bytes(utf8.encode('%PDF-1.7 alice'), 200);
        case '/api/v1/portal-cliente/meus-contratos':
          return http.Response(
            jsonEncode([
              {
                'id': 'ct1',
                'numeroContrato': 'CTR-A-001',
                'titulo': 'Honorarios Alice',
                'valorTotal': 4000.0,
                'status': 'ATIVO',
                'parcelas': [
                  {
                    'id': 'par1',
                    'numeroParcela': 1,
                    'dataVencimento': '2027-01-15',
                    'valor': 2000.0,
                    'status': 'PENDENTE',
                  },
                ],
              },
            ]),
            200,
          );
        default:
          return http.Response('[]', 200);
      }
    });

    final api = ProjetoAdvogadoApiClient(
      baseUrl: 'http://localhost:8080',
      httpClient: mockHttp,
      storage: MemoriaSessaoStorage(),
    );

    await tester.pumpWidget(ProjetoAdvogadoApp(api: api));
    await tester.pumpAndSettle();

    await tester.enterText(find.widgetWithText(TextField, 'E-mail'), 'alice@mail.com');
    await tester.enterText(find.widgetWithText(TextField, 'Senha'), 'senhaA123');
    await tester.tap(find.text('Entrar'));
    await tester.pumpAndSettle();

    // Deve rotear automaticamente para o Portal do Cliente!
    expect(find.text('Portal do Cliente'), findsOneWidget);
    expect(find.text('Acao de Indenizacao Alice'), findsOneWidget);
    expect(find.textContaining('0002211-11.2026.8.26.0100'), findsOneWidget);

    // Abre detalhe do processo e verifica andamento, prazo e documento compartilhado
    await tester.tap(find.text('Acao de Indenizacao Alice'));
    await tester.pumpAndSettle();
    expect(find.text('Peticao inicial protocolada'), findsOneWidget);
    expect(find.text('Audiencia de Conciliacao'), findsOneWidget);
    await tester.scrollUntilVisible(
      find.text('peticao-alice.pdf'),
      200,
      scrollable: find.byType(Scrollable).last,
    );
    expect(find.text('peticao-alice.pdf'), findsOneWidget);

    // Fecha o detalhe e navega para Meus Contratos
    Navigator.of(tester.element(find.text('peticao-alice.pdf'))).pop();
    await tester.pumpAndSettle();

    await tester.tap(find.text('Meus Contratos (1)'));
    await tester.pumpAndSettle();
    expect(find.text('Honorarios Alice'), findsOneWidget);
    await tester.tap(find.text('Honorarios Alice'));
    await tester.pumpAndSettle();
    expect(find.text('Parcela 1 — R\$ 2.000,00'), findsOneWidget);

    // Abre dialogo Excluir minha conta (requisito Google Play / App Store + Portabilidade LGPD + Alterar Senha)
    await tester.tap(find.byTooltip('Excluir minha conta'));
    await tester.pumpAndSettle();
    expect(find.text('Excluir minha conta'), findsOneWidget);
    expect(find.text('Alterar Minha Senha'), findsOneWidget);
    expect(find.text('Exportar Meus Dados (JSON — LGPD)'), findsOneWidget);
    expect(find.textContaining('LGPD Art. 16'), findsOneWidget);
  });

  testWidgets('DashboardScreen renderiza KPIs, grafico de 6 meses, distribuicao por area e exportacao PDF',
      (tester) async {
    final mockHttp = MockClient((req) async {
      if (req.url.path == '/api/v1/relatorios/dashboard') {
        return http.Response(
          jsonEncode({
            'totalClientesAtivos': 12,
            'totalProcessosAtivos': 7,
            'totalPrazosPendentes': 3,
            'saldoContasBancarias': 25400.0,
            'totalContasReceberAbertas': 6000.0,
            'totalContasPagarAbertas': 1800.0,
            'processosPorArea': {'CIVEL': 4, 'TRABALHISTA': 3},
            'evolucaoMensal': [
              {'mes': '11/2026', 'entradas': 9000.0, 'saidas': 4200.0},
              {'mes': '12/2026', 'entradas': 12000.0, 'saidas': 3100.0},
            ],
          }),
          200,
        );
      }
      if (req.url.path == '/api/v1/relatorios/financeiro/fluxo-caixa/pdf') {
        return http.Response.bytes(utf8.encode('%PDF-1.7 fluxo'), 200);
      }
      return http.Response('{}', 200);
    });

    final api = ProjetoAdvogadoApiClient(
      baseUrl: 'http://localhost:8080',
      httpClient: mockHttp,
      storage: MemoriaSessaoStorage(),
    );
    api.setToken('jwt');

    await tester.pumpWidget(MaterialApp(home: DashboardScreen(api: api)));
    await tester.pumpAndSettle();

    expect(find.text('Dashboard Gerencial'), findsOneWidget);
    expect(find.text('R\$ 25.400,00'), findsOneWidget);
    expect(find.text('Evolucao Financeira (Ultimos 6 Meses)'), findsOneWidget);
    expect(find.text('CIVEL'), findsOneWidget);
    expect(find.text('4 (57%)'), findsOneWidget);

    await tester.tap(find.byTooltip('Exportar Fluxo de Caixa (PDF)'));
    await tester.pumpAndSettle();
    expect(find.textContaining('PDF de Fluxo de Caixa gerado com sucesso'), findsOneWidget);
  });

  testWidgets('AdminScreen exibe Usuarios/RBAC, executa Folha RH e mostra trilha de Auditoria LGPD',
      (tester) async {
    final mockHttp = MockClient((req) async {
      switch (req.url.path) {
        case '/api/v1/usuarios':
          return http.Response(
            jsonEncode([
              {
                'id': 'u1',
                'nome': 'Dra. Iasmin',
                'email': 'iasmin@adv.com',
                'ativo': true,
                'grupos': ['Socio Administrador'],
              },
            ]),
            200,
          );
        case '/api/v1/grupos':
          return http.Response(
            jsonEncode([
              {
                'id': 'g1',
                'nome': 'Socio Administrador',
                'descricao': 'Acesso total',
                'sistemaPadrao': true,
                'ativo': true,
                'permissoes': ['USUARIO:LER', 'AUDITORIA:LER'],
              },
            ]),
            200,
          );
        case '/api/v1/permissoes':
          return http.Response(jsonEncode([{'id': 'p1', 'codigo': 'USUARIO:LER', 'descricao': 'Ler usuarios'}]), 200);
        case '/api/v1/auditoria':
          return http.Response(
            jsonEncode([
              {
                'id': 'aud1',
                'acao': 'ALTERAR_SENHA',
                'entidade': 'USUARIO',
                'ipCriacao': '192.168.0.10',
                'criadoEm': '2026-12-18T10:00:00Z',
              },
            ]),
            200,
          );
        case '/api/v1/rh/folha/gerar-contas-pagar':
          return http.Response(
            jsonEncode({
              'competencia': '2026-12-01',
              'contasGeradas': 3,
              'ignoradasJaExistentes': 0,
              'valorTotalGerado': 8500.0,
            }),
            201,
          );
        default:
          return http.Response('[]', 200);
      }
    });

    final api = ProjetoAdvogadoApiClient(
      baseUrl: 'http://localhost:8080',
      httpClient: mockHttp,
      storage: MemoriaSessaoStorage(),
    );
    api.setToken('jwt-admin');

    await tester.pumpWidget(MaterialApp(home: AdminScreen(api: api)));
    await tester.pumpAndSettle();

    // Aba 1: Usuarios & RBAC
    expect(find.text('Painel Admin & LGPD'), findsOneWidget);
    expect(find.text('Dra. Iasmin'), findsOneWidget);
    expect(find.text('Socio Administrador'), findsOneWidget);

    // Aba 2: Folha RH
    await tester.tap(find.text('Folha RH'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Gerar Contas a Pagar da Folha'));
    await tester.pumpAndSettle();
    expect(find.textContaining('Contas geradas: 3'), findsOneWidget);
    expect(find.textContaining('R\$ 8.500,00'), findsOneWidget);

    // Aba 3: Auditoria LGPD
    await tester.tap(find.text('Auditoria LGPD'));
    await tester.pumpAndSettle();
    expect(find.text('ALTERAR_SENHA — USUARIO'), findsOneWidget);
    expect(find.textContaining('IP: 192.168.0.10'), findsOneWidget);
  });
}
