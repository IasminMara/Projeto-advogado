import 'dart:js_interop';
import 'dart:typed_data';
import 'package:web/web.dart' as web;

/// Dispara o download real do arquivo no navegador (Chrome / Edge / Safari — Flutter Web).
Future<String> salvarOuBaixarArquivo({
  required Uint8List bytes,
  required String nomeArquivo,
  required String mimeType,
}) async {
  final blob = web.Blob(
    <JSAny>[bytes.toJS].toJS,
    web.BlobPropertyBag(type: mimeType),
  );
  final url = web.URL.createObjectURL(blob);
  final anchor = web.HTMLAnchorElement()
    ..href = url
    ..download = nomeArquivo
    ..style.display = 'none';
  web.document.body?.append(anchor);
  anchor.click();
  anchor.remove();
  web.URL.revokeObjectURL(url);
  return 'Download iniciado: $nomeArquivo (${bytes.length} bytes).';
}
