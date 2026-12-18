import 'dart:convert';
import 'package:flutter/foundation.dart';
import 'package:http/http.dart' as http;
import 'package:http_parser/http_parser.dart';
import 'sessao_storage.dart';

/// Cliente HTTP completo do Projeto Advogado com sessao persistente
/// (flutter_secure_storage), renovacao automatica de JWT (refresh token) e CRUD REST.
class ProjetoAdvogadoApiClient {
  ProjetoAdvogadoApiClient({
    String? baseUrl,
    http.Client? httpClient,
    SessaoStorage? storage,
  })  : baseUrl = baseUrl ?? _defaultBaseUrl(),
        _http = httpClient ?? http.Client(),
        _storage = storage ?? SecureSessaoStorage();

  final String baseUrl;
  final http.Client _http;
  final SessaoStorage _storage;

  String? _token;
  String? _refreshToken;

  static const String _envBaseUrl = String.fromEnvironment('API_BASE_URL');

  static String _defaultBaseUrl() {
    if (_envBaseUrl.isNotEmpty) return _envBaseUrl;
    if (kIsWeb) return 'http://localhost:8080';
    if (defaultTargetPlatform == TargetPlatform.android) {
      return 'http://10.0.2.2:8080';
    }
    return 'http://localhost:8080';
  }

  void setToken(String? token) => _token = token;
  String? get refreshToken => _refreshToken;
  bool get isAuthenticated => _token != null && _token!.isNotEmpty;

  Map<String, String> get _headers => {
        'Content-Type': 'application/json',
        if (_token != null) 'Authorization': 'Bearer $_token',
      };

  // --- Autenticacao, Sessao Persistente e Refresh Token ---

  Future<Map<String, dynamic>> registerEscritorio({
    required String razaoSocial,
    required String cnpj,
    required String adminNome,
    required String adminEmail,
    required String adminSenha,
  }) async {
    final data = await _postPublic('/api/v1/auth/register', {
      'razaoSocial': razaoSocial,
      'cnpj': cnpj,
      'adminNome': adminNome,
      'adminEmail': adminEmail,
      'adminSenha': adminSenha,
    });
    await _persistirSessao(data);
    return data;
  }

  Future<Map<String, dynamic>> login({
    required String email,
    required String senha,
  }) async {
    final data = await _postPublic('/api/v1/auth/login', {
      'email': email,
      'senha': senha,
    });
    await _persistirSessao(data);
    return data;
  }

  /// Tenta restaurar uma sessao salva ao abrir o app renovando o JWT via refreshToken.
  Future<Map<String, dynamic>?> restaurarSessao() async {
    final savedRefresh = await _storage.lerRefreshToken();
    final savedAccess = await _storage.lerAccessToken();
    final savedSession = await _storage.lerSession();

    if (savedRefresh != null && savedRefresh.isNotEmpty) {
      _refreshToken = savedRefresh;
      try {
        return await renovarSessao();
      } catch (_) {
        await _storage.limpar();
        _token = null;
        _refreshToken = null;
        return null;
      }
    }
    if (savedAccess != null && savedAccess.isNotEmpty && savedSession != null) {
      _token = savedAccess;
      return savedSession;
    }
    return null;
  }

  Future<Map<String, dynamic>> renovarSessao() async {
    final rt = _refreshToken ?? await _storage.lerRefreshToken();
    if (rt == null || rt.isEmpty) {
      throw Exception('Sessao expirada. Faca login novamente.');
    }
    final data = await _postPublic('/api/v1/auth/refresh', {
      'refreshToken': rt,
      'dispositivo': kIsWeb ? 'Flutter Web' : 'Flutter Mobile',
    });
    await _persistirSessao(data);
    return data;
  }

  Future<void> logout() async {
    final rt = _refreshToken ?? await _storage.lerRefreshToken();
    if (rt != null && rt.isNotEmpty) {
      try {
        await _http.post(
          Uri.parse('$baseUrl/api/v1/auth/logout'),
          headers: const {'Content-Type': 'application/json'},
          body: jsonEncode({'refreshToken': rt}),
        );
      } catch (_) {
        // Mesmo offline, limpa a sessao local com seguranca
      }
    }
    _token = null;
    _refreshToken = null;
    await _storage.limpar();
  }

