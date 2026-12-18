import 'package:file_picker/file_picker.dart';
import 'package:flutter/material.dart';
import '../services/api_client.dart';
import '../utils/baixar_arquivo.dart';
import '../utils/formatadores_br.dart';

Future<bool> _confirmarExclusao(BuildContext context, String titulo, String mensagem) async {
  final ok = await showDialog<bool>(
    context: context,
    builder: (ctx) => AlertDialog(
      title: Text(titulo),
      content: Text(mensagem),
      actions: [
        TextButton(onPressed: () => Navigator.pop(ctx, false), child: const Text('Cancelar')),
        FilledButton(
          style: FilledButton.styleFrom(backgroundColor: Theme.of(ctx).colorScheme.error),
          onPressed: () => Navigator.pop(ctx, true),
          child: const Text('Excluir'),
        ),
      ],
    ),
  );
  return ok == true;
}

/// Detalhe, edicao (PUT), gestao de contatos e exclusao (DELETE) de um Cliente.
Future<bool> abrirDetalheCliente({
  required BuildContext context,
  required ProjetoAdvogadoApiClient api,
  required Map<String, dynamic> cliente,
  required void Function(Object) onError,
}) async {
  var tipoPessoa = (cliente['tipoPessoa'] as String?) ?? 'PF';
  var status = (cliente['status'] as String?) ?? 'ATIVO';
  final nomeCtrl = TextEditingController(text: '${cliente['nomeRazaoSocial'] ?? ''}');
  final docCtrl = TextEditingController(text: FormatadoresBr.cpfOuCnpj('${cliente['cpfCnpj'] ?? ''}'));
  final rgIeCtrl = TextEditingController(text: '${cliente['rgIe'] ?? ''}');
  final emailCtrl = TextEditingController(text: '${cliente['email'] ?? ''}');
  final telCtrl = TextEditingController(text: '${cliente['telefone'] ?? ''}');
  final obsCtrl = TextEditingController(text: '${cliente['observacoes'] ?? ''}');

  List<dynamic> contatos = [];
  Map<String, dynamic>? acessoPortal;
  try {
    contatos = await api.listarContatosCliente(cliente['id'] as String);
  } catch (_) {
    // Mantem lista vazia caso o backend nao retorne contatos
  }
  try {
    acessoPortal = await api.consultarAcessoPortalCliente(cliente['id'] as String);
  } catch (_) {
    acessoPortal = null;
  }
  if (!context.mounted) return false;

  final alterado = await showModalBottomSheet<bool>(
    context: context,
    isScrollControlled: true,
    showDragHandle: true,
    builder: (ctx) => StatefulBuilder(
      builder: (ctx, setModalState) => SafeArea(
        child: Padding(
          padding: EdgeInsets.only(
            left: 16,
            right: 16,
            top: 8,
            bottom: MediaQuery.of(ctx).viewInsets.bottom + 16,
          ),
          child: SingleChildScrollView(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                Text('Detalhes e Edicao do Cliente', style: Theme.of(ctx).textTheme.titleLarge),
                const SizedBox(height: 12),
                Row(
                  children: [
                    Expanded(
                      child: DropdownButtonFormField<String>(
                        initialValue: tipoPessoa,
                        decoration: const InputDecoration(labelText: 'Tipo'),
                        items: const [
                          DropdownMenuItem(value: 'PF', child: Text('PF')),
                          DropdownMenuItem(value: 'PJ', child: Text('PJ')),
                        ],
                        onChanged: (v) {
                          if (v != null) setModalState(() => tipoPessoa = v);
                        },
                      ),
                    ),
                    const SizedBox(width: 12),
                    Expanded(
                      child: DropdownButtonFormField<String>(
                        initialValue: status,
                        decoration: const InputDecoration(labelText: 'Status'),
                        items: const [
                          DropdownMenuItem(value: 'PROSPECTO', child: Text('Prospecto')),
                          DropdownMenuItem(value: 'ATIVO', child: Text('Ativo')),
                          DropdownMenuItem(value: 'INATIVO', child: Text('Inativo')),
                        ],
                        onChanged: (v) {
                          if (v != null) setModalState(() => status = v);
                        },
                      ),
                    ),
                  ],
                ),
                TextField(controller: nomeCtrl, decoration: const InputDecoration(labelText: 'Nome / Razao Social')),
                TextField(
                  controller: docCtrl,
                  inputFormatters: [CpfCnpjInputFormatter()],
                  decoration: const InputDecoration(labelText: 'CPF ou CNPJ'),
                ),
                TextField(controller: rgIeCtrl, decoration: const InputDecoration(labelText: 'RG / Inscricao Estadual')),
                TextField(controller: emailCtrl, decoration: const InputDecoration(labelText: 'E-mail')),
                TextField(controller: telCtrl, decoration: const InputDecoration(labelText: 'Telefone')),
                TextField(controller: obsCtrl, decoration: const InputDecoration(labelText: 'Observacoes')),
                const SizedBox(height: 16),
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Text('Contatos (${contatos.length})', style: Theme.of(ctx).textTheme.titleSmall),
                    TextButton.icon(
                      onPressed: () async {
                        final cNome = TextEditingController();
                        final cEmail = TextEditingController();
                        final cWhats = TextEditingController();
                        var cargo = 'FINANCEIRO';
                        final ok = await showDialog<bool>(
                          context: ctx,
                          builder: (dCtx) => StatefulBuilder(
                            builder: (dCtx, setD) => AlertDialog(
                              title: const Text('Novo Contato'),
                              content: Column(
                                mainAxisSize: MainAxisSize.min,
                                children: [
                                  TextField(controller: cNome, decoration: const InputDecoration(labelText: 'Nome')),
                                  DropdownButtonFormField<String>(
                                    initialValue: cargo,
                                    decoration: const InputDecoration(labelText: 'Funcao'),
                                    items: const [
                                      DropdownMenuItem(value: 'SOCIO', child: Text('Socio')),
                                      DropdownMenuItem(value: 'FINANCEIRO', child: Text('Financeiro')),
                                      DropdownMenuItem(value: 'JURIDICO', child: Text('Juridico')),
                                      DropdownMenuItem(value: 'OUTRO', child: Text('Outro')),
                                    ],
                                    onChanged: (v) {
                                      if (v != null) setD(() => cargo = v);
                                    },
                                  ),
                                  TextField(controller: cEmail, decoration: const InputDecoration(labelText: 'E-mail')),
                                  TextField(controller: cWhats, decoration: const InputDecoration(labelText: 'WhatsApp')),
                                ],
                              ),
                              actions: [
                                TextButton(onPressed: () => Navigator.pop(dCtx, false), child: const Text('Cancelar')),
                                FilledButton(
                                  onPressed: () async {
                                    try {
                                      await api.adicionarContatoCliente(
                                        clienteId: cliente['id'] as String,
                                        nome: cNome.text.trim(),
                                        cargoFuncao: cargo,
                                        email: cEmail.text.trim(),
                                        whatsapp: cWhats.text.trim(),
                                      );
                                      if (dCtx.mounted) Navigator.pop(dCtx, true);
                                    } catch (e) {
                                      onError(e);
                                    }
                                  },
                                  child: const Text('Salvar'),
                                ),
                              ],
                            ),
                          ),
                        );
                        if (ok == true) {
                          final atualizados = await api.listarContatosCliente(cliente['id'] as String);
                          setModalState(() => contatos = atualizados);
                        }
                      },
                      icon: const Icon(Icons.person_add_alt, size: 18),
                      label: const Text('Contato'),
                    ),
                  ],
                ),
                ...contatos.map((ct) => ListTile(
                      dense: true,
                      leading: const Icon(Icons.contact_phone_outlined),
                      title: Text('${ct['nome']} (${ct['cargoFuncao']})'),
                      subtitle: Text('${ct['email'] ?? ''} ${ct['whatsapp'] ?? ''}'.trim()),
                      trailing: IconButton(
                        icon: const Icon(Icons.delete_outline, size: 18),
                        onPressed: () async {
                          await api.removerContatoCliente(cliente['id'] as String, ct['id'] as String);
                          final atualizados = await api.listarContatosCliente(cliente['id'] as String);
                          setModalState(() => contatos = atualizados);
                        },
                      ),
                    )),
                const SizedBox(height: 16),
                Card(
                  color: Theme.of(ctx).colorScheme.surfaceContainerHighest,
                  child: Padding(
                    padding: const EdgeInsets.all(12),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Row(
                          children: [
                            const Icon(Icons.lock_person_outlined, size: 20),
                            const SizedBox(width: 8),
                            Text('Portal do Cliente', style: Theme.of(ctx).textTheme.titleSmall),
                          ],
                        ),
                        const SizedBox(height: 6),
                        Text(
                          acessoPortal != null && acessoPortal!['ativo'] == true
                              ? 'Acesso ativo: ${acessoPortal!['email']}'
                              : 'Cliente ainda sem acesso ativo ao Portal.',
                          style: Theme.of(ctx).textTheme.bodySmall,
                        ),
                        const SizedBox(height: 8),
                        Wrap(
                          spacing: 8,
                          children: [
                            FilledButton.tonalIcon(
                              onPressed: () async {
                                final pEmailCtrl = TextEditingController(
                                  text: '${acessoPortal?['email'] ?? emailCtrl.text}',
                                );
                                final pSenhaCtrl = TextEditingController();
                                final ok = await showDialog<bool>(
                                  context: ctx,
                                  builder: (dCtx) => AlertDialog(
                                    title: const Text('Liberar Acesso ao Portal'),
                                    content: Column(
                                      mainAxisSize: MainAxisSize.min,
                                      children: [
                                        TextField(
                                          controller: pEmailCtrl,
                                          decoration: const InputDecoration(labelText: 'E-mail de login do cliente'),
                                        ),
                                        TextField(
                                          controller: pSenhaCtrl,
                                          obscureText: true,
                                          decoration: const InputDecoration(labelText: 'Senha inicial (min. 6 chars)'),
                                        ),
                                      ],
                                    ),
                                    actions: [
                                      TextButton(
                                        onPressed: () => Navigator.pop(dCtx, false),
                                        child: const Text('Cancelar'),
                                      ),
                                      FilledButton(
                                        onPressed: () async {
                                          try {
                                            final novo = await api.liberarAcessoPortalCliente(
                                              clienteId: cliente['id'] as String,
                                              email: pEmailCtrl.text.trim(),
                                              senhaInicial: pSenhaCtrl.text,
                                            );
                                            acessoPortal = novo;
                                            if (dCtx.mounted) Navigator.pop(dCtx, true);
                                          } catch (e) {
                                            onError(e);
                                          }
                                        },
                                        child: const Text('Liberar'),
                                      ),
                                    ],
                                  ),
                                );
                                if (ok == true) setModalState(() {});
                              },
                              icon: const Icon(Icons.vpn_key_outlined, size: 18),
                              label: Text(
                                acessoPortal != null && acessoPortal!['ativo'] == true
                                    ? 'Redefinir Senha'
                                    : 'Liberar Acesso ao Portal',
                              ),
                            ),
                            if (acessoPortal != null && acessoPortal!['ativo'] == true)
                              OutlinedButton.icon(
                                onPressed: () async {
                                  try {
                                    await api.revogarAcessoPortalCliente(cliente['id'] as String);
                                    setModalState(() => acessoPortal = {...acessoPortal!, 'ativo': false});
                                  } catch (e) {
                                    onError(e);
                                  }
                                },
                                icon: const Icon(Icons.block, size: 18),
                                label: const Text('Revogar'),
                              ),
                          ],
                        ),
                      ],
                    ),
                  ),
                ),
                const SizedBox(height: 16),
                Row(
                  children: [
                    OutlinedButton.icon(
                      style: OutlinedButton.styleFrom(foregroundColor: Theme.of(ctx).colorScheme.error),
                      onPressed: () async {
                        final confirmar = await _confirmarExclusao(
                          ctx,
                          'Remover cliente?',
                          'O cliente sera inativado (exclusao logica com registro de autoria e IP).',
                        );
                        if (!confirmar) return;
                        try {
                          await api.removerCliente(cliente['id'] as String);
                          if (ctx.mounted) Navigator.pop(ctx, true);
                        } catch (e) {
                          onError(e);
                        }
                      },
                      icon: const Icon(Icons.delete_outline),
                      label: const Text('Excluir'),
                    ),
                    const Spacer(),
                    FilledButton.icon(
                      onPressed: () async {
                        try {
                          await api.atualizarCliente(
                            id: cliente['id'] as String,
                            tipoPessoa: tipoPessoa,
                            nomeRazaoSocial: nomeCtrl.text.trim(),
                            cpfCnpj: FormatadoresBr.apenasDigitos(docCtrl.text),
                            rgIe: rgIeCtrl.text.trim(),
                            email: emailCtrl.text.trim(),
                            telefone: telCtrl.text.trim(),
                            status: status,
                            observacoes: obsCtrl.text.trim(),
                          );
                          if (ctx.mounted) Navigator.pop(ctx, true);
                        } catch (e) {
                          onError(e);
                        }
                      },
                      icon: const Icon(Icons.save),
                      label: const Text('Salvar Alteracoes'),
                    ),
                  ],
                ),
              ],
            ),
          ),
        ),
      ),
    ),
  );
  return alterado == true;
}

