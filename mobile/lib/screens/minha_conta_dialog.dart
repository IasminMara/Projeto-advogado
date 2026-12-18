import 'package:flutter/material.dart';
import '../services/api_client.dart';
import '../utils/baixar_arquivo.dart';
import '../utils/formatadores_br.dart';
import 'auth_screen.dart';

/// Central de Privacidade LGPD: Portabilidade (JSON Art. 18, V), Autoexclusao de Conta (Art. 16 / Lojas)
/// e Encerramento Seguro do Escritorio (exclusivo Socio Administrador com senha + CNPJ).
Future<void> abrirDialogoExcluirMinhaConta({
  required BuildContext context,
  required ProjetoAdvogadoApiClient api,
  required bool isClientePortal,
  bool isSocioAdmin = false,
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
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              OutlinedButton.icon(
                onPressed: enviando
                    ? null
                    : () async {
                        await abrirDialogoAlterarSenha(context: ctx, api: api);
                      },
                icon: const Icon(Icons.password_outlined),
                label: const Text('Alterar Minha Senha'),
              ),
              const SizedBox(height: 8),
              OutlinedButton.icon(
                onPressed: enviando
                    ? null
                    : () async {
                        try {
                          final bytes = await api.exportarMeusDadosLgpd();
                          final msg = await salvarOuBaixarArquivo(
                            bytes: bytes,
                            nomeArquivo: 'meus-dados-lgpd.json',
                            mimeType: 'application/json',
                          );
                          if (!ctx.mounted) return;
                          ScaffoldMessenger.of(ctx).showSnackBar(SnackBar(content: Text(msg)));
                        } catch (e) {
                          setState(() => erro = e.toString().replaceFirst('Exception: ', ''));
                        }
                      },
                icon: const Icon(Icons.download_outlined),
                label: const Text('Exportar Meus Dados (JSON — LGPD)'),
              ),
              const Divider(height: 20),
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
              if (isSocioAdmin && !isClientePortal) ...[
                const Divider(height: 20),
                TextButton.icon(
                  style: TextButton.styleFrom(foregroundColor: Theme.of(ctx).colorScheme.error),
                  onPressed: enviando
                      ? null
                      : () async {
                          Navigator.pop(ctx, false);
                          await abrirDialogoEncerrarEscritorio(context: context, api: api);
                        },
                  icon: const Icon(Icons.business_center_outlined, size: 18),
                  label: const Text('Encerrar Escritorio Completo (Socio Admin)'),
                ),
              ],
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

/// Dialogo de encerramento completo do escritorio (exclusivo Socio Administrador).
Future<void> abrirDialogoEncerrarEscritorio({
  required BuildContext context,
  required ProjetoAdvogadoApiClient api,
}) async {
  final senhaCtrl = TextEditingController();
  final cnpjCtrl = TextEditingController();
  final motivoCtrl = TextEditingController();
  String? erro;
  bool enviando = false;

  final encerrado = await showDialog<bool>(
    context: context,
    builder: (ctx) => StatefulBuilder(
      builder: (ctx, setState) => AlertDialog(
        title: const Text('Encerrar Escritorio Completo'),
        content: SingleChildScrollView(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              const Text(
                'Atencao: esta acao inativa o escritorio, desativa todos os usuarios (equipe e clientes) '
                'e revoga imediatamente todas as sessoes ativas. Os dados ficam retidos em modo inativo conforme a LGPD.',
              ),
              const SizedBox(height: 12),
              TextField(
                controller: cnpjCtrl,
                keyboardType: TextInputType.number,
                inputFormatters: [CpfCnpjInputFormatter()],
                decoration: const InputDecoration(labelText: 'Digite o CNPJ do escritorio para confirmar'),
              ),
              const SizedBox(height: 8),
              TextField(
                controller: senhaCtrl,
                obscureText: true,
                decoration: const InputDecoration(labelText: 'Senha do Socio Administrador'),
              ),
              const SizedBox(height: 8),
              TextField(
                controller: motivoCtrl,
                decoration: const InputDecoration(labelText: 'Motivo do encerramento (opcional)'),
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
                    if (senhaCtrl.text.isEmpty || cnpjCtrl.text.isEmpty) {
                      setState(() => erro = 'Informe o CNPJ e sua senha para confirmar.');
                      return;
                    }
                    setState(() {
                      enviando = true;
                      erro = null;
                    });
                    try {
                      await api.encerrarEscritorio(
                        senhaAtual: senhaCtrl.text,
                        cnpjConfirmacao: FormatadoresBr.apenasDigitos(cnpjCtrl.text),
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
            child: const Text('Encerrar Escritorio'),
          ),
        ],
      ),
    ),
  );

  if (encerrado == true && context.mounted) {
    Navigator.of(context).pushAndRemoveUntil(
      MaterialPageRoute(
        builder: (_) => AuthScreen(api: api, tentarRestaurarSessao: false),
      ),
      (_) => false,
    );
  }
}

/// Dialogo para o usuario autenticado (equipe ou cliente) alterar sua propria senha.
Future<void> abrirDialogoAlterarSenha({
  required BuildContext context,
  required ProjetoAdvogadoApiClient api,
}) async {
  final atualCtrl = TextEditingController();
  final novaCtrl = TextEditingController();
  String? erro;
  bool enviando = false;

  final ok = await showDialog<bool>(
    context: context,
    builder: (ctx) => StatefulBuilder(
      builder: (ctx, setState) => AlertDialog(
        title: const Text('Alterar Minha Senha'),
        content: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            TextField(
              controller: atualCtrl,
              obscureText: true,
              decoration: const InputDecoration(labelText: 'Senha atual'),
            ),
            const SizedBox(height: 8),
            TextField(
              controller: novaCtrl,
              obscureText: true,
              decoration: const InputDecoration(labelText: 'Nova senha (min. 6 caracteres)'),
            ),
            if (erro != null) ...[
              const SizedBox(height: 10),
              Text(erro!, style: TextStyle(color: Theme.of(ctx).colorScheme.error)),
            ],
          ],
        ),
        actions: [
          TextButton(onPressed: enviando ? null : () => Navigator.pop(ctx, false), child: const Text('Cancelar')),
          FilledButton(
            onPressed: enviando
                ? null
                : () async {
                    if (atualCtrl.text.isEmpty || novaCtrl.text.length < 6) {
                      setState(() => erro = 'Informe a senha atual e uma nova senha com ao menos 6 caracteres.');
                      return;
                    }
                    setState(() {
                      enviando = true;
                      erro = null;
                    });
                    try {
                      await api.alterarMinhaSenha(
                        senhaAtual: atualCtrl.text,
                        novaSenha: novaCtrl.text,
                      );
                      if (ctx.mounted) Navigator.pop(ctx, true);
                    } catch (e) {
                      setState(() {
                        enviando = false;
                        erro = e.toString().replaceFirst('Exception: ', '');
                      });
                    }
                  },
            child: const Text('Salvar Nova Senha'),
          ),
        ],
      ),
    ),
  );

  if (ok == true && context.mounted) {
    ScaffoldMessenger.of(context).showSnackBar(
      const SnackBar(content: Text('Senha alterada com sucesso!')),
    );
  }
}