  /// Autoexclusao segura da propria conta (LGPD / Google Play / App Store).
  Future<void> excluirMinhaConta({
    required String senhaAtual,
    String? motivo,
  }) async {
    await _executarComRefresh(
      () => _http.post(
        Uri.parse('$baseUrl/api/v1/auth/minha-conta/excluir'),
        headers: _headers,
        body: jsonEncode({
          'senhaAtual': senhaAtual,
          if (motivo != null && motivo.isNotEmpty) 'motivo': motivo,
        }),
      ),
    );
    _token = null;
    _refreshToken = null;
    await _storage.limpar();
  }

  /// Portabilidade de dados pessoais em JSON (LGPD Art. 18, V).
  Future<Uint8List> exportarMeusDadosLgpd() async {
    final res = await _executarComRefresh(
      () => _http.get(
        Uri.parse('$baseUrl/api/v1/auth/minha-conta/exportar'),
        headers: {if (_token != null) 'Authorization': 'Bearer $_token'},
      ),
    );
    return res.bodyBytes;
  }

  /// Encerramento completo do escritorio (exclusivo Socio Administrador, exige senha + CNPJ).
  Future<void> encerrarEscritorio({
    required String senhaAtual,
    required String cnpjConfirmacao,
    String? motivo,
  }) async {
    await _executarComRefresh(
      () => _http.post(
        Uri.parse('$baseUrl/api/v1/escritorio/encerrar'),
        headers: _headers,
        body: jsonEncode({
          'senhaAtual': senhaAtual,
          'cnpjConfirmacao': cnpjConfirmacao,
          if (motivo != null && motivo.isNotEmpty) 'motivo': motivo,
        }),
      ),
    );
    _token = null;
    _refreshToken = null;
    await _storage.limpar();
  }

  /// Alterar a propria senha estando autenticado (equipe ou cliente do portal).
  Future<void> alterarMinhaSenha({
    required String senhaAtual,
    required String novaSenha,
  }) async {
    await _executarComRefresh(
      () => _http.patch(
        Uri.parse('$baseUrl/api/v1/auth/minha-senha'),
        headers: _headers,
        body: jsonEncode({'senhaAtual': senhaAtual, 'novaSenha': novaSenha}),
      ),
    );
  }

  /// Solicitar codigo temporario de recuperacao de senha (anti-enumeracao).
  Future<String> solicitarRecuperacaoSenha({
    required String email,
    String? cnpj,
  }) async {
    final data = await _postPublic('/api/v1/auth/esqueci-senha', {
      'email': email,
      if (cnpj != null && cnpj.isNotEmpty) 'cnpj': cnpj,
    });
    return '${data['mensagem'] ?? 'Solicitacao processada.'}';
  }

  /// Redefinir senha com codigo temporario recebido (revoga sessoes ativas).
  Future<void> redefinirSenhaComCodigo({
    required String codigo,
    required String novaSenha,
  }) async {
    await _postPublic('/api/v1/auth/redefinir-senha', {
      'codigo': codigo,
      'novaSenha': novaSenha,
    });
  }

  Future<void> _persistirSessao(Map<String, dynamic> data) async {
    _token = data['accessToken'] as String?;
    _refreshToken = data['refreshToken'] as String? ?? _refreshToken;
    if (_token != null) {
      await _storage.salvar(
        accessToken: _token!,
        refreshToken: _refreshToken,
        session: data,
      );
    }
  }

  // --- RH & Grupos ---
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

  Future<Map<String, dynamic>> gerarFolhaContasPagar({
    required String competencia,
    String? dataVencimentoPadrao,
  }) async {
    return _post('/api/v1/rh/folha/gerar-contas-pagar', {
      'competencia': competencia,
      if (dataVencimentoPadrao != null && dataVencimentoPadrao.isNotEmpty)
        'dataVencimentoPadrao': dataVencimentoPadrao,
    });
  }

