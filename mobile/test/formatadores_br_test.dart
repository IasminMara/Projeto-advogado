import 'package:flutter_test/flutter_test.dart';
import 'package:projetoadvogado_mobile/utils/formatadores_br.dart';

void main() {
  group('FormatadoresBr', () {
    test('formata CPF, CNPJ e CNJ corretamente', () {
      expect(FormatadoresBr.cpf('12345678901'), '123.456.789-01');
      expect(FormatadoresBr.cnpj('11222333000181'), '11.222.333/0001-81');
      expect(FormatadoresBr.cpfOuCnpj('12345678901'), '123.456.789-01');
      expect(FormatadoresBr.cpfOuCnpj('11222333000181'), '11.222.333/0001-81');
      expect(FormatadoresBr.cnj('00012345620268260100'), '0001234-56.2026.8.26.0100');
    });

    test('formata e converte moeda em Real (R\$)', () {
      expect(FormatadoresBr.moeda(0), 'R\$ 0,00');
      expect(FormatadoresBr.moeda(1250.5), 'R\$ 1.250,50');
      expect(FormatadoresBr.moeda(1234567.89), 'R\$ 1.234.567,89');
      expect(FormatadoresBr.moeda(-450.2), '- R\$ 450,20');

      expect(FormatadoresBr.parseMoeda('1.250,50'), 1250.5);
      expect(FormatadoresBr.parseMoeda('R\$ 3.000,00'), 3000.0);
      expect(FormatadoresBr.parseMoeda('500.75'), 500.75);
      expect(FormatadoresBr.parseMoeda(''), 0);
    });

    test('InputFormatters aplicam mascara ao vivo durante digitacao', () {
      final cpfCnpjFmt = CpfCnpjInputFormatter();
      final cpfRes = cpfCnpjFmt.formatEditUpdate(
        TextEditingValue.empty,
        const TextEditingValue(text: '12345678901'),
      );
      expect(cpfRes.text, '123.456.789-01');

      final cnpjRes = cpfCnpjFmt.formatEditUpdate(
        TextEditingValue.empty,
        const TextEditingValue(text: '1122233300018199'),
      );
      expect(cnpjRes.text, '11.222.333/0001-81');

      final cnjFmt = CnjInputFormatter();
      final cnjRes = cnjFmt.formatEditUpdate(
        TextEditingValue.empty,
        const TextEditingValue(text: '00012345620268260100'),
      );
      expect(cnjRes.text, '0001234-56.2026.8.26.0100');
    });
  });
}