/// Detalhe, edicao (PUT), geracao de parcelas e exclusao (DELETE) de um Contrato.
Future<bool> abrirDetalheContrato({
  required BuildContext context,
  required ProjetoAdvogadoApiClient api,
  required Map<String, dynamic> contrato,
  required void Function(Object) onError,
}) async {
  final tituloCtrl = TextEditingController(text: '${contrato['titulo'] ?? ''}');
  final valorCtrl = TextEditingController(text: '${contrato['valorTotal'] ?? 0}');
  var status = (contrato['status'] as String?) ?? 'ATIVO';

  final alterado = await showModalBottomSheet<bool>(
    context: context,
    isScrollControlled: true,
    showDragHandle: true,
    builder: (ctx) => StatefulBuilder(
      builder: (ctx, setModalState) => SafeArea(
        child: Padding(
          padding: EdgeInsets.only(
            left: 16,
            right: 16,
            top: 8,
            bottom: MediaQuery.of(ctx).viewInsets.bottom + 16,
          ),
          child: SingleChildScrollView(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                Text('Contrato ${contrato['numeroContrato']}', style: Theme.of(ctx).textTheme.titleLarge),
                const SizedBox(height: 8),
                Text('Cliente: ${contrato['clienteNome'] ?? 'Sem cliente'} • ${contrato['modalidadeCobranca']}'),
                TextField(controller: tituloCtrl, decoration: const InputDecoration(labelText: 'Titulo')),
                TextField(
                  controller: valorCtrl,
                  keyboardType: TextInputType.number,
                  decoration: const InputDecoration(labelText: 'Valor Total (R\$)'),
                ),
                DropdownButtonFormField<String>(
                  initialValue: status,
                  decoration: const InputDecoration(labelText: 'Status'),
                  items: const [
                    DropdownMenuItem(value: 'RASCUNHO', child: Text('Rascunho')),
                    DropdownMenuItem(value: 'ATIVO', child: Text('Ativo')),
                    DropdownMenuItem(value: 'SUSPENSO', child: Text('Suspenso')),
                    DropdownMenuItem(value: 'ENCERRADO', child: Text('Encerrado')),
                    DropdownMenuItem(value: 'CANCELADO', child: Text('Cancelado')),
                  ],
                  onChanged: (v) {
                    if (v != null) setModalState(() => status = v);
                  },
                ),
                const SizedBox(height: 12),
                FilledButton.tonalIcon(
                  onPressed: () async {
                    try {
                      final hoje = DateTime.now().toIso8601String().split('T').first;
                      await api.gerarParcelas(
                        contratoId: contrato['id'] as String,
                        quantidadeParcelas: 3,
                        primeiroVencimento: hoje,
                      );
                      if (ctx.mounted) Navigator.pop(ctx, true);
                    } catch (e) {
                      onError(e);
                    }
                  },
                  icon: const Icon(Icons.calendar_month),
                  label: const Text('Gerar 3 Parcelas'),
                ),
                const SizedBox(height: 16),
                Row(
                  children: [
                    OutlinedButton.icon(
                      style: OutlinedButton.styleFrom(foregroundColor: Theme.of(ctx).colorScheme.error),
                      onPressed: () async {
                        final ok = await _confirmarExclusao(ctx, 'Cancelar contrato?', 'Deseja remover este contrato?');
                        if (!ok) return;
                        try {
                          await api.removerContrato(contrato['id'] as String);
                          if (ctx.mounted) Navigator.pop(ctx, true);
                        } catch (e) {
                          onError(e);
                        }
                      },
                      icon: const Icon(Icons.delete_outline),
                      label: const Text('Excluir'),
                    ),
                    const Spacer(),
                    FilledButton.icon(
                      onPressed: () async {
                        try {
                          await api.atualizarContrato(
                            id: contrato['id'] as String,
                            numeroContrato: contrato['numeroContrato'] as String,
                            tipoContrato: contrato['tipoContrato'] as String,
                            clienteId: contrato['clienteId'] as String?,
                            titulo: tituloCtrl.text.trim(),
                            modalidadeCobranca: contrato['modalidadeCobranca'] as String,
                            valorTotal: FormatadoresBr.parseMoeda(valorCtrl.text),
                            dataInicio: contrato['dataInicio'] as String,
                            status: status,
                          );
                          if (ctx.mounted) Navigator.pop(ctx, true);
                        } catch (e) {
                          onError(e);
                        }
                      },
                      icon: const Icon(Icons.save),
                      label: const Text('Salvar'),
                    ),
                  ],
                ),
              ],
            ),
          ),
        ),
      ),
    ),
  );
  return alterado == true;
}