  Future<List<dynamic>> listarAuditoria({String? entidade}) async {
    final q = (entidade != null && entidade.trim().isNotEmpty)
        ? '?entidade=${Uri.encodeQueryComponent(entidade.trim())}'
        : '';
    return _getList('/api/v1/auditoria$q');
  }

  // --- Administracao: Usuarios & Grupos RBAC ---
  Future<List<dynamic>> listarUsuarios() async => _getList('/api/v1/usuarios');

  Future<Map<String, dynamic>> criarUsuario({
    required String nome,
    required String email,
    required String senha,
    List<String> grupoIds = const [],
  }) async {
    return _post('/api/v1/usuarios', {
      'nome': nome,
      'email': email,
      'senha': senha,
      'grupoIds': grupoIds,
    });
  }

  Future<Map<String, dynamic>> alterarAtivoUsuario(String id, bool ativo) async =>
      _patch('/api/v1/usuarios/$id/ativo?ativo=$ativo');

  Future<List<dynamic>> listarPermissoes() async => _getList('/api/v1/permissoes');

  Future<Map<String, dynamic>> criarGrupo({
    required String nome,
    String? descricao,
    required List<String> codigosPermissoes,
  }) async {
    return _post('/api/v1/grupos', {
      'nome': nome,
      if (descricao != null && descricao.isNotEmpty) 'descricao': descricao,
      'ativo': true,
      'codigosPermissoes': codigosPermissoes,
    });
  }

  // --- Clientes & Contatos ---
  Future<List<dynamic>> listarClientes() async => _getList('/api/v1/clientes');

  Future<Map<String, dynamic>> criarCliente({
    required String tipoPessoa,
    required String nomeRazaoSocial,
    required String cpfCnpj,
    String? rgIe,
    String? email,
    String? telefone,
    String? observacoes,
  }) async {
    return _post('/api/v1/clientes', {
      'tipoPessoa': tipoPessoa,
      'nomeRazaoSocial': nomeRazaoSocial,
      'cpfCnpj': cpfCnpj,
      if (rgIe != null && rgIe.isNotEmpty) 'rgIe': rgIe,
      if (email != null && email.isNotEmpty) 'email': email,
      if (telefone != null && telefone.isNotEmpty) 'telefone': telefone,
      if (observacoes != null && observacoes.isNotEmpty) 'observacoes': observacoes,
    });
  }

  Future<Map<String, dynamic>> atualizarCliente({
    required String id,
    required String tipoPessoa,
    required String nomeRazaoSocial,
    required String cpfCnpj,
    String? rgIe,
    String? email,
    String? telefone,
    String? status,
    String? observacoes,
  }) async {
    return _put('/api/v1/clientes/$id', {
      'tipoPessoa': tipoPessoa,
      'nomeRazaoSocial': nomeRazaoSocial,
      'cpfCnpj': cpfCnpj,
      if (rgIe != null && rgIe.isNotEmpty) 'rgIe': rgIe,
      if (email != null && email.isNotEmpty) 'email': email,
      if (telefone != null && telefone.isNotEmpty) 'telefone': telefone,
      'status': ?status,
      if (observacoes != null && observacoes.isNotEmpty) 'observacoes': observacoes,
    });
  }

  Future<void> removerCliente(String id) async => _delete('/api/v1/clientes/$id');

  Future<List<dynamic>> listarContatosCliente(String clienteId) async =>
      _getList('/api/v1/clientes/$clienteId/contatos');

  Future<Map<String, dynamic>> adicionarContatoCliente({
    required String clienteId,
    required String nome,
    String cargoFuncao = 'OUTRO',
    String? email,
    String? whatsapp,
  }) async {
    return _post('/api/v1/clientes/$clienteId/contatos', {
      'nome': nome,
      'cargoFuncao': cargoFuncao,
      if (email != null && email.isNotEmpty) 'email': email,
      if (whatsapp != null && whatsapp.isNotEmpty) 'whatsapp': whatsapp,
    });
  }

  Future<void> removerContatoCliente(String clienteId, String contatoId) async =>
      _delete('/api/v1/clientes/$clienteId/contatos/$contatoId');

