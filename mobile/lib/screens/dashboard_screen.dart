import 'dart:math';
import 'package:flutter/material.dart';
import '../services/api_client.dart';
import '../utils/baixar_arquivo.dart';
import '../utils/formatadores_br.dart';

/// Dashboard Gerencial com KPIs consolidados, grafico de barras de 6 meses (Entradas x Saidas),
/// distribuicao de processos por area do direito e exportacao de Fluxo de Caixa em PDF.
class DashboardScreen extends StatefulWidget {
  const DashboardScreen({super.key, required this.api});

  final ProjetoAdvogadoApiClient api;

  @override
  State<DashboardScreen> createState() => _DashboardScreenState();
}

class _DashboardScreenState extends State<DashboardScreen> {
  bool _loading = true;
  bool _exportandoPdf = false;
  String? _error;
  Map<String, dynamic>? _dados;

  @override
  void initState() {
    super.initState();
    _carregar();
  }

  Future<void> _carregar() async {
    setState(() {
      _loading = true;
      _error = null;
    });
    try {
      final res = await widget.api.obterDashboardGerencial();
      if (!mounted) return;
      setState(() => _dados = res);
    } catch (e) {
      if (!mounted) return;
      setState(() => _error = e.toString().replaceFirst('Exception: ', ''));
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  Future<void> _exportarFluxoPdf() async {
    setState(() => _exportandoPdf = true);
    try {
      final bytes = await widget.api.baixarFluxoCaixaPdf();
      final msg = await salvarOuBaixarArquivo(
        bytes: bytes,
        nomeArquivo: 'fluxo-caixa.pdf',
        mimeType: 'application/pdf',
      );
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text('PDF de Fluxo de Caixa gerado com sucesso — $msg')),
      );
    } catch (e) {
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(e.toString().replaceFirst('Exception: ', ''))),
      );
    } finally {
      if (mounted) setState(() => _exportandoPdf = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('Dashboard Gerencial'),
        actions: [
          IconButton(
            tooltip: 'Exportar Fluxo de Caixa (PDF)',
            onPressed: _exportandoPdf ? null : _exportarFluxoPdf,
            icon: _exportandoPdf
                ? const SizedBox(width: 18, height: 18, child: CircularProgressIndicator(strokeWidth: 2))
                : const Icon(Icons.picture_as_pdf_outlined),
          ),
          IconButton(tooltip: 'Atualizar', icon: const Icon(Icons.refresh), onPressed: _carregar),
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
                        FilledButton(onPressed: _carregar, child: const Text('Tentar novamente')),
                      ],
                    ),
                  ),
                )
              : RefreshIndicator(
                  onRefresh: _carregar,
                  child: ListView(
                    padding: const EdgeInsets.all(16),
                    children: [
                      _buildKpisGrid(context, _dados!),
                      const SizedBox(height: 16),
                      _buildGraficoEvolucaoMensal(context, _dados!),
                      const SizedBox(height: 16),
                      _buildGraficoProcessosPorArea(context, _dados!),
                      const SizedBox(height: 16),
                      FilledButton.icon(
                        onPressed: _exportandoPdf ? null : _exportarFluxoPdf,
                        icon: const Icon(Icons.picture_as_pdf),
                        label: const Text('Exportar Demonstrativo de Fluxo de Caixa (PDF)'),
                      ),
                    ],
                  ),
                ),
    );
  }

  Widget _buildKpisGrid(BuildContext context, Map<String, dynamic> d) {
    final cards = [
      ('Clientes Ativos', '${d['totalClientesAtivos'] ?? 0}', Icons.people_outline, Colors.indigo),
      ('Processos Ativos', '${d['totalProcessosAtivos'] ?? 0}', Icons.gavel, Colors.teal),
      ('Prazos Pendentes', '${d['totalPrazosPendentes'] ?? 0}', Icons.event_available, Colors.orange),
      ('Saldo em Contas', FormatadoresBr.moeda(d['saldoContasBancarias']), Icons.account_balance, Colors.green),
      ('A Receber', FormatadoresBr.moeda(d['totalContasReceberAbertas']), Icons.trending_up, Colors.blue),
      ('A Pagar', FormatadoresBr.moeda(d['totalContasPagarAbertas']), Icons.trending_down, Colors.redAccent),
    ];

    return GridView.builder(
      shrinkWrap: true,
      physics: const NeverScrollableScrollPhysics(),
      itemCount: cards.length,
      gridDelegate: const SliverGridDelegateWithMaxCrossAxisExtent(
        maxCrossAxisExtent: 240,
        childAspectRatio: 1.8,
        crossAxisSpacing: 10,
        mainAxisSpacing: 10,
      ),
      itemBuilder: (ctx, i) {
        final (titulo, valor, icone, cor) = cards[i];
        return Card(
          child: Padding(
            padding: const EdgeInsets.all(12),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                Row(
                  children: [
                    Icon(icone, size: 18, color: cor),
                    const SizedBox(width: 6),
                    Expanded(
                      child: Text(
                        titulo,
                        overflow: TextOverflow.ellipsis,
                        style: Theme.of(ctx).textTheme.bodySmall,
                      ),
                    ),
                  ],
                ),
                Text(
                  valor,
                  style: Theme.of(ctx).textTheme.titleMedium?.copyWith(fontWeight: FontWeight.bold),
                ),
              ],
            ),
          ),
        );
      },
    );
  }

  Widget _buildGraficoEvolucaoMensal(BuildContext context, Map<String, dynamic> d) {
    final lista = (d['evolucaoMensal'] as List<dynamic>?) ?? [];
    double maxVal = 1;
    for (final item in lista) {
      final m = item as Map<String, dynamic>;
      maxVal = max(maxVal, ((m['entradas'] as num?) ?? 0).toDouble());
      maxVal = max(maxVal, ((m['saidas'] as num?) ?? 0).toDouble());
    }

    return Card(
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text('Evolucao Financeira (Ultimos 6 Meses)', style: Theme.of(context).textTheme.titleMedium),
            const SizedBox(height: 6),
            const Row(
              children: [
                Icon(Icons.square, size: 12, color: Colors.green),
                SizedBox(width: 4),
                Text('Entradas'),
                SizedBox(width: 16),
                Icon(Icons.square, size: 12, color: Colors.redAccent),
                SizedBox(width: 4),
                Text('Saidas'),
              ],
            ),
            const SizedBox(height: 16),
            SizedBox(
              height: 150,
              child: Row(
                crossAxisAlignment: CrossAxisAlignment.end,
                children: lista.map((item) {
                  final m = item as Map<String, dynamic>;
                  final ent = ((m['entradas'] as num?) ?? 0).toDouble();
                  final sai = ((m['saidas'] as num?) ?? 0).toDouble();
                  final hEnt = max(4.0, (ent / maxVal) * 110);
                  final hSai = max(4.0, (sai / maxVal) * 110);
                  return Expanded(
                    child: Column(
                      mainAxisAlignment: MainAxisAlignment.end,
                      children: [
                        Row(
                          mainAxisAlignment: MainAxisAlignment.center,
                          crossAxisAlignment: CrossAxisAlignment.end,
                          children: [
                            Container(
                              width: 12,
                              height: hEnt,
                              decoration: BoxDecoration(
                                color: Colors.green,
                                borderRadius: BorderRadius.circular(4),
                              ),
                            ),
                            const SizedBox(width: 4),
                            Container(
                              width: 12,
                              height: hSai,
                              decoration: BoxDecoration(
                                color: Colors.redAccent,
                                borderRadius: BorderRadius.circular(4),
                              ),
                            ),
                          ],
                        ),
                        const SizedBox(height: 6),
                        Text('${m['mes'] ?? ''}', style: Theme.of(context).textTheme.labelSmall),
                      ],
                    ),
                  );
                }).toList(),
              ),
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildGraficoProcessosPorArea(BuildContext context, Map<String, dynamic> d) {
    final mapa = (d['processosPorArea'] as Map<String, dynamic>?) ?? {};
    final total = mapa.values.fold<int>(0, (acc, v) => acc + ((v as num?)?.toInt() ?? 0));
    final paleta = [Colors.indigo, Colors.teal, Colors.deepOrange, Colors.purple, Colors.blueGrey];

    return Card(
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text('Processos por Area do Direito ($total)', style: Theme.of(context).textTheme.titleMedium),
            const SizedBox(height: 12),
            if (mapa.isEmpty)
              const Text('Nenhum processo cadastrado ainda.')
            else
              ...mapa.entries.toList().asMap().entries.map((entry) {
                final idx = entry.key;
                final area = entry.value.key;
                final qtd = (entry.value.value as num?)?.toInt() ?? 0;
                final frac = total > 0 ? qtd / total : 0.0;
                final pct = (frac * 100).round();
                return Padding(
                  padding: const EdgeInsets.only(bottom: 10),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Row(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        children: [
                          Text(area),
                          Text('$qtd ($pct%)', style: const TextStyle(fontWeight: FontWeight.w600)),
                        ],
                      ),
                      const SizedBox(height: 4),
                      ClipRRect(
                        borderRadius: BorderRadius.circular(6),
                        child: LinearProgressIndicator(
                          value: frac,
                          minHeight: 10,
                          color: paleta[idx % paleta.length],
                        ),
                      ),
                    ],
                  ),
                );
              }),
          ],
        ),
      ),
    );
  }
}
