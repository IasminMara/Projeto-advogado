import 'package:flutter/material.dart';

/// Abre uma segunda tela modal centralizada na tela (Web, Desktop e Mobile),
/// evitando sobreposicao com a barra inferior de navegacao e a barra de tarefas.
Future<T?> abrirModalCentralizado<T>({
  required BuildContext context,
  required WidgetBuilder builder,
  double maxWidth = 640,
}) {
  return showDialog<T>(
    context: context,
    builder: (ctx) {
      final alturaTela = MediaQuery.of(ctx).size.height;
      return Dialog(
        insetPadding: const EdgeInsets.symmetric(horizontal: 20, vertical: 28),
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(20)),
        clipBehavior: Clip.antiAlias,
        child: ConstrainedBox(
          constraints: BoxConstraints(
            maxWidth: maxWidth,
            maxHeight: alturaTela * 0.85,
          ),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              Padding(
                padding: const EdgeInsets.only(top: 6, right: 6),
                child: Align(
                  alignment: Alignment.centerRight,
                  child: IconButton(
                    icon: const Icon(Icons.close),
                    tooltip: 'Fechar',
                    onPressed: () => Navigator.of(ctx).pop(),
                  ),
                ),
              ),
              Flexible(child: builder(ctx)),
            ],
          ),
        ),
      );
    },
  );
}