  // --- Contratos ---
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

  Future<Map<String, dynamic>> atualizarContrato({
    required String id,
    required String numeroContrato,
    required String tipoContrato,
    String? clienteId,
    required String titulo,
    required String modalidadeCobranca,
    required double valorTotal,
    required String dataInicio,
    String? status,
  }) async {
    return _put('/api/v1/contratos/$id', {
      'numeroContrato': numeroContrato,
      'tipoContrato': tipoContrato,
      if (clienteId != null && clienteId.isNotEmpty) 'clienteId': clienteId,
      'titulo': titulo,
      'modalidadeCobranca': modalidadeCobranca,
      'valorTotal': valorTotal,
      'dataInicio': dataInicio,
      'status': ?status,
    });
  }

  Future<void> removerContrato(String id) async => _delete('/api/v1/contratos/$id');

  Future<List<dynamic>> gerarParcelas({
    required String contratoId,
    required int quantidadeParcelas,
    required String primeiroVencimento,
  }) async {
    final res = await _executarComRefresh(() => _http.post(
          Uri.parse('$baseUrl/api/v1/contratos/$contratoId/parcelas/gerar'),
          headers: _headers,
          body: jsonEncode({
            'quantidadeParcelas': quantidadeParcelas,
            'primeiroVencimento': primeiroVencimento,
          }),
        ));
    final decoded = res.body.isNotEmpty ? jsonDecode(res.body) : [];
    return decoded as List<dynamic>;
  }

  // --- Financeiro ---
  Future<List<dynamic>> listarContasBancarias() async => _getList('/api/v1/financeiro/contas-bancarias');
  Future<List<dynamic>> listarCategorias({String? tipo}) async =>
      _getList(tipo != null ? '/api/v1/financeiro/categorias?tipo=$tipo' : '/api/v1/financeiro/categorias');
  Future<List<dynamic>> listarContasPagar() async => _getList('/api/v1/financeiro/contas-pagar');

  Future<Map<String, dynamic>> obterFluxoCaixa() async => _getMap('/api/v1/financeiro/fluxo-caixa');

  Future<Map<String, dynamic>> criarContaPagar({
    required String categoriaId,
    required String descricao,
    required double valorOriginal,
    required String dataVencimento,
    String? formaPagamento,
  }) async {
    return _post('/api/v1/financeiro/contas-pagar', {
      'categoriaId': categoriaId,
      'descricao': descricao,
      'valorOriginal': valorOriginal,
      'dataVencimento': dataVencimento,
      if (formaPagamento != null && formaPagamento.isNotEmpty) 'formaPagamento': formaPagamento,
    });
  }

  Future<Map<String, dynamic>> atualizarContaPagar({
    required String id,
    required String categoriaId,
    required String descricao,
    required double valorOriginal,
    required String dataVencimento,
    String? formaPagamento,
  }) async {
    return _put('/api/v1/financeiro/contas-pagar/$id', {
      'categoriaId': categoriaId,
      'descricao': descricao,
      'valorOriginal': valorOriginal,
      'dataVencimento': dataVencimento,
      if (formaPagamento != null && formaPagamento.isNotEmpty) 'formaPagamento': formaPagamento,
    });
  }

  Future<Map<String, dynamic>> baixarContaPagar({
    required String contaPagarId,
    required String contaBancariaId,
    required String dataPagamento,
    required double valorPago,
    String? formaPagamento,
  }) async {
    return _post('/api/v1/financeiro/contas-pagar/$contaPagarId/baixar', {
      'contaBancariaId': contaBancariaId,
      'dataPagamento': dataPagamento,
      'valorPago': valorPago,
      if (formaPagamento != null && formaPagamento.isNotEmpty) 'formaPagamento': formaPagamento,
    });
  }

  Future<void> removerContaPagar(String id) async => _delete('/api/v1/financeiro/contas-pagar/$id');

  // --- Financeiro: Contas a Receber e Fornecedores ---

  Future<List<dynamic>> listarContasReceber() async => _getList('/api/v1/financeiro/contas-receber');

