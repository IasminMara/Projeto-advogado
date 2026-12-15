import 'dart:convert';
import 'package:flutter/foundation.dart';
import 'package:http/http.dart' as http;

/// Cliente HTTP simples para conectar o app Flutter na API Spring Boot.
class ProjetoAdvogadoApiClient {
  ProjetoAdvogadoApiClient({String? baseUrl}) : baseUrl = baseUrl ?? _defaultBaseUrl();

  final String baseUrl;
  String? _token;

  static String _defaultBaseUrl() {
    if (kIsWeb) return 'http://localhost:8080';
    if (defaultTargetPlatform == TargetPlatform.android) {
      // No emulador Android, 10.0.2.2 aponta para o localhost do seu PC
      return 'http://10.0.2.2:8080';
    }
    return 'http://localhost:8080';
  }

  void setToken(String? token) => _token = token;
  bool get isAuthenticated => _token != null && _token!.isNotEmpty;

  Map<String, String> get _headers => {
        'Content-Type': 'application/json',
        if (_token != null) 'Authorization': 'Bearer $_token',
      };

  Future<Map<String, dynamic>> registerEscritorio({
    required String razaoSocial,
    required String cnpj,
    required String adminNome,
    required String adminEmail,
    required String adminSenha,
  }) async {
    final data = await _post('/api/v1/auth/register', {
      'razaoSocial': razaoSocial,
      'cnpj': cnpj,
      'adminNome': adminNome,
      'adminEmail': adminEmail,
      'adminSenha': adminSenha,
    });
    _token = data['accessToken'] as String;
    return data;
  }

  Future<Map<String, dynamic>> login({
    required String email,
    required String senha,
  }) async {
    final data = await _post('/api/v1/auth/login', {
      'email': email,
      'senha': senha,
    });
    _token = data['accessToken'] as String;
    return data;
  }

  // --- Fase 1: RH & Grupos ---
  Future<List<dynamic>> listarFuncionarios() async => _getList('/api/v1/rh/funcionarios');
  Future<List<dynamic>> listarTiposVinculo() async => _getList('/api/v1/rh/tipos-vinculo');
  Future<List<dynamic>> listarGrupos() async => _getList('/api/v1/grupos');

  Future<Map<String, dynamic>> criarFuncionario({
    required String tipoVinculoId,
    required String nomeCompleto,
    required String cpfCnpj,
    required String dataAdmissao,
    String? oabNumero,
    String? oabUf,
    double remuneracaoBase = 0,
  }) async {
    return _post('/api/v1/rh/funcionarios', {
      'tipoVinculoId': tipoVinculoId,
      'nomeCompleto': nomeCompleto,
      'cpfCnpj': cpfCnpj,
      'dataAdmissao': dataAdmissao,
      if (oabNumero != null && oabNumero.isNotEmpty) 'oabNumero': oabNumero,
      if (oabUf != null && oabUf.isNotEmpty) 'oabUf': oabUf,
      'remuneracaoBase': remuneracaoBase,
    });
  }

  // --- Fase 2: Clientes & Contratos ---
  Future<List<dynamic>> listarClientes() async => _getList('/api/v1/clientes');

  Future<Map<String, dynamic>> criarCliente({
    required String tipoPessoa,
    required String nomeRazaoSocial,
    required String cpfCnpj,
    String? email,
    String? telefone,
  }) async {
    return _post('/api/v1/clientes', {
      'tipoPessoa': tipoPessoa,
      'nomeRazaoSocial': nomeRazaoSocial,
      'cpfCnpj': cpfCnpj,
      if (email != null && email.isNotEmpty) 'email': email,
      if (telefone != null && telefone.isNotEmpty) 'telefone': telefone,
    });
  }

  Future<List<dynamic>> listarContratos() async => _getList('/api/v1/contratos');

  Future<Map<String, dynamic>> criarContrato({
    required String numeroContrato,
    required String tipoContrato,
    String? clienteId,
    required String titulo,
    required String modalidadeCobranca,
    required double valorTotal,
    required String dataInicio,
  }) async {
    return _post('/api/v1/contratos', {
      'numeroContrato': numeroContrato,
      'tipoContrato': tipoContrato,
      if (clienteId != null && clienteId.isNotEmpty) 'clienteId': clienteId,
      'titulo': titulo,
      'modalidadeCobranca': modalidadeCobranca,
      'valorTotal': valorTotal,
      'dataInicio': dataInicio,
    });
  }

  Future<List<dynamic>> gerarParcelas({
    required String contratoId,
    required int quantidadeParcelas,
    required String primeiroVencimento,
  }) async {
    final res = await http.post(
      Uri.parse('$baseUrl/api/v1/contratos/$contratoId/parcelas/gerar'),
      headers: _headers,
      body: jsonEncode({
        'quantidadeParcelas': quantidadeParcelas,
        'primeiroVencimento': primeiroVencimento,
      }),
    );
    final decoded = res.body.isNotEmpty ? jsonDecode(res.body) : [];
    if (res.statusCode >= 200 && res.statusCode < 300) {
      return decoded as List<dynamic>;
    }
    final detail = decoded is Map ? (decoded['detail'] ?? decoded['title'] ?? res.body) : res.body;
    throw Exception('Erro ${res.statusCode}: $detail');
  }

