import 'package:flutter/material.dart';
import '../services/api_client.dart';
import '../utils/baixar_arquivo.dart';
import '../utils/formatadores_br.dart';
import 'auth_screen.dart';
import 'minha_conta_dialog.dart';

/// Tela exclusiva exibida automaticamente quando o login e de um Cliente (tipoAcesso == 'CLIENTE').
/// Mostra apenas os proprios processos, andamentos, prazos, documentos compartilhados e contratos/parcelas.
class PortalClienteScreen extends StatefulWidget {
  const PortalClienteScreen({
    super.key,
    required this.api,
    required this.session,
  });

  final ProjetoAdvogadoApiClient api;
  final Map<String, dynamic> session;

  @override
  State<PortalClienteScreen> createState() => _PortalClienteScreenState();
}

class _PortalClienteScreenState extends State<PortalClienteScreen> {
  int _tabIndex = 0;
  bool _loading = true;
  String? _error;

  List<dynamic> _processos = [];
  List<dynamic> _contratos = [];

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
        widget.api.listarMeusProcessosPortal(),
        widget.api.listarMeusContratosPortal(),
      ]);
      if (!mounted) return;
      setState(() {
        _processos = results[0];
        _contratos = results[1];
      });
    } catch (e) {
      if (!mounted) return;
      setState(() => _error = e.toString().replaceFirst('Exception: ', ''));
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  Future<void> _sair() async {
    await widget.api.logout();
    if (!mounted) return;
    Navigator.of(context).pushReplacement(
      MaterialPageRoute(
        builder: (_) => AuthScreen(api: widget.api, tentarRestaurarSessao: false),
      ),
    );
  }

  Future<void> _abrirDetalheProcesso(Map<String, dynamic> resumo) async {
    final processoId = resumo['id'] as String;
    try {
      final detalhe = await widget.api.detalharMeuProcessoPortal(processoId);
      if (!mounted) return;

      final andamentos = (detalhe['andamentos'] as List<dynamic>?) ?? [];
      final prazos = (detalhe['prazos'] as List<dynamic>?) ?? [];
      final documentos = (detalhe['documentos'] as List<dynamic>?) ?? [];

      await showModalBottomSheet<void>(
        context: context,
        isScrollControlled: true,
        showDragHandle: true,
        builder: (ctx) => DraggableScrollableSheet(
          expand: false,
          initialChildSize: 0.78,
          maxChildSize: 0.95,
          builder: (ctx, scrollCtrl) => ListView(
            controller: scrollCtrl,
            padding: const EdgeInsets.fromLTRB(16, 4, 16, 24),
            children: [
              Text(
                '${detalhe['titulo'] ?? ''}',
                style: Theme.of(ctx).textTheme.titleLarge,
              ),
              const SizedBox(height: 4),
              Text(
                'CNJ: ${FormatadoresBr.cnj('${detalhe['numeroCnj'] ?? ''}')}',
                style: Theme.of(ctx).textTheme.bodyMedium,
              ),
              const SizedBox(height: 8),
              Wrap(
                spacing: 8,
                runSpacing: 6,
                children: [
                  Chip(label: Text('${detalhe['status'] ?? ''}')),
                  Chip(label: Text('${detalhe['areaDireito'] ?? ''}')),
                  if (detalhe['tribunal'] != null) Chip(label: Text('${detalhe['tribunal']}')),
                  if (detalhe['advogadoResponsavelNome'] != null)
                    Chip(
                      avatar: const Icon(Icons.person_outline, size: 16),
                      label: Text('${detalhe['advogadoResponsavelNome']}'),
                    ),
                ],
              ),
              const SizedBox(height: 10),
              OutlinedButton.icon(
                onPressed: () async {
                  try {
                    final bytes = await widget.api.baixarMeuProcessoPdfPortal(processoId);
                    final msg = await salvarOuBaixarArquivo(
                      bytes: bytes,
                      nomeArquivo: 'processo-${detalhe['numeroCnj'] ?? processoId}.pdf',
                      mimeType: 'application/pdf',
                    );
                    if (!ctx.mounted) return;
                    ScaffoldMessenger.of(ctx).showSnackBar(SnackBar(content: Text(msg)));
                  } catch (e) {
                    if (!ctx.mounted) return;
                    ScaffoldMessenger.of(ctx).showSnackBar(
                      SnackBar(content: Text(e.toString().replaceFirst('Exception: ', ''))),
                    );
                  }
                },
                icon: const Icon(Icons.picture_as_pdf_outlined),
                label: const Text('Baixar Resumo do Processo (PDF)'),
              ),
              const Divider(height: 24),
              Text('Andamentos (${andamentos.length})', style: Theme.of(ctx).textTheme.titleMedium),
              const SizedBox(height: 8),
              if (andamentos.isEmpty)
                const Text('Nenhum andamento registrado ate o momento.')
              else
                ...andamentos.map((a) {
                  final map = a as Map<String, dynamic>;
                  return Card(
                    child: ListTile(
                      leading: const Icon(Icons.timeline),
                      title: Text('${map['titulo'] ?? ''}'),
                      subtitle: Text(
                        '${map['descricao'] ?? ''}\n${_formatarDataCurta('${map['dataAndamento'] ?? ''}')}'.trim(),
                      ),
                    ),
                  );
                }),
              const Divider(height: 24),
              Text('Proximos Prazos e Audiencias (${prazos.length})', style: Theme.of(ctx).textTheme.titleMedium),
              const SizedBox(height: 8),
              if (prazos.isEmpty)
                const Text('Nenhum prazo agendado.')
              else
                ...prazos.map((pr) {
                  final map = pr as Map<String, dynamic>;
                  return ListTile(
                    dense: true,
                    leading: const Icon(Icons.event_note),
                    title: Text('${map['titulo'] ?? ''}'),
                    subtitle: Text('${map['tipo'] ?? ''} • ${_formatarDataCurta('${map['dataLimite'] ?? ''}')}'),
                    trailing: Chip(label: Text('${map['status'] ?? ''}')),
                  );
                }),
              const Divider(height: 24),
              Text('Documentos Compartilhados (${documentos.length})', style: Theme.of(ctx).textTheme.titleMedium),
              const SizedBox(height: 8),
              if (documentos.isEmpty)
                const Text('Nenhum documento disponibilizado neste processo.')
              else
                ...documentos.map((d) {
                  final map = d as Map<String, dynamic>;
                  return ListTile(
                    dense: true,
                    leading: const Icon(Icons.picture_as_pdf_outlined),
                    title: Text('${map['nomeArquivo'] ?? ''}'),
                    subtitle: Text('${map['tipoPeca'] ?? ''}'),
                    trailing: IconButton(
                      tooltip: 'Baixar documento',
                      icon: const Icon(Icons.download_outlined),
                      onPressed: () async {
                        try {
                          final bytes = await widget.api.baixarDocumentoPortal(
                            processoId,
                            map['id'] as String,
                          );
                          final msg = await salvarOuBaixarArquivo(
                            bytes: bytes,
                            nomeArquivo: '${map['nomeArquivo'] ?? 'documento.pdf'}',
                            mimeType: '${map['tipoConteudo'] ?? 'application/pdf'}',
                          );
                          if (!ctx.mounted) return;
                          ScaffoldMessenger.of(ctx).showSnackBar(SnackBar(content: Text(msg)));
                        } catch (e) {
                          if (!ctx.mounted) return;
                          ScaffoldMessenger.of(ctx).showSnackBar(
                            SnackBar(content: Text(e.toString().replaceFirst('Exception: ', ''))),
                          );
                        }
                      },
                    ),
                  );
                }),
            ],
          ),
        ),
      );
    } catch (e) {
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(e.toString().replaceFirst('Exception: ', ''))),
      );
    }
  }

  String _formatarDataCurta(String iso) {
    if (iso.length >= 10) {
      final partes = iso.substring(0, 10).split('-');
      if (partes.length == 3) return '${partes[2]}/${partes[1]}/${partes[0]}';
    }
    return iso;
  }

  @override
  Widget build(BuildContext context) {
    final escritorio = (widget.session['escritorio'] as Map<String, dynamic>?) ?? const {};
    final nomeEscritorio = '${escritorio['nomeFantasia'] ?? escritorio['razaoSocial'] ?? 'Escritorio'}';
    final nomeCliente = '${widget.session['nome'] ?? 'Cliente'}';

    return Scaffold(
      appBar: AppBar(
        title: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            const Text('Portal do Cliente', style: TextStyle(fontSize: 18)),
            Text(
              '$nomeCliente • $nomeEscritorio',
              style: Theme.of(context).textTheme.bodySmall,
            ),
          ],
        ),
        actions: [
          IconButton(
            tooltip: 'Atualizar',
            icon: const Icon(Icons.refresh),
            onPressed: _carregarDados,
          ),
          IconButton(
            tooltip: 'Excluir minha conta',
            icon: const Icon(Icons.no_accounts_outlined),
            onPressed: () => abrirDialogoExcluirMinhaConta(
              context: context,
              api: widget.api,
              isClientePortal: true,
            ),
          ),
          IconButton(
            tooltip: 'Sair',
            icon: const Icon(Icons.logout),
            onPressed: _sair,
          ),
        ],
      ),
      body: _loading
          ? const Center(child: CircularProgressIndicator())
          : _error != null
              ? Center(
                  child: Padding(
                    padding: const EdgeInsets.all(24),
                    child: Column(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        Text(_error!, textAlign: TextAlign.center),
                        const SizedBox(height: 12),
                        FilledButton(onPressed: _carregarDados, child: const Text('Tentar novamente')),
                      ],
                    ),
                  ),
                )
              : _tabIndex == 0
                  ? _buildProcessosTab()
                  : _buildContratosTab(),
      bottomNavigationBar: NavigationBar(
        selectedIndex: _tabIndex,
        onDestinationSelected: (idx) => setState(() => _tabIndex = idx),
        destinations: [
          NavigationDestination(
            icon: const Icon(Icons.gavel_outlined),
            selectedIcon: const Icon(Icons.gavel),
            label: 'Meus Processos (${_processos.length})',
          ),
          NavigationDestination(
            icon: const Icon(Icons.description_outlined),
            selectedIcon: const Icon(Icons.description),
            label: 'Meus Contratos (${_contratos.length})',
          ),
        ],
      ),
    );
  }

  Widget _buildProcessosTab() {
    if (_processos.isEmpty) {
      return const Center(
        child: Padding(
          padding: EdgeInsets.all(24),
          child: Text('Nenhum processo vinculado ao seu cadastro ate o momento.'),
        ),
      );
    }
    return RefreshIndicator(
      onRefresh: _carregarDados,
      child: ListView.builder(
        padding: const EdgeInsets.all(12),
        itemCount: _processos.length,
        itemBuilder: (ctx, i) {
          final p = _processos[i] as Map<String, dynamic>;
          return Card(
            child: ListTile(
              leading: const CircleAvatar(child: Icon(Icons.gavel)),
              title: Text('${p['titulo'] ?? ''}'),
              subtitle: Text(
                'CNJ: ${FormatadoresBr.cnj('${p['numeroCnj'] ?? ''}')}\n'
                '${p['areaDireito'] ?? ''} • ${p['faseAtual'] ?? p['status'] ?? ''}',
              ),
              isThreeLine: true,
              trailing: const Icon(Icons.chevron_right),
              onTap: () => _abrirDetalheProcesso(p),
            ),
          );
        },
      ),
    );
  }

  Widget _buildContratosTab() {
    if (_contratos.isEmpty) {
      return const Center(
        child: Padding(
          padding: EdgeInsets.all(24),
          child: Text('Nenhum contrato de honorarios encontrado.'),
        ),
      );
    }
    return RefreshIndicator(
      onRefresh: _carregarDados,
      child: ListView.builder(
        padding: const EdgeInsets.all(12),
        itemCount: _contratos.length,
        itemBuilder: (ctx, i) {
          final c = _contratos[i] as Map<String, dynamic>;
          final parcelas = (c['parcelas'] as List<dynamic>?) ?? [];
          return Card(
            child: ExpansionTile(
              leading: const CircleAvatar(child: Icon(Icons.description)),
              title: Text('${c['titulo'] ?? ''}'),
              subtitle: Text(
                '${c['numeroContrato'] ?? ''} • ${FormatadoresBr.moeda(c['valorTotal'])} • ${c['status'] ?? ''}',
              ),
              children: parcelas.isEmpty
                  ? const [
                      ListTile(title: Text('Nenhuma parcela gerada para este contrato.')),
                    ]
                  : parcelas.map((par) {
                      final m = par as Map<String, dynamic>;
                      return ListTile(
                        dense: true,
                        leading: const Icon(Icons.payments_outlined),
                        title: Text('Parcela ${m['numeroParcela']} — ${FormatadoresBr.moeda(m['valor'])}'),
                        subtitle: Text('Vencimento: ${_formatarDataCurta('${m['dataVencimento'] ?? ''}')}'),
                        trailing: Chip(label: Text('${m['status'] ?? ''}')),
                      );
                    }).toList(),
            ),
          );
        },
      ),
    );
  }
}