  Future<Map<String, dynamic>> criarContaReceber({
    required String categoriaId,
    required String descricao,
    required double valorOriginal,
    required String dataVencimento,
    String? clienteId,
    String? formaPagamento,
  }) async {
    return _post('/api/v1/financeiro/contas-receber', {
      'categoriaId': categoriaId,
      'descricao': descricao,
      'valorOriginal': valorOriginal,
      'dataVencimento': dataVencimento,
      if (clienteId != null && clienteId.isNotEmpty) 'clienteId': clienteId,
      if (formaPagamento != null && formaPagamento.isNotEmpty) 'formaPagamento': formaPagamento,
    });
  }

  Future<Map<String, dynamic>> receberContaReceber({
    required String contaReceberId,
    required String contaBancariaId,
    required String dataRecebimento,
    required double valorRecebido,
    String formaPagamento = 'PIX',
  }) async {
    return _post('/api/v1/financeiro/contas-receber/$contaReceberId/receber', {
      'contaBancariaId': contaBancariaId,
      'dataRecebimento': dataRecebimento,
      'valorRecebido': valorRecebido,
      'formaPagamento': formaPagamento,
    });
  }

  Future<void> removerContaReceber(String id) async => _delete('/api/v1/financeiro/contas-receber/$id');

  Future<List<dynamic>> listarFornecedores() async => _getList('/api/v1/financeiro/fornecedores');

  Future<Map<String, dynamic>> criarFornecedor({
    required String razaoSocial,
    String? cpfCnpj,
    String? email,
    String? telefone,
  }) async {
    return _post('/api/v1/financeiro/fornecedores', {
      'razaoSocial': razaoSocial,
      if (cpfCnpj != null && cpfCnpj.isNotEmpty) 'cpfCnpj': cpfCnpj,
      if (email != null && email.isNotEmpty) 'email': email,
      if (telefone != null && telefone.isNotEmpty) 'telefone': telefone,
    });
  }

  // --- Processos Juridicos, Equipe, Documentos & Prazos ---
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

  Future<Map<String, dynamic>> atualizarProcesso({
    required String id,
    required String numeroCnj,
    required String titulo,
    required String clienteId,
    required String areaDireito,
    String? tribunal,
    String? comarca,
    String? uf,
    String? status,
  }) async {
    return _put('/api/v1/processos/$id', {
      'numeroCnj': numeroCnj,
      'titulo': titulo,
      'clienteId': clienteId,
      'areaDireito': areaDireito,
      if (tribunal != null && tribunal.isNotEmpty) 'tribunal': tribunal,
      if (comarca != null && comarca.isNotEmpty) 'comarca': comarca,
      if (uf != null && uf.isNotEmpty) 'uf': uf,
      'status': ?status,
    });
  }

  Future<void> arquivarProcesso(String id) async => _delete('/api/v1/processos/$id');

  Future<Map<String, dynamic>> concluirPrazo(String prazoId) async =>
      _post('/api/v1/processos/prazos/$prazoId/concluir', {});

  Future<List<dynamic>> listarResponsaveisProcesso(String processoId) async =>
      _getList('/api/v1/processos/$processoId/responsaveis');

  Future<List<dynamic>> listarDocumentosProcesso(String processoId) async =>
      _getList('/api/v1/processos/$processoId/documentos');

  Future<List<dynamic>> listarAndamentosProcesso(String processoId) async =>
      _getList('/api/v1/processos/$processoId/andamentos');

  Future<Map<String, dynamic>> registrarAndamentoProcesso({
    required String processoId,
    required String titulo,
    String? descricao,
  }) async {
    return _post('/api/v1/processos/$processoId/andamentos', {
      'titulo': titulo,
      if (descricao != null && descricao.isNotEmpty) 'descricao': descricao,
    });
  }

  Future<List<dynamic>> listarPrazosDoProcesso(String processoId) async =>
      _getList('/api/v1/processos/$processoId/prazos');

