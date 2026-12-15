import 'package:flutter/material.dart';
import '../services/api_client.dart';
import 'auth_screen.dart';

class HomeScreen extends StatefulWidget {
  const HomeScreen({super.key, required this.api, required this.session});

  final ProjetoAdvogadoApiClient api;
  final Map<String, dynamic> session;

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  int _tabIndex = 0;
  List<dynamic> _funcionarios = [];
  List<dynamic> _tiposVinculo = [];
  List<dynamic> _grupos = [];
  List<dynamic> _clientes = [];
  List<dynamic> _contratos = [];
  List<dynamic> _contasBancarias = [];
  List<dynamic> _categoriasDespesa = [];
  List<dynamic> _contasPagar = [];
  Map<String, dynamic>? _fluxoCaixa;
  List<dynamic> _processos = [];
  List<dynamic> _prazosPendentes = [];
  bool _loading = true;
  String? _error;

  @override
  void initState() {
    super.initState();
    _carregarDados();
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
        widget.api.listarContasPagar(),
        widget.api.obterFluxoCaixa(),
        widget.api.listarProcessos(),
        widget.api.listarPrazosPendentes(),
      ]);
      setState(() {
        _funcionarios = results[0] as List<dynamic>;
        _tiposVinculo = results[1] as List<dynamic>;
        _grupos = results[2] as List<dynamic>;
        _clientes = results[3] as List<dynamic>;
        _contratos = results[4] as List<dynamic>;
        _contasBancarias = results[5] as List<dynamic>;
        _categoriasDespesa = results[6] as List<dynamic>;
        _contasPagar = results[7] as List<dynamic>;
        _fluxoCaixa = results[8] as Map<String, dynamic>;
        _processos = results[9] as List<dynamic>;
        _prazosPendentes = results[10] as List<dynamic>;
      });
    } catch (e) {
      setState(() => _error = e.toString().replaceFirst('Exception: ', ''));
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

  Future<void> _abrirDialogNovoFuncionario() async {
    if (_tiposVinculo.isEmpty) return;
    final nomeCtrl = TextEditingController();
    final docCtrl = TextEditingController();
    final oabCtrl = TextEditingController();
    final salarioCtrl = TextEditingController(text: '5000');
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
                TextField(controller: docCtrl, decoration: const InputDecoration(labelText: 'CPF ou CNPJ')),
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
                    cpfCnpj: docCtrl.text.trim(),
                    dataAdmissao: today,
                    oabNumero: oabCtrl.text.trim(),
                    remuneracaoBase: double.tryParse(salarioCtrl.text.replaceAll(',', '.')) ?? 0,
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
                TextField(controller: docCtrl, decoration: const InputDecoration(labelText: 'CPF ou CNPJ')),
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
                    cpfCnpj: docCtrl.text.trim(),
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
    final valorCtrl = TextEditingController(text: '3000');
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
                    valorTotal: double.tryParse(valorCtrl.text.replaceAll(',', '.')) ?? 0,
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
    final valorCtrl = TextEditingController(text: '500');
    final vencCtrl = TextEditingController(text: DateTime.now().toIso8601String().split('T').first);
    String selectedCatId = _categoriasDespesa.first['id'] as String;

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
                    valorOriginal: double.tryParse(valorCtrl.text.replaceAll(',', '.')) ?? 0,
                    dataVencimento: vencCtrl.text.trim(),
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

  Future<void> _pagarConta(Map<String, dynamic> cp) async {
    if (_contasBancarias.isEmpty) {
      _mostrarErro('Cadastre uma conta bancaria antes de baixar contas.');
      return;
    }
    try {
      final today = DateTime.now().toIso8601String().split('T').first;
      await widget.api.baixarContaPagar(
        contaPagarId: cp['id'] as String,
        contaBancariaId: _contasBancarias.first['id'] as String,
        dataPagamento: today,
        valorPago: (cp['saldoEmAberto'] as num).toDouble(),
      );
      await _carregarDados();
    } catch (e) {
      _mostrarErro(e);
    }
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
                TextField(controller: cnjCtrl, decoration: const InputDecoration(labelText: 'Numero CNJ')),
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

  Widget _buildProcessosTab() {
    return ListView(
      padding: const EdgeInsets.all(16),
      children: [
        if (_prazosPendentes.isNotEmpty) ...[
          Text('Prazos e Audiencias Pendentes (${_prazosPendentes.length})',
              style: Theme.of(context).textTheme.titleMedium),
          const SizedBox(height: 8),
          ..._prazosPendentes.map((pr) => Card(
                child: ListTile(
                  leading: const Icon(Icons.event_note),
                  title: Text('${pr['tipo']} — ${pr['titulo']}'),
                  subtitle: Text('${pr['numeroCnj']} • Limite: ${pr['dataLimite']}'),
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
          const SizedBox(height: 16),
        ],
        Text('Processos (${_processos.length})', style: Theme.of(context).textTheme.titleMedium),
        const SizedBox(height: 8),
        if (_processos.isEmpty)
          const Card(
            child: Padding(
              padding: EdgeInsets.all(16),
              child: Text('Nenhum processo cadastrado ainda. Toque em "+ Processo".'),
            ),
          )
        else
          ..._processos.map((p) => Card(
                child: ListTile(
                  leading: const Icon(Icons.gavel),
                  title: Text('${p['numeroCnj']} — ${p['titulo']}'),
                  subtitle: Text(
                    '${p['clienteNome']} • ${p['areaDireito']} • ${p['tribunal'] ?? ''} ${p['uf'] ?? ''}',
                  ),
                  trailing: Chip(label: Text('${p['status']}')),
                ),
              )),
      ],
    );
  }

  Widget _buildFinanceiroTab() {
    final fc = _fluxoCaixa;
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
                  Text('Saldo atual em contas: R\$ ${fc['saldoAtualContas']}'),
                  Text('Entradas realizadas: R\$ ${fc['totalEntradasRealizadas']}'),
                  Text('Saidas realizadas: R\$ ${fc['totalSaidasRealizadas']}'),
                  Text('A pagar previsto: R\$ ${fc['totalAPagarPrevisto']}'),
                  const Divider(),
                  Text(
                    'Saldo projetado final: R\$ ${fc['saldoProjetadoFinal']}',
                    style: Theme.of(context).textTheme.titleSmall,
                  ),
                ],
              ),
            ),
          ),
        const SizedBox(height: 16),
        Text('Contas a Pagar (${_contasPagar.length})', style: Theme.of(context).textTheme.titleMedium),
        const SizedBox(height: 8),
        if (_contasPagar.isEmpty)
          const Card(
            child: Padding(
              padding: EdgeInsets.all(16),
              child: Text('Nenhuma conta a pagar lancada. Toque em "+ Conta".'),
            ),
          )
        else
          ..._contasPagar.map((cp) {
            final pendente = cp['status'] == 'PENDENTE' || cp['status'] == 'PARCIAL';
            return Card(
              child: ListTile(
                leading: Icon(pendente ? Icons.pending_actions : Icons.check_circle),
                title: Text(cp['descricao'] ?? ''),
                subtitle: Text('${cp['categoriaNome']} • Venc: ${cp['dataVencimento']} • R\$ ${cp['valorOriginal']}'),
                trailing: pendente
                    ? FilledButton.tonal(onPressed: () => _pagarConta(cp as Map<String, dynamic>), child: const Text('Pagar'))
                    : Chip(label: Text('${cp['status']}')),
              ),
            );
          }),
      ],
    );
  }

  Future<void> _gerarFolhaMesAtual() async {
    try {
      final now = DateTime.now();
      final comp = '${now.year}-${now.month.toString().padLeft(2, '0')}-01';
      final res = await widget.api.gerarFolhaContasPagar(comp);
      await _carregarDados();
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(
            'Folha fechada: ${res['contasGeradas']} conta(s) gerada(s) '
            '(R\$ ${res['valorTotalGerado']}), ${res['ignoradasJaExistentes']} ja existente(s).',
          ),
        ),
      );
    } catch (e) {
      _mostrarErro(e);
    }
  }

  Widget _buildEquipeTab() {
    final gruposUsuario = (widget.session['grupos'] as List<dynamic>).join(', ');
    return ListView(
      padding: const EdgeInsets.all(16),
      children: [
        Card(
          child: ListTile(
            leading: const Icon(Icons.account_circle, size: 40),
            title: Text(widget.session['nome'] ?? ''),
            subtitle: Text('${widget.session['email']} • Grupos: $gruposUsuario'),
          ),
        ),
        const SizedBox(height: 16),
        Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            Text('Funcionarios (${_funcionarios.length})', style: Theme.of(context).textTheme.titleMedium),
            FilledButton.tonalIcon(
              onPressed: _funcionarios.isEmpty ? null : _gerarFolhaMesAtual,
              icon: const Icon(Icons.receipt_long, size: 18),
              label: const Text('Fechar Folha'),
            ),
          ],
        ),
        const SizedBox(height: 8),
        if (_funcionarios.isEmpty)
          const Card(child: Padding(padding: EdgeInsets.all(16), child: Text('Nenhum funcionario cadastrado.')))
        else
          ..._funcionarios.map((f) {
            final tv = f['tipoVinculo'] as Map<String, dynamic>;
            return Card(
              child: ListTile(
                leading: const Icon(Icons.badge),
                title: Text(f['nomeCompleto'] ?? ''),
                subtitle: Text('${tv['nome']} • Status: ${f['status']}'),
                trailing: f['remuneracaoBase'] != null ? Text('R\$ ${f['remuneracaoBase']}') : null,
              ),
            );
          }),
        const SizedBox(height: 16),
        Text('Grupos de Acesso (${_grupos.length})', style: Theme.of(context).textTheme.titleMedium),
        const SizedBox(height: 8),
        ..._grupos.map((g) {
          final perms = (g['permissoes'] as List<dynamic>).length;
          return Card(
            child: ListTile(
              leading: const Icon(Icons.security),
              title: Text(g['nome'] ?? ''),
              subtitle: Text(g['descricao'] ?? ''),
              trailing: Chip(label: Text('$perms perms')),
            ),
          );
        }),
      ],
    );
  }

  Widget _buildClientesTab() {
    return ListView(
      padding: const EdgeInsets.all(16),
      children: [
        Text('Clientes (${_clientes.length})', style: Theme.of(context).textTheme.titleMedium),
        const SizedBox(height: 8),
        if (_clientes.isEmpty)
          const Card(
            child: Padding(
              padding: EdgeInsets.all(16),
              child: Text('Nenhum cliente cadastrado ainda. Toque em "+ Cliente".'),
            ),
          )
        else
          ..._clientes.map((c) => Card(
                child: ListTile(
                  leading: Icon(c['tipoPessoa'] == 'PJ' ? Icons.business : Icons.person),
                  title: Text(c['nomeRazaoSocial'] ?? ''),
                  subtitle: Text('${c['tipoPessoa']} • Doc: ${c['cpfCnpj']} • ${c['status']}'),
                ),
              )),
      ],
    );
  }

  Widget _buildContratosTab() {
    return ListView(
      padding: const EdgeInsets.all(16),
      children: [
        Text('Contratos (${_contratos.length})', style: Theme.of(context).textTheme.titleMedium),
        const SizedBox(height: 8),
        if (_contratos.isEmpty)
          const Card(
            child: Padding(
              padding: EdgeInsets.all(16),
              child: Text('Nenhum contrato cadastrado ainda. Toque em "+ Contrato".'),
            ),
          )
        else
          ..._contratos.map((ctr) => Card(
                child: ListTile(
                  leading: const Icon(Icons.description),
                  title: Text('${ctr['numeroContrato']} — ${ctr['titulo']}'),
                  subtitle: Text(
                    '${ctr['clienteNome'] ?? 'Sem cliente'} • ${ctr['modalidadeCobranca']} • R\$ ${ctr['valorTotal']}',
                  ),
                  trailing: Chip(label: Text('${ctr['status']}')),
                ),
              )),
      ],
    );
  }

  @override
  Widget build(BuildContext context) {
    final escritorio = widget.session['escritorio'] as Map<String, dynamic>;
    final fabLabels = ['Funcionario', 'Cliente', 'Contrato', 'Conta', 'Processo'];
    final fabIcons = [Icons.person_add, Icons.group_add, Icons.note_add, Icons.payments, Icons.gavel];
    final fabActions = [
      _abrirDialogNovoFuncionario,
      _abrirDialogNovoCliente,
      _abrirDialogNovoContrato,
      _abrirDialogNovaContaPagar,
      _abrirDialogNovoProcesso,
    ];

    return Scaffold(
      appBar: AppBar(
        title: Text(escritorio['nomeFantasia'] ?? escritorio['razaoSocial']),
        actions: [
          IconButton(icon: const Icon(Icons.refresh), onPressed: _carregarDados),
          IconButton(
            icon: const Icon(Icons.logout),
            onPressed: () {
              widget.api.setToken(null);
              Navigator.of(context).pushReplacement(
                MaterialPageRoute(builder: (_) => AuthScreen(api: widget.api)),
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
        onDestinationSelected: (i) => setState(() => _tabIndex = i),
        destinations: const [
          NavigationDestination(icon: Icon(Icons.badge_outlined), selectedIcon: Icon(Icons.badge), label: 'Equipe'),
          NavigationDestination(icon: Icon(Icons.people_outline), selectedIcon: Icon(Icons.people), label: 'Clientes'),
          NavigationDestination(icon: Icon(Icons.description_outlined), selectedIcon: Icon(Icons.description), label: 'Contratos'),
          NavigationDestination(icon: Icon(Icons.account_balance_wallet_outlined), selectedIcon: Icon(Icons.account_balance_wallet), label: 'Financeiro'),
          NavigationDestination(icon: Icon(Icons.gavel_outlined), selectedIcon: Icon(Icons.gavel), label: 'Processos'),
        ],
      ),
      body: _loading
          ? const Center(child: CircularProgressIndicator())
          : _error != null
              ? Center(child: Padding(padding: const EdgeInsets.all(24), child: Text(_error!)))
              : [_buildEquipeTab(), _buildClientesTab(), _buildContratosTab(), _buildFinanceiroTab(), _buildProcessosTab()][_tabIndex],
    );
  }
}
