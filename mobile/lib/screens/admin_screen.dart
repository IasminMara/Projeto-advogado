import 'package:flutter/material.dart';
import '../services/api_client.dart';
import '../utils/formatadores_br.dart';

class AdminScreen extends StatefulWidget {
  const AdminScreen({super.key, required this.api});

  final ProjetoAdvogadoApiClient api;

  @override
  State<AdminScreen> createState() => _AdminScreenState();
}

class _AdminScreenState extends State<AdminScreen> {
  List<dynamic> _usuarios = [];
  List<dynamic> _grupos = [];
  List<dynamic> _permissoes = [];
  List<dynamic> _auditoria = [];
  String _filtroEntidade = '';
  bool _loading = true;
  String? _erro;

  Map<String, dynamic>? _ultimaFolha;
  bool _gerandoFolha = false;

  final _competenciaCtrl = TextEditingController(
    text: '${DateTime.now().toIso8601String().substring(0, 7)}-01',
  );
  final _vencimentoCtrl = TextEditingController(
    text: '${DateTime.now().toIso8601String().substring(0, 7)}-05',
  );

  @override
  void initState() {
    super.initState();
    _carregar();
  }

  @override
  void dispose() {
    _competenciaCtrl.dispose();
    _vencimentoCtrl.dispose();
    super.dispose();
  }

  Future<void> _carregar() async {
    setState(() {
      _loading = true;
      _erro = null;
    });
    try {
      final res = await Future.wait([
        widget.api.listarUsuarios(),
        widget.api.listarGrupos(),
        widget.api.listarPermissoes(),
        widget.api.listarAuditoria(entidade: _filtroEntidade),
      ]);
      if (!mounted) return;
      setState(() {
        _usuarios = res[0];
        _grupos = res[1];
        _permissoes = res[2];
        _auditoria = res[3];
      });
    } catch (e) {
      if (mounted) {
        setState(() => _erro = e.toString().replaceFirst('Exception: ', ''));
      }
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  void _mostrarMsg(String msg) {
    if (!mounted) return;
    ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(msg)));
  }