  Future<Map<String, dynamic>> criarPrazoProcesso({
    required String processoId,
    required String tipo,
    required String titulo,
    required String dataLimiteIso,
    String prioridade = 'MEDIA',
  }) async {
    return _post('/api/v1/processos/$processoId/prazos', {
      'tipo': tipo,
      'titulo': titulo,
      'dataLimite': dataLimiteIso,
      'prioridade': prioridade,
    });
  }

  Future<List<dynamic>> listarPartesProcesso(String processoId) async =>
      _getList('/api/v1/processos/$processoId/partes');

  Future<Map<String, dynamic>> adicionarParteProcesso({
    required String processoId,
    required String nome,
    required String papel,
    String? advogadoNome,
    String? advogadoOab,
  }) async {
    return _post('/api/v1/processos/$processoId/partes', {
      'nome': nome,
      'papel': papel,
      if (advogadoNome != null && advogadoNome.isNotEmpty) 'advogadoNome': advogadoNome,
      if (advogadoOab != null && advogadoOab.isNotEmpty) 'advogadoOab': advogadoOab,
    });
  }

  // --- Tarefas ---
  Future<List<dynamic>> listarTarefas() async => _getList('/api/v1/tarefas');

  Future<Map<String, dynamic>> criarTarefa({
    required String titulo,
    String? descricao,
    String prioridade = 'MEDIA',
    String? clienteId,
    String? processoId,
  }) async {
    return _post('/api/v1/tarefas', {
      'titulo': titulo,
      if (descricao != null && descricao.isNotEmpty) 'descricao': descricao,
      'prioridade': prioridade,
      if (clienteId != null && clienteId.isNotEmpty) 'clienteId': clienteId,
      if (processoId != null && processoId.isNotEmpty) 'processoId': processoId,
    });
  }

  Future<Map<String, dynamic>> alterarStatusTarefa(String id, String status) async =>
      _patch('/api/v1/tarefas/$id/status?status=$status');

  Future<void> removerTarefa(String id) async => _delete('/api/v1/tarefas/$id');

  // --- Notificacoes ---
  Future<List<dynamic>> listarNotificacoes({bool apenasNaoLidas = false}) async =>
      _getList('/api/v1/notificacoes?apenasNaoLidas=$apenasNaoLidas');

  Future<Map<String, dynamic>> marcarNotificacaoLida(String id) async =>
      _patch('/api/v1/notificacoes/$id/ler');

  Future<Map<String, dynamic>> marcarTodasNotificacoesLidas() async =>
      _patch('/api/v1/notificacoes/ler-todas');

  Future<void> removerNotificacao(String id) async => _delete('/api/v1/notificacoes/$id');

  // --- Portal do Cliente (Gestao pelo Advogado + Consulta pelo Proprio Cliente) ---

  Future<Map<String, dynamic>?> consultarAcessoPortalCliente(String clienteId) async {
    final res = await _http.get(
      Uri.parse('$baseUrl/api/v1/clientes/$clienteId/acesso-portal'),
      headers: _headers,
    );
    if (res.statusCode == 404) return null;
    if (res.statusCode >= 200 && res.statusCode < 300) {
      return (res.body.isNotEmpty ? jsonDecode(res.body) : null) as Map<String, dynamic>?;
    }
    _lancarErro(res);
  }

  Future<Map<String, dynamic>> liberarAcessoPortalCliente({
    required String clienteId,
    String? email,
    required String senhaInicial,
  }) async {
    return _post('/api/v1/clientes/$clienteId/acesso-portal', {
      if (email != null && email.isNotEmpty) 'email': email,
      'senhaInicial': senhaInicial,
    });
  }

  Future<void> revogarAcessoPortalCliente(String clienteId) async =>
      _delete('/api/v1/clientes/$clienteId/acesso-portal');

  Future<List<dynamic>> listarMeusProcessosPortal() async =>
      _getList('/api/v1/portal-cliente/meus-processos');

  Future<Map<String, dynamic>> detalharMeuProcessoPortal(String processoId) async =>
      _getMap('/api/v1/portal-cliente/meus-processos/$processoId');

  Future<List<dynamic>> listarMeusContratosPortal() async =>
      _getList('/api/v1/portal-cliente/meus-contratos');