/// Detalhe, edicao (PUT), baixa com forma de pagamento e exclusao (DELETE) de Conta a Pagar.
Future<bool> abrirDetalheContaPagar({
  required BuildContext context,
  required ProjetoAdvogadoApiClient api,
  required Map<String, dynamic> conta,
  required List<dynamic> contasBancarias,
  required void Function(Object) onError,
}) async {
  final descCtrl = TextEditingController(text: '${conta['descricao'] ?? ''}');
  final valorCtrl = TextEditingController(text: '${conta['valorOriginal'] ?? 0}');
  final vencCtrl = TextEditingController(text: '${conta['dataVencimento'] ?? ''}');
  var formaPagamento = (conta['formaPagamento'] as String?) ?? 'PIX';
  final pendente = conta['status'] == 'PENDENTE' || conta['status'] == 'PARCIAL';

  final alterado = await showModalBottomSheet<bool>(
    context: context,
    isScrollControlled: true,
    showDragHandle: true,
    builder: (ctx) => StatefulBuilder(
      builder: (ctx, setModalState) => SafeArea(
        child: Padding(
          padding: EdgeInsets.only(
            left: 16,
            right: 16,
            top: 8,
            bottom: MediaQuery.of(ctx).viewInsets.bottom + 16,
          ),
          child: SingleChildScrollView(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                Text('Conta a Pagar', style: Theme.of(ctx).textTheme.titleLarge),
                const SizedBox(height: 6),
                Text('Status: ${conta['status']} • Saldo aberto: ${FormatadoresBr.moeda(conta['saldoEmAberto'])}'),
                TextField(controller: descCtrl, decoration: const InputDecoration(labelText: 'Descricao')),
                TextField(
                  controller: valorCtrl,
                  keyboardType: TextInputType.number,
                  decoration: const InputDecoration(labelText: 'Valor Original (R\$)'),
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
                    if (v != null) setModalState(() => formaPagamento = v);
                  },
                ),
                const SizedBox(height: 14),
                if (pendente && contasBancarias.isNotEmpty)
                  FilledButton.tonalIcon(
                    onPressed: () async {
                      try {
                        final hoje = DateTime.now().toIso8601String().split('T').first;
                        await api.baixarContaPagar(
                          contaPagarId: conta['id'] as String,
                          contaBancariaId: contasBancarias.first['id'] as String,
                          dataPagamento: hoje,
                          valorPago: (conta['saldoEmAberto'] as num).toDouble(),
                          formaPagamento: formaPagamento,
                        );
                        if (ctx.mounted) Navigator.pop(ctx, true);
                      } catch (e) {
                        onError(e);
                      }
                    },
                    icon: const Icon(Icons.check_circle_outline),
                    label: Text('Dar Baixa (${FormatadoresBr.moeda(conta['saldoEmAberto'])})'),
                  ),
                const SizedBox(height: 12),
                Row(
                  children: [
                    if (pendente)
                      OutlinedButton.icon(
                        style: OutlinedButton.styleFrom(foregroundColor: Theme.of(ctx).colorScheme.error),
                        onPressed: () async {
                          final ok = await _confirmarExclusao(ctx, 'Remover conta?', 'Deseja cancelar e remover esta conta?');
                          if (!ok) return;
                          try {
                            await api.removerContaPagar(conta['id'] as String);
                            if (ctx.mounted) Navigator.pop(ctx, true);
                          } catch (e) {
                            onError(e);
                          }
                        },
                        icon: const Icon(Icons.delete_outline),
                        label: const Text('Excluir'),
                      ),
                    const Spacer(),
                    if (pendente)
                      FilledButton.icon(
                        onPressed: () async {
                          try {
                            await api.atualizarContaPagar(
                              id: conta['id'] as String,
                              categoriaId: conta['categoriaId'] as String,
                              descricao: descCtrl.text.trim(),
                              valorOriginal: FormatadoresBr.parseMoeda(valorCtrl.text),
                              dataVencimento: vencCtrl.text.trim(),
                              formaPagamento: formaPagamento,
                            );
                            if (ctx.mounted) Navigator.pop(ctx, true);
                          } catch (e) {
                            onError(e);
                          }
                        },
                        icon: const Icon(Icons.save),
                        label: const Text('Salvar'),
                      ),
                  ],
                ),
              ],
            ),
          ),
        ),
      ),
    ),
  );
  return alterado == true;
}