  Future<void> _abrirDialogNovoUsuario() async {
    final nomeCtrl = TextEditingController();
    final emailCtrl = TextEditingController();
    final senhaCtrl = TextEditingController();
    String? grupoSelecionado = _grupos.isNotEmpty ? _grupos.first['id'] as String : null;

    final ok = await showDialog<bool>(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setD) => AlertDialog(
          title: const Text('Novo Usuario da Equipe'),
          content: SingleChildScrollView(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                TextField(controller: nomeCtrl, decoration: const InputDecoration(labelText: 'Nome completo')),
                TextField(
                  controller: emailCtrl,
                  keyboardType: TextInputType.emailAddress,
                  decoration: const InputDecoration(labelText: 'E-mail'),
                ),
                TextField(
                  controller: senhaCtrl,
                  obscureText: true,
                  decoration: const InputDecoration(labelText: 'Senha inicial (min. 6 caracteres)'),
                ),
                if (_grupos.isNotEmpty)
                  DropdownButtonFormField<String>(
                    initialValue: grupoSelecionado,
                    decoration: const InputDecoration(labelText: 'Grupo RBAC'),
                    items: _grupos
                        .map((g) => DropdownMenuItem(value: g['id'] as String, child: Text('${g['nome']}')))
                        .toList(),
                    onChanged: (v) => setD(() => grupoSelecionado = v),
                  ),
              ],
            ),
          ),
          actions: [
            TextButton(onPressed: () => Navigator.pop(ctx, false), child: const Text('Cancelar')),
            FilledButton(
              onPressed: () async {
                try {
                  await widget.api.criarUsuario(
                    nome: nomeCtrl.text.trim(),
                    email: emailCtrl.text.trim(),
                    senha: senhaCtrl.text,
                    grupoIds: grupoSelecionado != null ? [grupoSelecionado!] : const [],
                  );
                  if (ctx.mounted) Navigator.pop(ctx, true);
                } catch (e) {
                  _mostrarMsg(e.toString().replaceFirst('Exception: ', ''));
                }
              },
              child: const Text('Criar Usuario'),
            ),
          ],
        ),
      ),
    );
    if (ok == true) {
      _mostrarMsg('Usuario criado com sucesso!');
      await _carregar();
    }
  }

  Future<void> _abrirDialogNovoGrupo() async {
    final nomeCtrl = TextEditingController();
    final descCtrl = TextEditingController();
    final selecionadas = <String>{};

    final ok = await showDialog<bool>(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setD) => AlertDialog(
          title: const Text('Novo Grupo de Acesso (RBAC)'),
          content: SizedBox(
            width: 380,
            child: SingleChildScrollView(
              child: Column(
                mainAxisSize: MainAxisSize.min,
                children: [
                  TextField(controller: nomeCtrl, decoration: const InputDecoration(labelText: 'Nome do Grupo')),
                  TextField(controller: descCtrl, decoration: const InputDecoration(labelText: 'Descricao (opcional)')),
                  const SizedBox(height: 12),
                  const Align(
                    alignment: Alignment.centerLeft,
                    child: Text('Permissoes:', style: TextStyle(fontWeight: FontWeight.bold)),
                  ),
                  ..._permissoes.take(15).map((p) {
                    final cod = '${p['codigo']}';
                    return CheckboxListTile(
                      dense: true,
                      contentPadding: EdgeInsets.zero,
                      title: Text(cod),
                      subtitle: Text('${p['descricao'] ?? ''}'),
                      value: selecionadas.contains(cod),
                      onChanged: (v) => setD(() {
                        if (v == true) {
                          selecionadas.add(cod);
                        } else {
                          selecionadas.remove(cod);
                        }
                      }),
                    );
                  }),
                ],
              ),
            ),
          ),
          actions: [
            TextButton(onPressed: () => Navigator.pop(ctx, false), child: const Text('Cancelar')),
            FilledButton(
              onPressed: () async {
                try {
                  await widget.api.criarGrupo(
                    nome: nomeCtrl.text.trim(),
                    descricao: descCtrl.text.trim(),
                    codigosPermissoes: selecionadas.toList(),
                  );
                  if (ctx.mounted) Navigator.pop(ctx, true);
                } catch (e) {
                  _mostrarMsg(e.toString().replaceFirst('Exception: ', ''));
                }
              },
              child: const Text('Criar Grupo'),
            ),
          ],
        ),
      ),
    );
    if (ok == true) {
      _mostrarMsg('Grupo RBAC criado com sucesso!');
      await _carregar();
    }
  }

  Future<void> _executarFolha() async {
    setState(() => _gerandoFolha = true);
    try {
      final resp = await widget.api.gerarFolhaContasPagar(
        competencia: _competenciaCtrl.text.trim(),
        dataVencimentoPadrao: _vencimentoCtrl.text.trim(),
      );
      if (!mounted) return;
      setState(() => _ultimaFolha = resp);
      _mostrarMsg('Folha processada: ${resp['contasGeradas']} conta(s) a pagar gerada(s)!');
    } catch (e) {
      _mostrarMsg(e.toString().replaceFirst('Exception: ', ''));
    } finally {
      if (mounted) setState(() => _gerandoFolha = false);
    }
  }

  Widget _buildUsuariosEGruposTab() {
    return ListView(
      padding: const EdgeInsets.all(16),
      children: [
        Row(
          children: [
            Expanded(
              child: Text('Usuarios do Escritorio (${_usuarios.length})', style: Theme.of(context).textTheme.titleMedium),
            ),
            FilledButton.icon(
              onPressed: _abrirDialogNovoUsuario,
              icon: const Icon(Icons.person_add, size: 18),
              label: const Text('Novo Usuario'),
            ),
          ],
        ),
        const SizedBox(height: 8),
        if (_usuarios.isEmpty)
          const Card(child: Padding(padding: EdgeInsets.all(16), child: Text('Nenhum usuario cadastrado.')))
        else
          ..._usuarios.map((u) {
            final ativo = u['ativo'] == true;
            final grupos = (u['grupos'] as List<dynamic>?)?.join(', ') ?? 'Sem grupo';
            return Card(
              child: ListTile(
                leading: CircleAvatar(
                  backgroundColor: ativo ? Colors.green.shade100 : Colors.grey.shade300,
                  child: Icon(Icons.person, color: ativo ? Colors.green.shade800 : Colors.grey.shade700),
                ),
                title: Text('${u['nome'] ?? ''}'),
                subtitle: Text('${u['email'] ?? ''}\nGrupos: $grupos'),
                isThreeLine: true,
                trailing: Switch(
                  value: ativo,
                  onChanged: (novoValor) async {
                    try {
                      await widget.api.alterarAtivoUsuario(u['id'] as String, novoValor);
                      await _carregar();
                    } catch (e) {
                      _mostrarMsg(e.toString().replaceFirst('Exception: ', ''));
                    }
                  },
                ),
              ),
            );
          }),
        const SizedBox(height: 20),
        Row(
          children: [
            Expanded(
              child: Text('Grupos RBAC (${_grupos.length})', style: Theme.of(context).textTheme.titleMedium),
            ),
            OutlinedButton.icon(
              onPressed: _abrirDialogNovoGrupo,
              icon: const Icon(Icons.security, size: 18),
              label: const Text('Novo Grupo'),
            ),
          ],
        ),
        const SizedBox(height: 8),
        ..._grupos.map((g) {
          final perms = (g['permissoes'] as List<dynamic>?) ?? const [];
          return Card(
            child: ListTile(
              leading: Icon(g['sistemaPadrao'] == true ? Icons.verified_user : Icons.shield_outlined),
              title: Text('${g['nome'] ?? ''}'),
              subtitle: Text('${g['descricao'] ?? 'Grupo customizado'} • ${perms.length} permissao(oes)'),
              trailing: Chip(label: Text(g['ativo'] == true ? 'Ativo' : 'Inativo')),
            ),
          );
        }),
      ],
    );
  }

  Widget _buildFolhaRhTab() {
    return ListView(
      padding: const EdgeInsets.all(16),
      children: [
        Card(
          child: Padding(
            padding: const EdgeInsets.all(16),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                Row(
                  children: [
                    const Icon(Icons.payments_outlined, size: 28),
                    const SizedBox(width: 10),
                    Expanded(
                      child: Text(
                        'Fechamento de Folha RH -> Contas a Pagar',
                        style: Theme.of(context).textTheme.titleMedium,
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 8),
                const Text(
                  'Gera automaticamente os titulos em Contas a Pagar para todos os funcionarios ativos '
                  '(CLT, PJ e bonus aprovados) na competencia informada, com protecao contra duplicidade.',
                ),
                const SizedBox(height: 16),
                TextField(
                  controller: _competenciaCtrl,
                  decoration: const InputDecoration(
                    labelText: 'Competencia (AAAA-MM-01)',
                    border: OutlineInputBorder(),
                  ),
                ),
                const SizedBox(height: 12),
                TextField(
                  controller: _vencimentoCtrl,
                  decoration: const InputDecoration(
                    labelText: 'Data de Vencimento Padrao (AAAA-MM-DD)',
                    border: OutlineInputBorder(),
                  ),
                ),
                const SizedBox(height: 16),
                FilledButton.icon(
                  onPressed: _gerandoFolha ? null : _executarFolha,
                  icon: _gerandoFolha
                      ? const SizedBox(width: 18, height: 18, child: CircularProgressIndicator(strokeWidth: 2))
                      : const Icon(Icons.play_arrow),
                  label: const Text('Gerar Contas a Pagar da Folha'),
                ),
              ],
            ),
          ),
        ),
        if (_ultimaFolha != null) ...[
          const SizedBox(height: 16),
          Card(
            color: Colors.green.shade50,
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text('Resultado da Competencia ${_ultimaFolha!['competencia']}',
                      style: const TextStyle(fontWeight: FontWeight.bold)),
                  const SizedBox(height: 6),
                  Text('Contas geradas: ${_ultimaFolha!['contasGeradas']}'),
                  Text('Ignoradas (ja existentes): ${_ultimaFolha!['ignoradasJaExistentes']}'),
                  Text('Valor total gerado: ${FormatadoresBr.moeda(_ultimaFolha!['valorTotalGerado'])}'),
                ],
              ),
            ),
          ),
        ],
      ],
    );
  }

  Widget _buildAuditoriaTab() {
    return Column(
      children: [
        Padding(
          padding: const EdgeInsets.fromLTRB(16, 12, 16, 4),
          child: Row(
            children: [
              Expanded(
                child: TextField(
                  decoration: const InputDecoration(
                    hintText: 'Filtrar por entidade (ex: USUARIO, PROCESSO)',
                    prefixIcon: Icon(Icons.filter_list),
                    border: OutlineInputBorder(),
                    isDense: true,
                  ),
                  onSubmitted: (v) {
                    _filtroEntidade = v.trim();
                    _carregar();
                  },
                ),
              ),
              const SizedBox(width: 8),
              IconButton(
                tooltip: 'Atualizar auditoria',
                icon: const Icon(Icons.refresh),
                onPressed: _carregar,
              ),
            ],
          ),
        ),
        Expanded(
          child: _auditoria.isEmpty
              ? const Center(child: Text('Nenhum registro de auditoria encontrado.'))
              : ListView.builder(
                  padding: const EdgeInsets.all(12),
                  itemCount: _auditoria.length,
                  itemBuilder: (_, i) {
                    final a = _auditoria[i];
                    return Card(
                      child: ListTile(
                        leading: const Icon(Icons.policy_outlined),
                        title: Text('${a['acao'] ?? ''} — ${a['entidade'] ?? ''}'),
                        subtitle: Text(
                          'IP: ${a['ipCriacao'] ?? 'N/D'} • Data: ${a['criadoEm'] ?? ''}',
                        ),
                      ),
                    );
                  },
                ),
        ),
      ],
    );
  }

  @override
  Widget build(BuildContext context) {
    return DefaultTabController(
      length: 3,
      child: Scaffold(
        appBar: AppBar(
          title: const Text('Painel Admin & LGPD'),
          actions: [
            IconButton(icon: const Icon(Icons.refresh), onPressed: _carregar),
          ],
          bottom: const TabBar(
            tabs: [
              Tab(icon: Icon(Icons.admin_panel_settings), text: 'Usuarios & RBAC'),
              Tab(icon: Icon(Icons.payments), text: 'Folha RH'),
              Tab(icon: Icon(Icons.history_edu), text: 'Auditoria LGPD'),
            ],
          ),
        ),
        body: _loading
            ? const Center(child: CircularProgressIndicator())
            : _erro != null
                ? Center(child: Padding(padding: const EdgeInsets.all(24), child: Text(_erro!)))
                : TabBarView(
                    children: [
                      _buildUsuariosEGruposTab(),
                      _buildFolhaRhTab(),
                      _buildAuditoriaTab(),
                    ],
                  ),
      ),
    );
  }
}
