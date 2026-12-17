import 'dart:convert';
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
}