/// Detalhe, edicao (PUT), equipe/documentos e arquivamento (DELETE) de Processo.
Future<bool> abrirDetalheProcesso({
  required BuildContext context,
  required ProjetoAdvogadoApiClient api,
  required Map<String, dynamic> processo,
  required void Function(Object) onError,
}) async {
  final tituloCtrl = TextEditingController(text: '${processo['titulo'] ?? ''}');
  final tribunalCtrl = TextEditingController(text: '${processo['tribunal'] ?? ''}');
  final comarcaCtrl = TextEditingController(text: '${processo['comarca'] ?? ''}');
  final ufCtrl = TextEditingController(text: '${processo['uf'] ?? ''}');
  var status = (processo['status'] as String?) ?? 'ATIVO';

  List<dynamic> equipe = [];
  List<dynamic> documentos = [];
  List<dynamic> andamentos = [];
  List<dynamic> prazos = [];
  List<dynamic> partes = [];
  try {
    final res = await Future.wait([
      api.listarResponsaveisProcesso(processo['id'] as String),
      api.listarDocumentosProcesso(processo['id'] as String),
      api.listarAndamentosProcesso(processo['id'] as String),
      api.listarPrazosDoProcesso(processo['id'] as String),
      api.listarPartesProcesso(processo['id'] as String),
    ]);
    equipe = res[0];
    documentos = res[1];
    andamentos = res[2];
    prazos = res[3];
    partes = res[4];
  } catch (_) {
    // Mantem listas vazias se indisponivel
  }
  if (!context.mounted) return false;

  final alterado = await showModalBottomSheet<bool>(
    context: context,
    isScrollControlled: true,
    showDragHandle: true,
    builder: (ctx) => StatefulBuilder(
      builder: (ctx, setModalState) => SafeArea(
        child: Padding(
          padding: EdgeInsets.only(
            left: 16,
            right: 16,
            top: 8,
            bottom: MediaQuery.of(ctx).viewInsets.bottom + 16,
          ),
          child: SingleChildScrollView(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                Text(FormatadoresBr.cnj('${processo['numeroCnj'] ?? ''}'), style: Theme.of(ctx).textTheme.titleLarge),
                const SizedBox(height: 6),
                Text('Cliente: ${processo['clienteNome']} • Area: ${processo['areaDireito']}'),
                TextField(controller: tituloCtrl, decoration: const InputDecoration(labelText: 'Titulo da Acao')),
                Row(
                  children: [
                    Expanded(child: TextField(controller: tribunalCtrl, decoration: const InputDecoration(labelText: 'Tribunal'))),
                    const SizedBox(width: 8),
                    Expanded(child: TextField(controller: comarcaCtrl, decoration: const InputDecoration(labelText: 'Comarca'))),
                    const SizedBox(width: 8),
                    SizedBox(width: 64, child: TextField(controller: ufCtrl, decoration: const InputDecoration(labelText: 'UF'))),
                  ],
                ),
                DropdownButtonFormField<String>(
                  initialValue: status,
                  decoration: const InputDecoration(labelText: 'Status'),
                  items: const [
                    DropdownMenuItem(value: 'ATIVO', child: Text('Ativo')),
                    DropdownMenuItem(value: 'SUSPENSO', child: Text('Suspenso')),
                    DropdownMenuItem(value: 'ARQUIVADO', child: Text('Arquivado')),
                    DropdownMenuItem(value: 'ACORDO', child: Text('Acordo')),
                    DropdownMenuItem(value: 'ENCERRADO_EXITO', child: Text('Encerrado (Exito)')),
                    DropdownMenuItem(value: 'ENCERRADO_PERDA', child: Text('Encerrado (Perda)')),
                  ],
                  onChanged: (v) {
                    if (v != null) setModalState(() => status = v);
                  },
                ),
                const SizedBox(height: 12),
                Text(
                  'Equipe (${equipe.length}) • Partes (${partes.length}) • Andamentos (${andamentos.length}) • Prazos (${prazos.length}) • Docs (${documentos.length})',
                  style: Theme.of(ctx).textTheme.bodySmall,
                ),
                const SizedBox(height: 10),
                Wrap(
                  spacing: 8,
                  runSpacing: 8,
                  children: [
                    ActionChip(
                      avatar: const Icon(Icons.timeline, size: 16),
                      label: const Text('+ Andamento'),
                      onPressed: () async {
                        final aTit = TextEditingController();
                        final aDesc = TextEditingController();
                        final ok = await showDialog<bool>(
                          context: ctx,
                          builder: (dCtx) => AlertDialog(
                            title: const Text('Novo Andamento'),
                            content: Column(
                              mainAxisSize: MainAxisSize.min,
                              children: [
                                TextField(controller: aTit, decoration: const InputDecoration(labelText: 'Titulo')),
                                TextField(controller: aDesc, decoration: const InputDecoration(labelText: 'Descricao')),
                              ],
                            ),
                            actions: [
                              TextButton(onPressed: () => Navigator.pop(dCtx, false), child: const Text('Cancelar')),
                              FilledButton(
                                onPressed: () async {
                                  try {
                                    await api.registrarAndamentoProcesso(
                                      processoId: processo['id'] as String,
                                      titulo: aTit.text.trim(),
                                      descricao: aDesc.text.trim(),
                                    );
                                    if (dCtx.mounted) Navigator.pop(dCtx, true);
                                  } catch (e) {
                                    onError(e);
                                  }
                                },
                                child: const Text('Salvar'),
                              ),
                            ],
                          ),
                        );
                        if (ok == true) {
                          final atualizados = await api.listarAndamentosProcesso(processo['id'] as String);
                          setModalState(() => andamentos = atualizados);
                        }
                      },
                    ),
                    ActionChip(
                      avatar: const Icon(Icons.event_available, size: 16),
                      label: const Text('+ Prazo'),
                      onPressed: () async {
                        final pTit = TextEditingController();
                        final pData = TextEditingController(
                          text: DateTime.now().add(const Duration(days: 5)).toIso8601String().substring(0, 10),
                        );
                        var tipoPrazo = 'PRAZO_FATAL';
                        final ok = await showDialog<bool>(
                          context: ctx,
                          builder: (dCtx) => StatefulBuilder(
                            builder: (dCtx, setD) => AlertDialog(
                              title: const Text('Novo Prazo / Audiencia'),
                              content: Column(
                                mainAxisSize: MainAxisSize.min,
                                children: [
                                  DropdownButtonFormField<String>(
                                    initialValue: tipoPrazo,
                                    decoration: const InputDecoration(labelText: 'Tipo'),
                                    items: const [
                                      DropdownMenuItem(value: 'PRAZO_FATAL', child: Text('Prazo Fatal')),
                                      DropdownMenuItem(value: 'AUDIENCIA', child: Text('Audiencia')),
                                      DropdownMenuItem(value: 'PERICIA', child: Text('Pericia')),
                                      DropdownMenuItem(value: 'TAREFA', child: Text('Tarefa')),
                                    ],
                                    onChanged: (v) {
                                      if (v != null) setD(() => tipoPrazo = v);
                                    },
                                  ),
                                  TextField(controller: pTit, decoration: const InputDecoration(labelText: 'Titulo')),
                                  TextField(
                                    controller: pData,
                                    decoration: const InputDecoration(labelText: 'Data limite (AAAA-MM-DD)'),
                                  ),
                                ],
                              ),
                              actions: [
                                TextButton(onPressed: () => Navigator.pop(dCtx, false), child: const Text('Cancelar')),
                                FilledButton(
                                  onPressed: () async {
                                    try {
                                      await api.criarPrazoProcesso(
                                        processoId: processo['id'] as String,
                                        tipo: tipoPrazo,
                                        titulo: pTit.text.trim(),
                                        dataLimiteIso: '${pData.text.trim()}T18:00:00Z',
                                      );
                                      if (dCtx.mounted) Navigator.pop(dCtx, true);
                                    } catch (e) {
                                      onError(e);
                                    }
                                  },
                                  child: const Text('Salvar'),
                                ),
                              ],
                            ),
                          ),
                        );
                        if (ok == true) {
                          final atualizados = await api.listarPrazosDoProcesso(processo['id'] as String);
                          setModalState(() => prazos = atualizados);
                        }
                      },
                    ),
                    ActionChip(
                      avatar: const Icon(Icons.people_outline, size: 16),
                      label: const Text('+ Parte'),
                      onPressed: () async {
                        final ptNome = TextEditingController();
                        final ptAdv = TextEditingController();
                        final ptOab = TextEditingController();
                        var papel = 'REU';
                        final ok = await showDialog<bool>(
                          context: ctx,
                          builder: (dCtx) => StatefulBuilder(
                            builder: (dCtx, setD) => AlertDialog(
                              title: const Text('Nova Parte do Processo'),
                              content: Column(
                                mainAxisSize: MainAxisSize.min,
                                children: [
                                  TextField(controller: ptNome, decoration: const InputDecoration(labelText: 'Nome')),
                                  DropdownButtonFormField<String>(
                                    initialValue: papel,
                                    decoration: const InputDecoration(labelText: 'Papel'),
                                    items: const [
                                      DropdownMenuItem(value: 'AUTOR', child: Text('Autor')),
                                      DropdownMenuItem(value: 'REU', child: Text('Reu')),
                                      DropdownMenuItem(value: 'TERCEIRO', child: Text('Terceiro')),
                                      DropdownMenuItem(value: 'TESTEMUNHA', child: Text('Testemunha')),
                                    ],
                                    onChanged: (v) {
                                      if (v != null) setD(() => papel = v);
                                    },
                                  ),
                                  TextField(
                                    controller: ptAdv,
                                    decoration: const InputDecoration(labelText: 'Advogado contrario (opcional)'),
                                  ),
                                  TextField(controller: ptOab, decoration: const InputDecoration(labelText: 'OAB (opcional)')),
                                ],
                              ),
                              actions: [
                                TextButton(onPressed: () => Navigator.pop(dCtx, false), child: const Text('Cancelar')),
                                FilledButton(
                                  onPressed: () async {
                                    try {
                                      await api.adicionarParteProcesso(
                                        processoId: processo['id'] as String,
                                        nome: ptNome.text.trim(),
                                        papel: papel,
                                        advogadoNome: ptAdv.text.trim(),
                                        advogadoOab: ptOab.text.trim(),
                                      );
                                      if (dCtx.mounted) Navigator.pop(dCtx, true);
                                    } catch (e) {
                                      onError(e);
                                    }
                                  },
                                  child: const Text('Salvar'),
                                ),
                              ],
                            ),
                          ),
                        );
                        if (ok == true) {
                          final atualizados = await api.listarPartesProcesso(processo['id'] as String);
                          setModalState(() => partes = atualizados);
                        }
                      },
                    ),
                    OutlinedButton.icon(
                      onPressed: () async {
                        try {
                          final picked = await FilePicker.pickFiles(
                            type: FileType.custom,
                            allowedExtensions: ['pdf', 'png', 'jpg', 'jpeg', 'txt', 'docx'],
                          );
                          if (picked.isEmpty) return;
                          final file = picked.first;
                          final bytes = await file.readAsBytes();
                          await api.uploadDocumentoProcesso(
                            processoId: processo['id'] as String,
                            nomeArquivo: file.name,
                            bytes: bytes,
                            visivelCliente: true,
                          );
                          final atualizados = await api.listarDocumentosProcesso(processo['id'] as String);
                          setModalState(() => documentos = atualizados);
                          if (!ctx.mounted) return;
                          ScaffoldMessenger.of(ctx).showSnackBar(
                            SnackBar(content: Text('Documento "${file.name}" anexado com sucesso!')),
                          );
                        } catch (e) {
                          onError(e);
                        }
                      },
                      icon: const Icon(Icons.upload_file_outlined),
                      label: const Text('Anexar PDF / Arquivo'),
                    ),
                    OutlinedButton.icon(
                      onPressed: () async {
                        try {
                          final bytes = await api.baixarFichaProcessoPdf(processo['id'] as String);
                          final msg = await salvarOuBaixarArquivo(
                            bytes: bytes,
                            nomeArquivo: 'ficha-processo-${processo['numeroCnj'] ?? processo['id']}.pdf',
                            mimeType: 'application/pdf',
                          );
                          if (!ctx.mounted) return;
                          ScaffoldMessenger.of(ctx).showSnackBar(SnackBar(content: Text(msg)));
                        } catch (e) {
                          onError(e);
                        }
                      },
                      icon: const Icon(Icons.picture_as_pdf_outlined),
                      label: const Text('Exportar Ficha (PDF)'),
                    ),
                  ],
                ),
                const SizedBox(height: 16),
                Row(
                  children: [
                    OutlinedButton.icon(
                      style: OutlinedButton.styleFrom(foregroundColor: Theme.of(ctx).colorScheme.error),
                      onPressed: () async {
                        final ok = await _confirmarExclusao(ctx, 'Arquivar processo?', 'O processo sera arquivado (soft delete).');
                        if (!ok) return;
                        try {
                          await api.arquivarProcesso(processo['id'] as String);
                          if (ctx.mounted) Navigator.pop(ctx, true);
                        } catch (e) {
                          onError(e);
                        }
                      },
                      icon: const Icon(Icons.archive_outlined),
                      label: const Text('Arquivar'),
                    ),
                    const Spacer(),
                    FilledButton.icon(
                      onPressed: () async {
                        try {
                          await api.atualizarProcesso(
                            id: processo['id'] as String,
                            numeroCnj: processo['numeroCnj'] as String,
                            titulo: tituloCtrl.text.trim(),
                            clienteId: processo['clienteId'] as String,
                            areaDireito: processo['areaDireito'] as String,
                            tribunal: tribunalCtrl.text.trim(),
                            comarca: comarcaCtrl.text.trim(),
                            uf: ufCtrl.text.trim(),
                            status: status,
                          );
                          if (ctx.mounted) Navigator.pop(ctx, true);
                        } catch (e) {
                          onError(e);
                        }
                      },
                      icon: const Icon(Icons.save),
                      label: const Text('Salvar'),
                    ),
                  ],
                ),
              ],
            ),
          ),
        ),
      ),
    ),
  );
  return alterado == true;
}