  Future<Uint8List> baixarDocumentoPortal(String processoId, String documentoId) async {
    final res = await _executarComRefresh(
      () => _http.get(
        Uri.parse('$baseUrl/api/v1/portal-cliente/meus-processos/$processoId/documentos/$documentoId/download'),
        headers: {if (_token != null) 'Authorization': 'Bearer $_token'},
      ),
    );
    return res.bodyBytes;
  }

  Future<Uint8List> baixarMeuProcessoPdfPortal(String processoId) async {
    final res = await _executarComRefresh(
      () => _http.get(
        Uri.parse('$baseUrl/api/v1/portal-cliente/meus-processos/$processoId/pdf'),
        headers: {if (_token != null) 'Authorization': 'Bearer $_token'},
      ),
    );
    return res.bodyBytes;
  }

  // --- Relatorios PDF & Dashboard Gerencial ---

  Future<Map<String, dynamic>> obterDashboardGerencial() async =>
      _getMap('/api/v1/relatorios/dashboard');

  Future<Uint8List> baixarFichaProcessoPdf(String processoId) async {
    final res = await _executarComRefresh(
      () => _http.get(
        Uri.parse('$baseUrl/api/v1/relatorios/processos/$processoId/pdf'),
        headers: {if (_token != null) 'Authorization': 'Bearer $_token'},
      ),
    );
    return res.bodyBytes;
  }

  Future<Uint8List> baixarFluxoCaixaPdf({String? dataInicio, String? dataFim}) async {
    final params = <String, String>{
      if (dataInicio != null && dataInicio.isNotEmpty) 'dataInicio': dataInicio,
      if (dataFim != null && dataFim.isNotEmpty) 'dataFim': dataFim,
    };
    final uri = Uri.parse('$baseUrl/api/v1/relatorios/financeiro/fluxo-caixa/pdf')
        .replace(queryParameters: params.isEmpty ? null : params);
    final res = await _executarComRefresh(
      () => _http.get(uri, headers: {if (_token != null) 'Authorization': 'Bearer $_token'}),
    );
    return res.bodyBytes;
  }

  // --- Upload Real Multipart (PDF / Imagens / DOCX / TXT) ---

  Future<Map<String, dynamic>> uploadDocumentoProcesso({
    required String processoId,
    required String nomeArquivo,
    required Uint8List bytes,
    String tipoPeca = 'PECA_PROCESSUAL',
    bool visivelCliente = true,
  }) async {
    final uri = Uri.parse('$baseUrl/api/v1/processos/$processoId/documentos/upload').replace(
      queryParameters: {
        'tipoPeca': tipoPeca,
        'visivelCliente': visivelCliente.toString(),
      },
    );
    return _uploadMultipart(uri, nomeArquivo, bytes);
  }

  Future<Map<String, dynamic>> uploadDocumentoContrato({
    required String contratoId,
    required String nomeArquivo,
    required Uint8List bytes,
  }) async {
    final uri = Uri.parse('$baseUrl/api/v1/contratos/$contratoId/documento/upload');
    return _uploadMultipart(uri, nomeArquivo, bytes);
  }

  Future<Map<String, dynamic>> uploadComprovanteContaPagar({
    required String contaPagarId,
    required String nomeArquivo,
    required Uint8List bytes,
  }) async {
    final uri = Uri.parse('$baseUrl/api/v1/financeiro/contas-pagar/$contaPagarId/comprovante/upload');
    return _uploadMultipart(uri, nomeArquivo, bytes);
  }

  Future<Map<String, dynamic>> _uploadMultipart(Uri uri, String nomeArquivo, Uint8List bytes) async {
    Future<http.Response> enviar() async {
      final req = http.MultipartRequest('POST', uri);
      if (_token != null) {
        req.headers['Authorization'] = 'Bearer $_token';
      }
      req.files.add(
        http.MultipartFile.fromBytes(
          'arquivo',
          bytes,
          filename: nomeArquivo,
          contentType: _inferirMediaType(nomeArquivo),
        ),
      );
      final streamed = await _http.send(req);
      return http.Response.fromStream(streamed);
    }

    final res = await _executarComRefresh(enviar);
    return (res.body.isNotEmpty ? jsonDecode(res.body) : <String, dynamic>{}) as Map<String, dynamic>;
  }

