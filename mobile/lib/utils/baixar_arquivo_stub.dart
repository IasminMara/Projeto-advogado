import 'dart:typed_data';

/// Implementacao padrao (testes automatizados / mobile) quando nao esta em ambiente Web.
Future<String> salvarOuBaixarArquivo({
  required Uint8List bytes,
  required String nomeArquivo,
  required String mimeType,
}) async {
  return 'Arquivo "$nomeArquivo" recebido (${bytes.length} bytes).';
}
