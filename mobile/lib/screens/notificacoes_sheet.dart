import 'package:flutter/material.dart';
import '../services/api_client.dart';
import '../utils/modal_responsivo.dart';

/// Modal bottom sheet para visualizar, marcar como lida e remover notificacoes do usuario.
Future<void> abrirCentralNotificacoes({
  required BuildContext context,
  required ProjetoAdvogadoApiClient api,
  required List<dynamic> notificacoesIniciais,
  required Future<void> Function() aoAtualizar,
}) async {
  var lista = List<dynamic>.from(notificacoesIniciais);

  await abrirModalCentralizado<void>(
    context: context,
    maxWidth: 540,
    builder: (ctx) => StatefulBuilder(
      builder: (ctx, setModalState) {
        Future<void> recarregar() async {
          final novas = await api.listarNotificacoes();
          setModalState(() => lista = novas);
          await aoAtualizar();
        }

        final naoLidas = lista.where((n) => n['lida'] != true).length;

        return SafeArea(
          child: SizedBox(
            height: MediaQuery.of(ctx).size.height * 0.72,
            child: Column(
              children: [
                Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
                  child: Row(
                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                    children: [
                      Text(
                        'Notificacoes ($naoLidas nao lida(s))',
                        style: Theme.of(ctx).textTheme.titleMedium,
                      ),
                      if (naoLidas > 0)
                        TextButton.icon(
                          onPressed: () async {
                            await api.marcarTodasNotificacoesLidas();
                            await recarregar();
                          },
                          icon: const Icon(Icons.done_all, size: 18),
                          label: const Text('Ler todas'),
                        ),
                    ],
                  ),
                ),
                const Divider(height: 1),
                Expanded(
                  child: lista.isEmpty
                      ? const Center(child: Text('Nenhuma notificacao no momento.'))
                      : ListView.separated(
                          padding: const EdgeInsets.all(12),
                          itemCount: lista.length,
                          separatorBuilder: (_, _) => const SizedBox(height: 6),
                          itemBuilder: (_, i) {
                            final n = lista[i] as Map<String, dynamic>;
                            final lida = n['lida'] == true;
                            return Card(
                              color: lida ? null : Theme.of(ctx).colorScheme.primaryContainer.withValues(alpha: 0.35),
                              child: ListTile(
                                leading: Icon(
                                  lida ? Icons.notifications_none : Icons.notifications_active,
                                  color: lida ? null : Theme.of(ctx).colorScheme.primary,
                                ),
                                title: Text(
                                  '${n['titulo'] ?? ''}',
                                  style: TextStyle(fontWeight: lida ? FontWeight.normal : FontWeight.bold),
                                ),
                                subtitle: Text('${n['tipo']} • ${n['mensagem'] ?? ''}'),
                                onTap: lida
                                    ? null
                                    : () async {
                                        await api.marcarNotificacaoLida(n['id'] as String);
                                        await recarregar();
                                      },
                                trailing: IconButton(
                                  icon: const Icon(Icons.delete_outline),
                                  tooltip: 'Remover notificacao',
                                  onPressed: () async {
                                    await api.removerNotificacao(n['id'] as String);
                                    await recarregar();
                                  },
                                ),
                              ),
                            );
                          },
                        ),
                ),
              ],
            ),
          ),
        );
      },
    ),
  );
}
