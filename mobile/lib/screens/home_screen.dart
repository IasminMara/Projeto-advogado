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
  List<dynamic> _funcionarios = [];
  List<dynamic> _tiposVinculo = [];
  List<dynamic> _grupos = [];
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
      ]);
      setState(() {
        _funcionarios = results[0];
        _tiposVinculo = results[1];
        _grupos = results[2];
      });
    } catch (e) {
      setState(() => _error = e.toString().replaceFirst('Exception: ', ''));
    } finally {
      if (mounted) setState(() => _loading = false);
    }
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
              },
              child: const Text('Salvar'),
            ),
          ],
        ),
      ),
    );

    if (created == true) {
      await _carregarDados();
    }
  }

  @override
  Widget build(BuildContext context) {
    final escritorio = widget.session['escritorio'] as Map<String, dynamic>;
    final gruposUsuario = (widget.session['grupos'] as List<dynamic>).join(', ');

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
        onPressed: _abrirDialogNovoFuncionario,
        icon: const Icon(Icons.person_add),
        label: const Text('Funcionario'),
      ),
      body: _loading
          ? const Center(child: CircularProgressIndicator())
          : _error != null
              ? Center(child: Padding(padding: const EdgeInsets.all(24), child: Text(_error!)))
              : ListView(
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
                    Text('Funcionarios (${_funcionarios.length})',
                        style: Theme.of(context).textTheme.titleMedium),
                    const SizedBox(height: 8),
                    if (_funcionarios.isEmpty)
                      const Card(
                        child: Padding(
                          padding: EdgeInsets.all(16),
                          child: Text('Nenhum funcionario cadastrado ainda. Toque em "+ Funcionario".'),
                        ),
                      )
                    else
                      ..._funcionarios.map((f) {
                        final tv = f['tipoVinculo'] as Map<String, dynamic>;
                        return Card(
                          child: ListTile(
                            leading: const Icon(Icons.badge),
                            title: Text(f['nomeCompleto'] ?? ''),
                            subtitle: Text('${tv['nome']} • Status: ${f['status']}'),
                            trailing: f['remuneracaoBase'] != null
                                ? Text('R\$ ${f['remuneracaoBase']}')
                                : null,
                          ),
                        );
                      }),
                    const SizedBox(height: 16),
                    Text('Grupos de Acesso (${_grupos.length})',
                        style: Theme.of(context).textTheme.titleMedium),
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
                ),
    );
  }
}
