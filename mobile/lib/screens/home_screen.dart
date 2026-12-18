import 'package:flutter/material.dart';
import '../services/api_client.dart';
import '../utils/formatadores_br.dart';
import 'admin_screen.dart';
import 'auth_screen.dart';
import 'dashboard_screen.dart';
import 'detalhes_sheets.dart';
import 'minha_conta_dialog.dart';
import 'notificacoes_sheet.dart';

class HomeScreen extends StatefulWidget {
  const HomeScreen({super.key, required this.api, required this.session});

  final ProjetoAdvogadoApiClient api;
  final Map<String, dynamic> session;

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  int _tabIndex = 0;
  String _financeiroSubTab = 'PAGAR';
  String _juridicoSubTab = 'PROCESSOS';
  final _buscaCtrl = TextEditingController();
  String _termoBusca = '';

  List<dynamic> _funcionarios = [];
  List<dynamic> _tiposVinculo = [];
  List<dynamic> _grupos = [];
  List<dynamic> _clientes = [];
  List<dynamic> _contratos = [];
  List<dynamic> _contasBancarias = [];
  List<dynamic> _categoriasDespesa = [];
  List<dynamic> _categoriasReceita = [];
  List<dynamic> _contasPagar = [];
  List<dynamic> _contasReceber = [];
  List<dynamic> _fornecedores = [];
  Map<String, dynamic>? _fluxoCaixa;
  List<dynamic> _processos = [];
  List<dynamic> _prazosPendentes = [];
  List<dynamic> _tarefas = [];
  List<dynamic> _notificacoes = [];

  bool _loading = true;
  String? _error;

  @override
  void initState() {
    super.initState();
    _carregarDados();
  }

  @override
  void dispose() {
    _buscaCtrl.dispose();
    super.dispose();
  }