  MediaType _inferirMediaType(String nomeArquivo) {
    final lower = nomeArquivo.toLowerCase();
    if (lower.endsWith('.pdf')) return MediaType('application', 'pdf');
    if (lower.endsWith('.png')) return MediaType('image', 'png');
    if (lower.endsWith('.jpg') || lower.endsWith('.jpeg')) return MediaType('image', 'jpeg');
    if (lower.endsWith('.txt')) return MediaType('text', 'plain');
    if (lower.endsWith('.docx')) {
      return MediaType('application', 'vnd.openxmlformats-officedocument.wordprocessingml.document');
    }
    return MediaType('application', 'octet-stream');
  }

  // --- Helpers HTTP com Auto-Refresh em 401 ---

  Future<http.Response> _executarComRefresh(Future<http.Response> Function() chamada) async {
    var res = await chamada();
    if (res.statusCode == 401 && _refreshToken != null && _refreshToken!.isNotEmpty) {
      await renovarSessao();
      res = await chamada();
    }
    if (res.statusCode >= 200 && res.statusCode < 300) {
      return res;
    }
    _lancarErro(res);
  }

  Future<Map<String, dynamic>> _postPublic(String path, Map<String, dynamic> body) async {
    final res = await _http.post(
      Uri.parse('$baseUrl$path'),
      headers: const {'Content-Type': 'application/json'},
      body: jsonEncode(body),
    );
    if (res.statusCode >= 200 && res.statusCode < 300) {
      return (res.body.isNotEmpty ? jsonDecode(res.body) : <String, dynamic>{}) as Map<String, dynamic>;
    }
    _lancarErro(res);
  }

  Future<Map<String, dynamic>> _getMap(String path) async {
    final res = await _executarComRefresh(() => _http.get(Uri.parse('$baseUrl$path'), headers: _headers));
    return (res.body.isNotEmpty ? jsonDecode(res.body) : <String, dynamic>{}) as Map<String, dynamic>;
  }

  Future<List<dynamic>> _getList(String path) async {
    final res = await _executarComRefresh(() => _http.get(Uri.parse('$baseUrl$path'), headers: _headers));
    return (res.body.isNotEmpty ? jsonDecode(res.body) : <dynamic>[]) as List<dynamic>;
  }

  Future<Map<String, dynamic>> _post(String path, Map<String, dynamic> body) async {
    final res = await _executarComRefresh(
      () => _http.post(Uri.parse('$baseUrl$path'), headers: _headers, body: jsonEncode(body)),
    );
    return (res.body.isNotEmpty ? jsonDecode(res.body) : <String, dynamic>{}) as Map<String, dynamic>;
  }

  Future<Map<String, dynamic>> _put(String path, Map<String, dynamic> body) async {
    final res = await _executarComRefresh(
      () => _http.put(Uri.parse('$baseUrl$path'), headers: _headers, body: jsonEncode(body)),
    );
    return (res.body.isNotEmpty ? jsonDecode(res.body) : <String, dynamic>{}) as Map<String, dynamic>;
  }

  Future<Map<String, dynamic>> _patch(String path) async {
    final res = await _executarComRefresh(() => _http.patch(Uri.parse('$baseUrl$path'), headers: _headers));
    return (res.body.isNotEmpty ? jsonDecode(res.body) : <String, dynamic>{}) as Map<String, dynamic>;
  }

  Future<void> _delete(String path) async {
    await _executarComRefresh(() => _http.delete(Uri.parse('$baseUrl$path'), headers: _headers));
  }

  Never _lancarErro(http.Response res) {
    dynamic decoded;
    try {
      decoded = res.body.isNotEmpty ? jsonDecode(res.body) : null;
    } catch (_) {
      decoded = null;
    }
    final detail = decoded is Map ? (decoded['detail'] ?? decoded['title'] ?? res.body) : res.body;
    throw Exception('Erro ${res.statusCode}: $detail');
  }
}
