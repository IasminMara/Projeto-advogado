import 'dart:convert';
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:projetoadvogado_mobile/main.dart';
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

    await tester.tap(find.text('Primeiro acesso? Cadastrar escritorio'));
    await tester.pumpAndSettle();
    expect(find.text('Cadastrar Escritorio'), findsOneWidget);

    await tester.enterText(find.widgetWithText(TextField, 'CNPJ (00.000.000/0001-00)'), '11222333000181');
    expect(find.text('11.222.333/0001-81'), findsOneWidget);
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
  });
}