  Future<void> _carregarDados() async {
    setState(() {
      _loading = true;
      _error = null;
    });
    try {
      final results = await Future.wait([
        widget.api.listarFuncionarios(),
        widget.api.listarTiposVinculo(),
        widget.api.listarGrupos(),
        widget.api.listarClientes(),
        widget.api.listarContratos(),
        widget.api.listarContasBancarias(),
        widget.api.listarCategorias(tipo: 'DESPESA'),
        widget.api.listarCategorias(tipo: 'RECEITA'),
        widget.api.listarContasPagar(),
        widget.api.listarContasReceber(),
        widget.api.listarFornecedores(),
        widget.api.obterFluxoCaixa(),
        widget.api.listarProcessos(),
        widget.api.listarPrazosPendentes(),
        widget.api.listarTarefas(),
        widget.api.listarNotificacoes(),
      ]);
      if (!mounted) return;
      setState(() {
        _funcionarios = results[0] as List<dynamic>;
        _tiposVinculo = results[1] as List<dynamic>;
        _grupos = results[2] as List<dynamic>;
        _clientes = results[3] as List<dynamic>;
        _contratos = results[4] as List<dynamic>;
        _contasBancarias = results[5] as List<dynamic>;
        _categoriasDespesa = results[6] as List<dynamic>;
        _categoriasReceita = results[7] as List<dynamic>;
        _contasPagar = results[8] as List<dynamic>;
        _contasReceber = results[9] as List<dynamic>;
        _fornecedores = results[10] as List<dynamic>;
        _fluxoCaixa = results[11] as Map<String, dynamic>;
        _processos = results[12] as List<dynamic>;
        _prazosPendentes = results[13] as List<dynamic>;
        _tarefas = results[14] as List<dynamic>;
        _notificacoes = results[15] as List<dynamic>;
      });
    } catch (e) {
      if (mounted) {
        setState(() => _error = e.toString().replaceFirst('Exception: ', ''));
      }
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  void _mostrarErro(Object e) {
    if (!mounted) return;
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(content: Text(e.toString().replaceFirst('Exception: ', ''))),
    );
  }

  bool _combinaBusca(List<Object?> campos) {
    if (_termoBusca.isEmpty) return true;
    final q = _termoBusca.toLowerCase();
    return campos.any((c) => '${c ?? ''}'.toLowerCase().contains(q));
  }

  Widget _buildBarraBusca(String dica) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 12),
      child: TextField(
        controller: _buscaCtrl,
        decoration: InputDecoration(
          hintText: dica,
          prefixIcon: const Icon(Icons.search),
          suffixIcon: _termoBusca.isNotEmpty
              ? IconButton(
                  icon: const Icon(Icons.clear),
                  onPressed: () {
                    _buscaCtrl.clear();
                    setState(() => _termoBusca = '');
                  },
                )
              : null,
          border: const OutlineInputBorder(),
          isDense: true,
        ),
        onChanged: (v) => setState(() => _termoBusca = v.trim()),
      ),
    );
  }

  // --- Dialogs de Criacao (com mascaras BR) ---

  Future<void> _abrirDialogNovoFuncionario() async {
    if (_tiposVinculo.isEmpty) return;
    final nomeCtrl = TextEditingController();
    final docCtrl = TextEditingController();
    final oabCtrl = TextEditingController();
    final salarioCtrl = TextEditingController(text: '5000,00');
    String selectedTipoId = _tiposVinculo.first['id'] as String;

    final created = await showDialog<bool>(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setDialogState) => AlertDialog(
          title: const Text('Novo Funcionario'),
          content: SingleChildScrollView(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                DropdownButtonFormField<String>(
                  initialValue: selectedTipoId,
                  decoration: const InputDecoration(labelText: 'Tipo de Vinculo'),
                  items: _tiposVinculo
                      .map((tv) => DropdownMenuItem<String>(
                            value: tv['id'] as String,
                            child: Text('${tv['nome']} (${tv['codigo']})'),
                          ))
                      .toList(),
                  onChanged: (v) {
                    if (v != null) setDialogState(() => selectedTipoId = v);
                  },
                ),
                TextField(controller: nomeCtrl, decoration: const InputDecoration(labelText: 'Nome completo')),
                TextField(
                  controller: docCtrl,
                  keyboardType: TextInputType.number,
                  inputFormatters: [CpfCnpjInputFormatter()],
                  decoration: const InputDecoration(labelText: 'CPF ou CNPJ'),
                ),
                TextField(controller: oabCtrl, decoration: const InputDecoration(labelText: 'OAB (opcional)')),
                TextField(
                  controller: salarioCtrl,
                  keyboardType: TextInputType.number,
                  decoration: const InputDecoration(labelText: 'Remuneracao base (R\$)'),
                ),
              ],
            ),
          ),
          actions: [
            TextButton(onPressed: () => Navigator.pop(ctx, false), child: const Text('Cancelar')),
            FilledButton(
              onPressed: () async {
                try {
                  final today = DateTime.now().toIso8601String().split('T').first;
                  await widget.api.criarFuncionario(
                    tipoVinculoId: selectedTipoId,
                    nomeCompleto: nomeCtrl.text.trim(),
                    cpfCnpj: FormatadoresBr.apenasDigitos(docCtrl.text),
                    dataAdmissao: today,
                    oabNumero: oabCtrl.text.trim(),
                    remuneracaoBase: FormatadoresBr.parseMoeda(salarioCtrl.text),
                  );
                  if (ctx.mounted) Navigator.pop(ctx, true);
                } catch (e) {
                  _mostrarErro(e);
                }
              },
              child: const Text('Salvar'),
            ),
          ],
        ),
      ),
    );
    if (created == true) await _carregarDados();
  }

  Future<void> _abrirDialogNovoCliente() async {
    String tipoPessoa = 'PF';
    final nomeCtrl = TextEditingController();
    final docCtrl = TextEditingController();
    final rgIeCtrl = TextEditingController();
    final emailCtrl = TextEditingController();
    final telCtrl = TextEditingController();

    final created = await showDialog<bool>(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setDialogState) => AlertDialog(
          title: const Text('Novo Cliente'),
          content: SingleChildScrollView(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                DropdownButtonFormField<String>(
                  initialValue: tipoPessoa,
                  decoration: const InputDecoration(labelText: 'Tipo'),
                  items: const [
                    DropdownMenuItem(value: 'PF', child: Text('Pessoa Fisica (PF)')),
                    DropdownMenuItem(value: 'PJ', child: Text('Pessoa Juridica (PJ)')),
                  ],
                  onChanged: (v) {
                    if (v != null) setDialogState(() => tipoPessoa = v);
                  },
                ),
                TextField(controller: nomeCtrl, decoration: const InputDecoration(labelText: 'Nome / Razao Social')),
                TextField(
                  controller: docCtrl,
                  keyboardType: TextInputType.number,
                  inputFormatters: [CpfCnpjInputFormatter()],
                  decoration: const InputDecoration(labelText: 'CPF ou CNPJ'),
                ),
                TextField(controller: rgIeCtrl, decoration: const InputDecoration(labelText: 'RG / IE (opcional)')),
                TextField(controller: emailCtrl, decoration: const InputDecoration(labelText: 'E-mail (opcional)')),
                TextField(controller: telCtrl, decoration: const InputDecoration(labelText: 'Telefone (opcional)')),
              ],
            ),
          ),
          actions: [
            TextButton(onPressed: () => Navigator.pop(ctx, false), child: const Text('Cancelar')),
            FilledButton(
              onPressed: () async {
                try {
                  await widget.api.criarCliente(
                    tipoPessoa: tipoPessoa,
                    nomeRazaoSocial: nomeCtrl.text.trim(),
                    cpfCnpj: FormatadoresBr.apenasDigitos(docCtrl.text),
                    rgIe: rgIeCtrl.text.trim(),
                    email: emailCtrl.text.trim(),
                    telefone: telCtrl.text.trim(),
                  );
                  if (ctx.mounted) Navigator.pop(ctx, true);
                } catch (e) {
                  _mostrarErro(e);
                }
              },
              child: const Text('Salvar'),
            ),
          ],
        ),
      ),
    );
    if (created == true) await _carregarDados();
  }

  Future<void> _abrirDialogNovoContrato() async {
    if (_clientes.isEmpty) {
      _mostrarErro('Cadastre pelo menos um cliente antes de criar um contrato de honorarios.');
      return;
    }
    final numCtrl = TextEditingController(text: 'CTR-${DateTime.now().millisecondsSinceEpoch % 10000}');
    final tituloCtrl = TextEditingController();
    final valorCtrl = TextEditingController(text: '3.000,00');
    String selectedClienteId = _clientes.first['id'] as String;
    String modalidade = 'PARCELADO';

    final created = await showDialog<bool>(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setDialogState) => AlertDialog(
          title: const Text('Novo Contrato de Honorarios'),
          content: SingleChildScrollView(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                DropdownButtonFormField<String>(
                  initialValue: selectedClienteId,
                  decoration: const InputDecoration(labelText: 'Cliente'),
                  items: _clientes
                      .map((c) => DropdownMenuItem<String>(
                            value: c['id'] as String,
                            child: Text(c['nomeRazaoSocial'] as String),
                          ))
                      .toList(),
                  onChanged: (v) {
                    if (v != null) setDialogState(() => selectedClienteId = v);
                  },
                ),
                TextField(controller: numCtrl, decoration: const InputDecoration(labelText: 'Numero do Contrato')),
                TextField(controller: tituloCtrl, decoration: const InputDecoration(labelText: 'Titulo / Objeto')),
                DropdownButtonFormField<String>(
                  initialValue: modalidade,
                  decoration: const InputDecoration(labelText: 'Modalidade'),
                  items: const [
                    DropdownMenuItem(value: 'PARCELADO', child: Text('Parcelado')),
                    DropdownMenuItem(value: 'FIXO_MENSAL', child: Text('Fixo Mensal')),
                    DropdownMenuItem(value: 'EXITO', child: Text('Exito')),
                    DropdownMenuItem(value: 'MISTO', child: Text('Misto')),
                  ],
                  onChanged: (v) {
                    if (v != null) setDialogState(() => modalidade = v);
                  },
                ),
                TextField(
                  controller: valorCtrl,
                  keyboardType: TextInputType.number,
                  decoration: const InputDecoration(labelText: 'Valor Total (R\$)'),
                ),
              ],
            ),
          ),
          actions: [
            TextButton(onPressed: () => Navigator.pop(ctx, false), child: const Text('Cancelar')),
            FilledButton(
              onPressed: () async {
                try {
                  final today = DateTime.now().toIso8601String().split('T').first;
                  await widget.api.criarContrato(
                    numeroContrato: numCtrl.text.trim(),
                    tipoContrato: 'HONORARIOS_CLIENTE',
                    clienteId: selectedClienteId,
                    titulo: tituloCtrl.text.trim(),
                    modalidadeCobranca: modalidade,
                    valorTotal: FormatadoresBr.parseMoeda(valorCtrl.text),
                    dataInicio: today,
                  );
                  if (ctx.mounted) Navigator.pop(ctx, true);
                } catch (e) {
                  _mostrarErro(e);
                }
              },
              child: const Text('Salvar'),
            ),
          ],
        ),
      ),
    );
    if (created == true) await _carregarDados();
  }

  Future<void> _abrirDialogNovaContaPagar() async {
    if (_categoriasDespesa.isEmpty) {
      _mostrarErro('Nenhuma categoria de despesa disponivel.');
      return;
    }
    final descCtrl = TextEditingController();
    final valorCtrl = TextEditingController(text: '500,00');
    final vencCtrl = TextEditingController(text: DateTime.now().toIso8601String().split('T').first);
    String selectedCatId = _categoriasDespesa.first['id'] as String;
    String formaPagamento = 'PIX';

    final created = await showDialog<bool>(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setDialogState) => AlertDialog(
          title: const Text('Nova Conta a Pagar'),
          content: SingleChildScrollView(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                DropdownButtonFormField<String>(
                  initialValue: selectedCatId,
                  decoration: const InputDecoration(labelText: 'Categoria'),
                  items: _categoriasDespesa
                      .map((c) => DropdownMenuItem<String>(
                            value: c['id'] as String,
                            child: Text('${c['codigo']} - ${c['nome']}'),
                          ))
                      .toList(),
                  onChanged: (v) {
                    if (v != null) setDialogState(() => selectedCatId = v);
                  },
                ),
                TextField(controller: descCtrl, decoration: const InputDecoration(labelText: 'Descricao')),
                TextField(
                  controller: valorCtrl,
                  keyboardType: TextInputType.number,
                  decoration: const InputDecoration(labelText: 'Valor (R\$)'),
                ),
                TextField(controller: vencCtrl, decoration: const InputDecoration(labelText: 'Vencimento (AAAA-MM-DD)')),
                DropdownButtonFormField<String>(
                  initialValue: formaPagamento,
                  decoration: const InputDecoration(labelText: 'Forma de Pagamento'),
                  items: const [
                    DropdownMenuItem(value: 'PIX', child: Text('PIX')),
                    DropdownMenuItem(value: 'BOLETO', child: Text('Boleto')),
                    DropdownMenuItem(value: 'TRANSFERENCIA', child: Text('Transferencia')),
                    DropdownMenuItem(value: 'CARTAO', child: Text('Cartao')),
                    DropdownMenuItem(value: 'DINHEIRO', child: Text('Dinheiro')),
                  ],
                  onChanged: (v) {
                    if (v != null) setDialogState(() => formaPagamento = v);
                  },
                ),
              ],
            ),
          ),
          actions: [
            TextButton(onPressed: () => Navigator.pop(ctx, false), child: const Text('Cancelar')),
            FilledButton(
              onPressed: () async {
                try {
                  await widget.api.criarContaPagar(
                    categoriaId: selectedCatId,
                    descricao: descCtrl.text.trim(),
                    valorOriginal: FormatadoresBr.parseMoeda(valorCtrl.text),
                    dataVencimento: vencCtrl.text.trim(),
                    formaPagamento: formaPagamento,
                  );
                  if (ctx.mounted) Navigator.pop(ctx, true);
                } catch (e) {
                  _mostrarErro(e);
                }
              },
              child: const Text('Salvar'),
            ),
          ],
        ),
      ),
    );
    if (created == true) await _carregarDados();
  }

  Future<void> _abrirDialogNovoProcesso() async {
    if (_clientes.isEmpty) {
      _mostrarErro('Cadastre pelo menos um cliente antes de criar um processo.');
      return;
    }
    final cnjCtrl = TextEditingController();
    final tituloCtrl = TextEditingController();
    final tribunalCtrl = TextEditingController(text: 'TJPR');
    final comarcaCtrl = TextEditingController(text: 'Curitiba');
    final ufCtrl = TextEditingController(text: 'PR');
    String selectedClienteId = _clientes.first['id'] as String;
    String areaDireito = 'CIVEL';

    final created = await showDialog<bool>(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setDialogState) => AlertDialog(
          title: const Text('Novo Processo Juridico'),
          content: SingleChildScrollView(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                DropdownButtonFormField<String>(
                  initialValue: selectedClienteId,
                  decoration: const InputDecoration(labelText: 'Cliente'),
                  items: _clientes
                      .map((c) => DropdownMenuItem<String>(
                            value: c['id'] as String,
                            child: Text(c['nomeRazaoSocial'] as String),
                          ))
                      .toList(),
                  onChanged: (v) {
                    if (v != null) setDialogState(() => selectedClienteId = v);
                  },
                ),
                TextField(
                  controller: cnjCtrl,
                  keyboardType: TextInputType.number,
                  inputFormatters: [CnjInputFormatter()],
                  decoration: const InputDecoration(labelText: 'Numero CNJ'),
                ),
                TextField(controller: tituloCtrl, decoration: const InputDecoration(labelText: 'Titulo da Acao')),
                DropdownButtonFormField<String>(
                  initialValue: areaDireito,
                  decoration: const InputDecoration(labelText: 'Area do Direito'),
                  items: const [
                    DropdownMenuItem(value: 'CIVEL', child: Text('Civel')),
                    DropdownMenuItem(value: 'TRABALHISTA', child: Text('Trabalhista')),
                    DropdownMenuItem(value: 'TRIBUTARIO', child: Text('Tributario')),
                    DropdownMenuItem(value: 'EMPRESARIAL', child: Text('Empresarial')),
                    DropdownMenuItem(value: 'PENAL', child: Text('Penal')),
                    DropdownMenuItem(value: 'FAMILIA', child: Text('Familia')),
                    DropdownMenuItem(value: 'PREVIDENCIARIO', child: Text('Previdenciario')),
                  ],
                  onChanged: (v) {
                    if (v != null) setDialogState(() => areaDireito = v);
                  },
                ),
                TextField(controller: tribunalCtrl, decoration: const InputDecoration(labelText: 'Tribunal (ex: TJPR)')),
                TextField(controller: comarcaCtrl, decoration: const InputDecoration(labelText: 'Comarca')),
                TextField(controller: ufCtrl, decoration: const InputDecoration(labelText: 'UF (2 letras)')),
              ],
            ),
          ),
          actions: [
            TextButton(onPressed: () => Navigator.pop(ctx, false), child: const Text('Cancelar')),
            FilledButton(
              onPressed: () async {
                try {
                  await widget.api.criarProcesso(
                    numeroCnj: cnjCtrl.text.trim(),
                    titulo: tituloCtrl.text.trim(),
                    clienteId: selectedClienteId,
                    areaDireito: areaDireito,
                    tribunal: tribunalCtrl.text.trim(),
                    comarca: comarcaCtrl.text.trim(),
                    uf: ufCtrl.text.trim(),
                  );
                  if (ctx.mounted) Navigator.pop(ctx, true);
                } catch (e) {
                  _mostrarErro(e);
                }
              },
              child: const Text('Salvar'),
            ),
          ],
        ),
      ),
    );
    if (created == true) await _carregarDados();
  }

  Future<void> _abrirDialogNovaTarefa() async {
    final tituloCtrl = TextEditingController();
    final descCtrl = TextEditingController();
    String prioridade = 'MEDIA';

    final created = await showDialog<bool>(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setDialogState) => AlertDialog(
          title: const Text('Nova Tarefa'),
          content: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              TextField(controller: tituloCtrl, decoration: const InputDecoration(labelText: 'Titulo da tarefa')),
              TextField(controller: descCtrl, decoration: const InputDecoration(labelText: 'Descricao (opcional)')),
              DropdownButtonFormField<String>(
                initialValue: prioridade,
                decoration: const InputDecoration(labelText: 'Prioridade'),
                items: const [
                  DropdownMenuItem(value: 'BAIXA', child: Text('Baixa')),
                  DropdownMenuItem(value: 'MEDIA', child: Text('Media')),
                  DropdownMenuItem(value: 'ALTA', child: Text('Alta')),
                  DropdownMenuItem(value: 'URGENTE', child: Text('Urgente')),
                ],
                onChanged: (v) {
                  if (v != null) setDialogState(() => prioridade = v);
                },
              ),
            ],
          ),
          actions: [
            TextButton(onPressed: () => Navigator.pop(ctx, false), child: const Text('Cancelar')),
            FilledButton(
              onPressed: () async {
                try {
                  await widget.api.criarTarefa(
                    titulo: tituloCtrl.text.trim(),
                    descricao: descCtrl.text.trim(),
                    prioridade: prioridade,
                  );
                  if (ctx.mounted) Navigator.pop(ctx, true);
                } catch (e) {
                  _mostrarErro(e);
                }
              },
              child: const Text('Salvar'),
            ),
          ],
        ),
      ),
    );
    if (created == true) await _carregarDados();
  }

  Future<void> _gerarFolhaMesAtual() async {
    try {
      final now = DateTime.now();
      final comp = '${now.year}-${now.month.toString().padLeft(2, '0')}-01';
      final res = await widget.api.gerarFolhaContasPagar(competencia: comp);
      await _carregarDados();
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(
            'Folha fechada: ${res['contasGeradas']} conta(s) gerada(s) '
            '(${FormatadoresBr.moeda(res['valorTotalGerado'])}), '
            '${res['ignoradasJaExistentes']} ja existente(s).',
          ),
        ),
      );
    } catch (e) {
      _mostrarErro(e);
    }
  }

  // --- Abas ---

  Widget _buildEquipeTab() {
    final gruposUsuario = ((widget.session['grupos'] as List<dynamic>?) ?? const []).join(', ');
    final filtrados = _funcionarios.where((f) => _combinaBusca([f['nomeCompleto'], f['cpfCnpj'], f['status']])).toList();
    return ListView(
      padding: const EdgeInsets.all(16),
      children: [
        Card(
          child: ListTile(
            leading: const Icon(Icons.account_circle, size: 40),
            title: Text('${widget.session['nome'] ?? ''}'),
            subtitle: Text('${widget.session['email'] ?? ''} • Grupos: $gruposUsuario'),
          ),
        ),
        const SizedBox(height: 12),
        _buildBarraBusca('Buscar funcionario por nome ou documento...'),
        Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            Text('Funcionarios (${filtrados.length})', style: Theme.of(context).textTheme.titleMedium),
            FilledButton.tonalIcon(
              onPressed: _funcionarios.isEmpty ? null : _gerarFolhaMesAtual,
              icon: const Icon(Icons.receipt_long, size: 18),
              label: const Text('Fechar Folha'),
            ),
          ],
        ),
        const SizedBox(height: 8),
        if (filtrados.isEmpty)
          const Card(child: Padding(padding: EdgeInsets.all(16), child: Text('Nenhum funcionario encontrado.')))
        else
          ...filtrados.map((f) {
            final tv = f['tipoVinculo'] as Map<String, dynamic>;
            return Card(
              child: ListTile(
                leading: const Icon(Icons.badge),
                title: Text('${f['nomeCompleto'] ?? ''}'),
                subtitle: Text('${tv['nome']} • ${FormatadoresBr.cpfOuCnpj('${f['cpfCnpj'] ?? ''}')} • ${f['status']}'),
                trailing: f['remuneracaoBase'] != null ? Text(FormatadoresBr.moeda(f['remuneracaoBase'])) : null,
              ),
            );
          }),
        const SizedBox(height: 16),
        Text('Grupos de Acesso (${_grupos.length})', style: Theme.of(context).textTheme.titleMedium),
        const SizedBox(height: 8),
        ..._grupos.map((g) {
          final perms = ((g['permissoes'] as List<dynamic>?) ?? const []).length;
          return Card(
            child: ListTile(
              leading: const Icon(Icons.security),
              title: Text('${g['nome'] ?? ''}'),
              subtitle: Text('${g['descricao'] ?? ''}'),
              trailing: Chip(label: Text('$perms perms')),
            ),
          );
        }),
      ],
    );
  }

  Widget _buildClientesTab() {
    final filtrados = _clientes
        .where((c) => _combinaBusca([c['nomeRazaoSocial'], c['cpfCnpj'], c['email'], c['status']]))
        .toList();
    return ListView(
      padding: const EdgeInsets.all(16),
      children: [
        _buildBarraBusca('Buscar cliente por nome, CPF ou CNPJ...'),
        Text('Clientes (${filtrados.length}) — toque para detalhar/editar', style: Theme.of(context).textTheme.titleMedium),
        const SizedBox(height: 8),
        if (filtrados.isEmpty)
          const Card(
            child: Padding(
              padding: EdgeInsets.all(16),
              child: Text('Nenhum cliente encontrado.'),
            ),
          )
        else
          ...filtrados.map((c) => Card(
                child: ListTile(
                  leading: Icon(c['tipoPessoa'] == 'PJ' ? Icons.business : Icons.person),
                  title: Text('${c['nomeRazaoSocial'] ?? ''}'),
                  subtitle: Text(
                    '${c['tipoPessoa']} • ${FormatadoresBr.cpfOuCnpj('${c['cpfCnpj'] ?? ''}')} • ${c['status']}',
                  ),
                  trailing: const Icon(Icons.chevron_right),
                  onTap: () async {
                    final ok = await abrirDetalheCliente(
                      context: context,
                      api: widget.api,
                      cliente: c as Map<String, dynamic>,
                      onError: _mostrarErro,
                    );
                    if (ok) await _carregarDados();
                  },
                ),
              )),
      ],
    );
  }

  Widget _buildContratosTab() {
    final filtrados = _contratos
        .where((ctr) => _combinaBusca([ctr['numeroContrato'], ctr['titulo'], ctr['clienteNome'], ctr['status']]))
        .toList();
    return ListView(
      padding: const EdgeInsets.all(16),
      children: [
        _buildBarraBusca('Buscar contrato por numero, titulo ou cliente...'),
        Text('Contratos (${filtrados.length}) — toque para detalhar/editar', style: Theme.of(context).textTheme.titleMedium),
        const SizedBox(height: 8),
        if (filtrados.isEmpty)
          const Card(child: Padding(padding: EdgeInsets.all(16), child: Text('Nenhum contrato encontrado.')))
        else
          ...filtrados.map((ctr) => Card(
                child: ListTile(
                  leading: const Icon(Icons.description),
                  title: Text('${ctr['numeroContrato']} — ${ctr['titulo']}'),
                  subtitle: Text(
                    '${ctr['clienteNome'] ?? ctr['fornecedorNome'] ?? 'Sem vinculo'} • ${ctr['modalidadeCobranca']} • ${FormatadoresBr.moeda(ctr['valorTotal'])}',
                  ),
                  trailing: Chip(label: Text('${ctr['status']}')),
                  onTap: () async {
                    final ok = await abrirDetalheContrato(
                      context: context,
                      api: widget.api,
                      contrato: ctr as Map<String, dynamic>,
                      onError: _mostrarErro,
                    );
                    if (ok) await _carregarDados();
                  },
                ),
              )),
      ],
    );
  }

  Widget _buildFinanceiroTab() {
    final fc = _fluxoCaixa;
    final pagarFiltradas = _contasPagar
        .where((cp) => _combinaBusca([cp['descricao'], cp['categoriaNome'], cp['status'], cp['formaPagamento']]))
        .toList();
    final receberFiltradas = _contasReceber
        .where((cr) => _combinaBusca([cr['descricao'], cr['clienteNome'], cr['categoriaNome'], cr['status']]))
        .toList();
    final fornFiltrados = _fornecedores
        .where((f) => _combinaBusca([f['razaoSocial'], f['cpfCnpj'], f['email']]))
        .toList();

    return ListView(
      padding: const EdgeInsets.all(16),
      children: [
        if (fc != null)
          Card(
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text('Fluxo de Caixa (${fc['dataInicio']} a ${fc['dataFim']})',
                      style: Theme.of(context).textTheme.titleMedium),
                  const SizedBox(height: 10),
                  Text('Saldo atual em contas: ${FormatadoresBr.moeda(fc['saldoAtualContas'])}'),
                  Text('Entradas realizadas: ${FormatadoresBr.moeda(fc['totalEntradasRealizadas'])}'),
                  Text('Saidas realizadas: ${FormatadoresBr.moeda(fc['totalSaidasRealizadas'])}'),
                  Text('A pagar previsto: ${FormatadoresBr.moeda(fc['totalAPagarPrevisto'])}'),
                  const Divider(),
                  Text(
                    'Saldo projetado final: ${FormatadoresBr.moeda(fc['saldoProjetadoFinal'])}',
                    style: Theme.of(context).textTheme.titleSmall,
                  ),
                ],
              ),
            ),
          ),
        const SizedBox(height: 12),
        SegmentedButton<String>(
          segments: [
            ButtonSegment(value: 'PAGAR', label: Text('A Pagar (${_contasPagar.length})')),
            ButtonSegment(value: 'RECEBER', label: Text('A Receber (${_contasReceber.length})')),
            ButtonSegment(value: 'FORNECEDORES', label: Text('Fornecedores (${_fornecedores.length})')),
          ],
          selected: {_financeiroSubTab},
          onSelectionChanged: (s) => setState(() => _financeiroSubTab = s.first),
        ),
        const SizedBox(height: 12),
        _buildBarraBusca('Buscar por descricao, cliente, fornecedor ou status...'),
        if (_financeiroSubTab == 'PAGAR') ...[
          Text('Contas a Pagar (${pagarFiltradas.length}) — toque para detalhar/pagar',
              style: Theme.of(context).textTheme.titleMedium),
          const SizedBox(height: 8),
          if (pagarFiltradas.isEmpty)
            const Card(child: Padding(padding: EdgeInsets.all(16), child: Text('Nenhuma conta a pagar encontrada.')))
          else
            ...pagarFiltradas.map((cp) {
              final pendente = cp['status'] == 'PENDENTE' || cp['status'] == 'PARCIAL';
              final forma = cp['formaPagamento'] != null ? ' • ${cp['formaPagamento']}' : '';
              return Card(
                child: ListTile(
                  leading: Icon(pendente ? Icons.pending_actions : Icons.check_circle),
                  title: Text('${cp['descricao'] ?? ''}'),
                  subtitle: Text(
                    '${cp['categoriaNome']} • Venc: ${cp['dataVencimento']} • ${FormatadoresBr.moeda(cp['valorOriginal'])}$forma',
                  ),
                  trailing: Chip(label: Text('${cp['status']}')),
                  onTap: () async {
                    final ok = await abrirDetalheContaPagar(
                      context: context,
                      api: widget.api,
                      conta: cp as Map<String, dynamic>,
                      contasBancarias: _contasBancarias,
                      onError: _mostrarErro,
                    );
                    if (ok) await _carregarDados();
                  },
                ),
              );
            }),
        ] else if (_financeiroSubTab == 'RECEBER') ...[
          Text('Contas a Receber (${receberFiltradas.length})', style: Theme.of(context).textTheme.titleMedium),
          const SizedBox(height: 8),
          if (receberFiltradas.isEmpty)
            const Card(child: Padding(padding: EdgeInsets.all(16), child: Text('Nenhuma conta a receber encontrada.')))
          else
            ...receberFiltradas.map((cr) {
              final pendente = cr['status'] == 'PENDENTE' || cr['status'] == 'PARCIAL';
              return Card(
                child: ListTile(
                  leading: Icon(pendente ? Icons.trending_up : Icons.check_circle, color: Colors.green),
                  title: Text('${cr['descricao'] ?? ''}'),
                  subtitle: Text(
                    '${cr['clienteNome'] ?? cr['categoriaNome'] ?? ''} • Venc: ${cr['dataVencimento']} • ${FormatadoresBr.moeda(cr['valorOriginal'])}',
                  ),
                  trailing: pendente && _contasBancarias.isNotEmpty
                      ? FilledButton.tonal(
                          onPressed: () async {
                            try {
                              await widget.api.receberContaReceber(
                                contaReceberId: cr['id'] as String,
                                contaBancariaId: _contasBancarias.first['id'] as String,
                                dataRecebimento: DateTime.now().toIso8601String().substring(0, 10),
                                valorRecebido: ((cr['saldoEmAberto'] ?? cr['valorOriginal']) as num).toDouble(),
                              );
                              await _carregarDados();
                            } catch (e) {
                              _mostrarErro(e);
                            }
                          },
                          child: const Text('Receber'),
                        )
                      : Chip(label: Text('${cr['status']}')),
                ),
              );
            }),
        ] else ...[
          Text('Fornecedores (${fornFiltrados.length})', style: Theme.of(context).textTheme.titleMedium),
          const SizedBox(height: 8),
          if (fornFiltrados.isEmpty)
            const Card(child: Padding(padding: EdgeInsets.all(16), child: Text('Nenhum fornecedor cadastrado.')))
          else
            ...fornFiltrados.map((f) => Card(
                  child: ListTile(
                    leading: const Icon(Icons.store_outlined),
                    title: Text('${f['razaoSocial'] ?? ''}'),
                    subtitle: Text(
                      '${f['cpfCnpj'] != null ? FormatadoresBr.cpfOuCnpj('${f['cpfCnpj']}') : 'Sem doc'} • ${f['email'] ?? ''}',
                    ),
                  ),
                )),
        ],
      ],
    );
  }

  Future<void> _abrirDialogNovaContaReceber() async {
    if (_categoriasReceita.isEmpty) {
      _mostrarErro('Cadastre ao menos uma categoria de RECEITA primeiro.');
      return;
    }
    final descCtrl = TextEditingController();
    final valCtrl = TextEditingController(text: '1500,00');
    final vencCtrl = TextEditingController(text: DateTime.now().toIso8601String().substring(0, 10));
    String catId = _categoriasReceita.first['id'] as String;
    String? cliId = _clientes.isNotEmpty ? _clientes.first['id'] as String : null;

    final ok = await showDialog<bool>(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setD) => AlertDialog(
          title: const Text('Nova Conta a Receber'),
          content: SingleChildScrollView(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                TextField(controller: descCtrl, decoration: const InputDecoration(labelText: 'Descricao')),
                TextField(
                  controller: valCtrl,
                  keyboardType: TextInputType.number,
                  decoration: const InputDecoration(labelText: 'Valor (R\$)'),
                ),
                TextField(controller: vencCtrl, decoration: const InputDecoration(labelText: 'Vencimento (AAAA-MM-DD)')),
                if (_clientes.isNotEmpty)
                  DropdownButtonFormField<String>(
                    initialValue: cliId,
                    decoration: const InputDecoration(labelText: 'Cliente'),
                    items: _clientes
                        .map((c) => DropdownMenuItem(value: c['id'] as String, child: Text('${c['nomeRazaoSocial']}')))
                        .toList(),
                    onChanged: (v) => setD(() => cliId = v),
                  ),
              ],
            ),
          ),
          actions: [
            TextButton(onPressed: () => Navigator.pop(ctx, false), child: const Text('Cancelar')),
            FilledButton(
              onPressed: () async {
                try {
                  await widget.api.criarContaReceber(
                    categoriaId: catId,
                    descricao: descCtrl.text.trim(),
                    valorOriginal: FormatadoresBr.parseMoeda(valCtrl.text),
                    dataVencimento: vencCtrl.text.trim(),
                    clienteId: cliId,
                  );
                  if (ctx.mounted) Navigator.pop(ctx, true);
                } catch (e) {
                  _mostrarErro(e);
                }
              },
              child: const Text('Salvar'),
            ),
          ],
        ),
      ),
    );
    if (ok == true) await _carregarDados();
  }

  Future<void> _abrirDialogNovoFornecedor() async {
    final razaoCtrl = TextEditingController();
    final docCtrl = TextEditingController();
    final emailCtrl = TextEditingController();

    final ok = await showDialog<bool>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('Novo Fornecedor'),
        content: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            TextField(controller: razaoCtrl, decoration: const InputDecoration(labelText: 'Razao Social / Nome')),
            TextField(
              controller: docCtrl,
              inputFormatters: [CpfCnpjInputFormatter()],
              decoration: const InputDecoration(labelText: 'CPF ou CNPJ (opcional)'),
            ),
            TextField(controller: emailCtrl, decoration: const InputDecoration(labelText: 'E-mail (opcional)')),
          ],
        ),
        actions: [
          TextButton(onPressed: () => Navigator.pop(ctx, false), child: const Text('Cancelar')),
          FilledButton(
            onPressed: () async {
              try {
                await widget.api.criarFornecedor(
                  razaoSocial: razaoCtrl.text.trim(),
                  cpfCnpj: FormatadoresBr.apenasDigitos(docCtrl.text),
                  email: emailCtrl.text.trim(),
                );
                if (ctx.mounted) Navigator.pop(ctx, true);
              } catch (e) {
                _mostrarErro(e);
              }
            },
            child: const Text('Salvar'),
          ),
        ],
      ),
    );
    if (ok == true) await _carregarDados();
  }

  Widget _buildJuridicoTab() {
    final processosFiltrados = _processos
        .where((p) => _combinaBusca([p['numeroCnj'], p['titulo'], p['clienteNome'], p['tribunal']]))
        .toList();
    final tarefasFiltradas = _tarefas
        .where((t) => _combinaBusca([t['titulo'], t['descricao'], t['status'], t['prioridade']]))
        .toList();

    return ListView(
      padding: const EdgeInsets.all(16),
      children: [
        SegmentedButton<String>(
          segments: [
            ButtonSegment(value: 'PROCESSOS', label: Text('Processos (${_processos.length})')),
            ButtonSegment(value: 'PRAZOS', label: Text('Prazos (${_prazosPendentes.length})')),
            ButtonSegment(value: 'TAREFAS', label: Text('Tarefas (${_tarefas.length})')),
          ],
          selected: {_juridicoSubTab},
          onSelectionChanged: (s) => setState(() => _juridicoSubTab = s.first),
        ),
        const SizedBox(height: 12),
        _buildBarraBusca('Buscar por CNJ, titulo, cliente ou tarefa...'),
        if (_juridicoSubTab == 'PROCESSOS') ...[
          if (processosFiltrados.isEmpty)
            const Card(child: Padding(padding: EdgeInsets.all(16), child: Text('Nenhum processo encontrado.')))
          else
            ...processosFiltrados.map((p) => Card(
                  child: ListTile(
                    leading: const Icon(Icons.gavel),
                    title: Text('${FormatadoresBr.cnj('${p['numeroCnj'] ?? ''}')} — ${p['titulo']}'),
                    subtitle: Text('${p['clienteNome']} • ${p['areaDireito']} • ${p['tribunal'] ?? ''} ${p['uf'] ?? ''}'),
                    trailing: Chip(label: Text('${p['status']}')),
                    onTap: () async {
                      final ok = await abrirDetalheProcesso(
                        context: context,
                        api: widget.api,
                        processo: p as Map<String, dynamic>,
                        onError: _mostrarErro,
                      );
                      if (ok) await _carregarDados();
                    },
                  ),
                )),
        ] else if (_juridicoSubTab == 'PRAZOS') ...[
          if (_prazosPendentes.isEmpty)
            const Card(child: Padding(padding: EdgeInsets.all(16), child: Text('Nenhum prazo pendente.')))
          else
            ..._prazosPendentes.map((pr) => Card(
                  child: ListTile(
                    leading: const Icon(Icons.event_note),
                    title: Text('${pr['tipo']} — ${pr['titulo']}'),
                    subtitle: Text('${FormatadoresBr.cnj('${pr['numeroCnj'] ?? ''}')} • Limite: ${pr['dataLimite']}'),
                    trailing: FilledButton.tonal(
                      onPressed: () async {
                        try {
                          await widget.api.concluirPrazo(pr['id'] as String);
                          await _carregarDados();
                        } catch (e) {
                          _mostrarErro(e);
                        }
                      },
                      child: const Text('Concluir'),
                    ),
                  ),
                )),
        ] else ...[
          if (tarefasFiltradas.isEmpty)
            const Card(child: Padding(padding: EdgeInsets.all(16), child: Text('Nenhuma tarefa cadastrada.')))
          else
            ...tarefasFiltradas.map((t) {
              final concluida = t['status'] == 'CONCLUIDA';
              return Card(
                child: ListTile(
                  leading: Icon(concluida ? Icons.check_box : Icons.check_box_outline_blank),
                  title: Text(
                    '${t['titulo'] ?? ''}',
                    style: TextStyle(decoration: concluida ? TextDecoration.lineThrough : null),
                  ),
                  subtitle: Text('Prioridade: ${t['prioridade']} • Status: ${t['status']}'),
                  trailing: Row(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      if (!concluida)
                        IconButton(
                          icon: const Icon(Icons.done),
                          tooltip: 'Concluir tarefa',
                          onPressed: () async {
                            await widget.api.alterarStatusTarefa(t['id'] as String, 'CONCLUIDA');
                            await _carregarDados();
                          },
                        ),
                      IconButton(
                        icon: const Icon(Icons.delete_outline),
                        tooltip: 'Remover tarefa',
                        onPressed: () async {
                          await widget.api.removerTarefa(t['id'] as String);
                          await _carregarDados();
                        },
                      ),
                    ],
                  ),
                ),
              );
            }),
        ],
      ],
    );
  }

  @override
  Widget build(BuildContext context) {
    final escritorio = (widget.session['escritorio'] as Map<String, dynamic>?) ?? const {};
    final gruposSessao = (widget.session['grupos'] as List<dynamic>?) ?? const [];
    final isAdmin = gruposSessao.any((g) => '$g'.toLowerCase() == 'socio administrador');
    final naoLidas = _notificacoes.where((n) => n['lida'] != true).length;

    final isTarefaFab = _tabIndex == 4 && _juridicoSubTab == 'TAREFAS';
    final finFabLabel = _financeiroSubTab == 'RECEBER'
        ? 'Receber'
        : (_financeiroSubTab == 'FORNECEDORES' ? 'Fornecedor' : 'Conta');
    final finFabAction = _financeiroSubTab == 'RECEBER'
        ? _abrirDialogNovaContaReceber
        : (_financeiroSubTab == 'FORNECEDORES' ? _abrirDialogNovoFornecedor : _abrirDialogNovaContaPagar);
    final fabLabels = ['Funcionario', 'Cliente', 'Contrato', finFabLabel, isTarefaFab ? 'Tarefa' : 'Processo'];
    final fabIcons = [
      Icons.person_add,
      Icons.group_add,
      Icons.note_add,
      Icons.payments,
      isTarefaFab ? Icons.add_task : Icons.gavel,
    ];
    final fabActions = [
      _abrirDialogNovoFuncionario,
      _abrirDialogNovoCliente,
      _abrirDialogNovoContrato,
      finFabAction,
      isTarefaFab ? _abrirDialogNovaTarefa : _abrirDialogNovoProcesso,
    ];

    return Scaffold(
      appBar: AppBar(
        title: Text('${escritorio['nomeFantasia'] ?? escritorio['razaoSocial'] ?? 'Projeto Advogado'}'),
        actions: [
          IconButton(
            tooltip: 'Dashboard Gerencial',
            icon: const Icon(Icons.analytics_outlined),
            onPressed: () {
              Navigator.of(context).push(
                MaterialPageRoute(builder: (_) => DashboardScreen(api: widget.api)),
              );
            },
          ),
          if (isAdmin)
            IconButton(
              tooltip: 'Painel Admin & LGPD',
              icon: const Icon(Icons.admin_panel_settings_outlined),
              onPressed: () {
                Navigator.of(context).push(
                  MaterialPageRoute(builder: (_) => AdminScreen(api: widget.api)),
                );
              },
            ),
          IconButton(
            tooltip: 'Notificacoes',
            onPressed: () => abrirCentralNotificacoes(
              context: context,
              api: widget.api,
              notificacoesIniciais: _notificacoes,
              aoAtualizar: _carregarDados,
            ),
            icon: Badge.count(
              count: naoLidas,
              isLabelVisible: naoLidas > 0,
              child: const Icon(Icons.notifications_outlined),
            ),
          ),
          IconButton(icon: const Icon(Icons.refresh), onPressed: _carregarDados),
          IconButton(
            tooltip: 'Excluir minha conta',
            icon: const Icon(Icons.no_accounts_outlined),
            onPressed: () {
              abrirDialogoExcluirMinhaConta(
                context: context,
                api: widget.api,
                isClientePortal: false,
                isSocioAdmin: isAdmin,
              );
            },
          ),
          IconButton(
            icon: const Icon(Icons.logout),
            onPressed: () async {
              await widget.api.logout();
              if (!context.mounted) return;
              Navigator.of(context).pushReplacement(
                MaterialPageRoute(
                  builder: (_) => AuthScreen(api: widget.api, tentarRestaurarSessao: false),
                ),
              );
            },
          ),
        ],
      ),
      floatingActionButton: FloatingActionButton.extended(
        onPressed: fabActions[_tabIndex],
        icon: Icon(fabIcons[_tabIndex]),
        label: Text(fabLabels[_tabIndex]),
      ),
      bottomNavigationBar: NavigationBar(
        selectedIndex: _tabIndex,
        onDestinationSelected: (i) {
          _buscaCtrl.clear();
          setState(() {
            _tabIndex = i;
            _termoBusca = '';
          });
        },
        destinations: const [
          NavigationDestination(icon: Icon(Icons.badge_outlined), selectedIcon: Icon(Icons.badge), label: 'Equipe'),
          NavigationDestination(icon: Icon(Icons.people_outline), selectedIcon: Icon(Icons.people), label: 'Clientes'),
          NavigationDestination(icon: Icon(Icons.description_outlined), selectedIcon: Icon(Icons.description), label: 'Contratos'),
          NavigationDestination(icon: Icon(Icons.account_balance_wallet_outlined), selectedIcon: Icon(Icons.account_balance_wallet), label: 'Financeiro'),
          NavigationDestination(icon: Icon(Icons.gavel_outlined), selectedIcon: Icon(Icons.gavel), label: 'Juridico'),
        ],
      ),
      body: _loading
          ? const Center(child: CircularProgressIndicator())
          : _error != null
              ? Center(child: Padding(padding: const EdgeInsets.all(24), child: Text(_error!)))
              : [
                  _buildEquipeTab(),
                  _buildClientesTab(),
                  _buildContratosTab(),
                  _buildFinanceiroTab(),
                  _buildJuridicoTab(),
                ][_tabIndex],
    );
  }
}