  // --- Fase 3: Financeiro (Contas a Pagar & Fluxo de Caixa) ---
  Future<List<dynamic>> listarContasBancarias() async => _getList('/api/v1/financeiro/contas-bancarias');
  Future<List<dynamic>> listarCategorias({String? tipo}) async =>
      _getList(tipo != null ? '/api/v1/financeiro/categorias?tipo=$tipo' : '/api/v1/financeiro/categorias');
  Future<List<dynamic>> listarContasPagar() async => _getList('/api/v1/financeiro/contas-pagar');

  Future<Map<String, dynamic>> obterFluxoCaixa() async {
    final res = await http.get(Uri.parse('$baseUrl/api/v1/financeiro/fluxo-caixa'), headers: _headers);
    final decoded = res.body.isNotEmpty ? jsonDecode(res.body) : {};
    if (res.statusCode >= 200 && res.statusCode < 300) {
      return decoded as Map<String, dynamic>;
    }
    final detail = decoded is Map ? (decoded['detail'] ?? decoded['title'] ?? res.body) : res.body;
    throw Exception('Erro ${res.statusCode}: $detail');
  }

  Future<Map<String, dynamic>> criarContaPagar({
    required String categoriaId,
    required String descricao,
    required double valorOriginal,
    required String dataVencimento,
  }) async {
    return _post('/api/v1/financeiro/contas-pagar', {
      'categoriaId': categoriaId,
      'descricao': descricao,
      'valorOriginal': valorOriginal,
      'dataVencimento': dataVencimento,
    });
  }

  Future<Map<String, dynamic>> baixarContaPagar({
    required String contaPagarId,
    required String contaBancariaId,
    required String dataPagamento,
    required double valorPago,
  }) async {
    return _post('/api/v1/financeiro/contas-pagar/$contaPagarId/baixar', {
      'contaBancariaId': contaBancariaId,
      'dataPagamento': dataPagamento,
      'valorPago': valorPago,
    });
  }

  // --- Fase 4: Processos Juridicos & Prazos ---
  Future<List<dynamic>> listarProcessos() async => _getList('/api/v1/processos');
  Future<List<dynamic>> listarPrazosPendentes() async => _getList('/api/v1/processos/prazos?status=PENDENTE');

  Future<Map<String, dynamic>> criarProcesso({
    required String numeroCnj,
    required String titulo,
    required String clienteId,
    required String areaDireito,
    String? tribunal,
    String? comarca,
    String? uf,
  }) async {
    return _post('/api/v1/processos', {
      'numeroCnj': numeroCnj,
      'titulo': titulo,
      'clienteId': clienteId,
      'areaDireito': areaDireito,
      if (tribunal != null && tribunal.isNotEmpty) 'tribunal': tribunal,
      if (comarca != null && comarca.isNotEmpty) 'comarca': comarca,
      if (uf != null && uf.isNotEmpty) 'uf': uf,
    });
  }

  Future<Map<String, dynamic>> concluirPrazo(String prazoId) async =>
      _post('/api/v1/processos/prazos/$prazoId/concluir', {});

  // --- Fase 5: RH Avancado (Folha -> Financeiro) & Auditoria ---
  Future<Map<String, dynamic>> gerarFolhaContasPagar(String competencia) async =>
      _post('/api/v1/rh/folha/gerar-contas-pagar', {'competencia': competencia});

  Future<List<dynamic>> listarAuditoria() async => _getList('/api/v1/auditoria');

  Future<Map<String, dynamic>> _post(String path, Map<String, dynamic> body) async {
    final res = await http.post(
      Uri.parse('$baseUrl$path'),
      headers: _headers,
      body: jsonEncode(body),
    );
    final decoded = res.body.isNotEmpty ? jsonDecode(res.body) : {};
    if (res.statusCode >= 200 && res.statusCode < 300) {
      return decoded as Map<String, dynamic>;
    }
    final detail = decoded is Map ? (decoded['detail'] ?? decoded['title'] ?? res.body) : res.body;
    throw Exception('Erro ${res.statusCode}: $detail');
  }

  Future<List<dynamic>> _getList(String path) async {
    final res = await http.get(Uri.parse('$baseUrl$path'), headers: _headers);
    final decoded = res.body.isNotEmpty ? jsonDecode(res.body) : [];
    if (res.statusCode >= 200 && res.statusCode < 300) {
      return decoded as List<dynamic>;
    }
    final detail = decoded is Map ? (decoded['detail'] ?? decoded['title'] ?? res.body) : res.body;
    throw Exception('Erro ${res.statusCode}: $detail');
  }
}
