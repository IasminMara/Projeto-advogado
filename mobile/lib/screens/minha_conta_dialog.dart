import 'package:flutter/material.dart';
import '../services/api_client.dart';
import 'auth_screen.dart';

/// Dialogo de autoexclusao de conta conforme LGPD Art. 16 e politicas da Google Play / App Store.
Future<void> abrirDialogoExcluirMinhaConta({
  required BuildContext context,
  required ProjetoAdvogadoApiClient api,
  required bool isClientePortal,
}) async {
  final senhaCtrl = TextEditingController();
  final motivoCtrl = TextEditingController();
  String? erro;
  bool enviando = false;

  final excluido = await showDialog<bool>(
    context: context,
    builder: (ctx) => StatefulBuilder(
      builder: (ctx, setState) => AlertDialog(
        title: const Text('Excluir minha conta'),
        content: SingleChildScrollView(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                isClientePortal
                    ? 'Seu acesso ao Portal sera encerrado imediatamente e seu e-mail de login sera anonimizado. '
                        'Processos, documentos e contratos do escritorio permanecem preservados por obrigacao legal (LGPD Art. 16).'
                    : 'Sua conta sera desativada, todas as sessoes serao encerradas e seu e-mail sera anonimizado. '
                        'Se voce for o unico Socio Administrador ativo, promova outro administrador antes.',
              ),
              const SizedBox(height: 12),
              TextField(
                controller: senhaCtrl,
                obscureText: true,
                decoration: const InputDecoration(labelText: 'Confirme sua senha atual'),
              ),
              const SizedBox(height: 8),
              TextField(
                controller: motivoCtrl,
                decoration: const InputDecoration(labelText: 'Motivo (opcional)'),
              ),
              if (erro != null) ...[
                const SizedBox(height: 10),
                Text(erro!, style: TextStyle(color: Theme.of(ctx).colorScheme.error)),
              ],
            ],
          ),
        ),
        actions: [
          TextButton(
            onPressed: enviando ? null : () => Navigator.pop(ctx, false),
            child: const Text('Cancelar'),
          ),
          FilledButton(
            style: FilledButton.styleFrom(backgroundColor: Theme.of(ctx).colorScheme.error),
            onPressed: enviando
                ? null
                : () async {
                    if (senhaCtrl.text.isEmpty) {
                      setState(() => erro = 'Informe sua senha atual para confirmar.');
                      return;
                    }
                    setState(() {
                      enviando = true;
                      erro = null;
                    });
                    try {
                      await api.excluirMinhaConta(
                        senhaAtual: senhaCtrl.text,
                        motivo: motivoCtrl.text.trim(),
                      );
                      if (ctx.mounted) Navigator.pop(ctx, true);
                    } catch (e) {
                      setState(() {
                        enviando = false;
                        erro = e.toString().replaceFirst('Exception: ', '');
                      });
                    }
                  },
            child: enviando
                ? const SizedBox(
                    height: 16,
                    width: 16,
                    child: CircularProgressIndicator(strokeWidth: 2),
                  )
                : const Text('Confirmar Exclusao'),
          ),
        ],
      ),
    ),
  );

  if (excluido == true && context.mounted) {
    Navigator.of(context).pushAndRemoveUntil(
      MaterialPageRoute(
        builder: (_) => AuthScreen(api: api, tentarRestaurarSessao: false),
      ),
      (_) => false,
    );
  }
}
