import 'package:flutter/services.dart';

/// Utilitarios puros de formatacao e mascaras brasileiras (CPF, CNPJ, CNJ e Real R$).
class FormatadoresBr {
  FormatadoresBr._();

  static String apenasDigitos(String? valor) {
    if (valor == null) return '';
    return valor.replaceAll(RegExp(r'\D'), '');
  }

  static String cpf(String? valor) {
    final d = apenasDigitos(valor);
    if (d.length != 11) return valor ?? '';
    return '${d.substring(0, 3)}.${d.substring(3, 6)}.${d.substring(6, 9)}-${d.substring(9)}';
  }

  static String cnpj(String? valor) {
    final d = apenasDigitos(valor);
    if (d.length != 14) return valor ?? '';
    return '${d.substring(0, 2)}.${d.substring(2, 5)}.${d.substring(5, 8)}/${d.substring(8, 12)}-${d.substring(12)}';
  }

  static String cpfOuCnpj(String? valor) {
    final d = apenasDigitos(valor);
    if (d.length == 11) return cpf(d);
    if (d.length == 14) return cnpj(d);
    return valor ?? '';
  }

  /// Formata numero CNJ de 20 digitos no padrao NNNNNNN-DD.AAAA.J.TR.OOOO.
  static String cnj(String? valor) {
    final d = apenasDigitos(valor);
    if (d.length != 20) return valor ?? '';
    return '${d.substring(0, 7)}-${d.substring(7, 9)}.${d.substring(9, 13)}.${d.substring(13, 14)}.${d.substring(14, 16)}.${d.substring(16, 20)}';
  }

  /// Formata numero para moeda brasileira: R$ 1.250,00 (suporta valores negativos).
  static String moeda(Object? valor) {
    final num n = valor is num ? valor : (double.tryParse('${valor ?? 0}') ?? 0);
    final negativo = n < 0;
    final fixo = n.abs().toStringAsFixed(2);
    final partes = fixo.split('.');
    final inteiro = partes[0];
    final centavos = partes[1];

    final buf = StringBuffer();
    for (int i = 0; i < inteiro.length; i++) {
      final posRestante = inteiro.length - i;
      buf.write(inteiro[i]);
      if (posRestante > 1 && posRestante % 3 == 1) {
        buf.write('.');
      }
    }
    return '${negativo ? '- ' : ''}R\$ $buf,$centavos';
  }

  /// Converte texto digitado em pt-BR ("1.250,50" ou "1250.50") para double.
  static double parseMoeda(String texto) {
    final limpo = texto.replaceAll('R\$', '').replaceAll(' ', '').trim();
    if (limpo.isEmpty) return 0;
    if (limpo.contains(',')) {
      return double.tryParse(limpo.replaceAll('.', '').replaceAll(',', '.')) ?? 0;
    }
    return double.tryParse(limpo) ?? 0;
  }

  /// Aplica mascara parcial conforme o usuario digita (CPF ate 11 digitos, CNPJ de 12 a 14).
  static String aplicarMascaraCpfCnpj(String entrada) {
    var d = apenasDigitos(entrada);
    if (d.length > 14) d = d.substring(0, 14);
    final buf = StringBuffer();
    if (d.length <= 11) {
      for (int i = 0; i < d.length; i++) {
        if (i == 3 || i == 6) buf.write('.');
        if (i == 9) buf.write('-');
        buf.write(d[i]);
      }
    } else {
      for (int i = 0; i < d.length; i++) {
        if (i == 2 || i == 5) buf.write('.');
        if (i == 8) buf.write('/');
        if (i == 12) buf.write('-');
        buf.write(d[i]);
      }
    }
    return buf.toString();
  }

  /// Aplica mascara parcial CNJ (NNNNNNN-DD.AAAA.J.TR.OOOO) conforme o usuario digita.
  static String aplicarMascaraCnj(String entrada) {
    var d = apenasDigitos(entrada);
    if (d.length > 20) d = d.substring(0, 20);
    final buf = StringBuffer();
    for (int i = 0; i < d.length; i++) {
      if (i == 7) buf.write('-');
      if (i == 9 || i == 13 || i == 14 || i == 16) buf.write('.');
      buf.write(d[i]);
    }
    return buf.toString();
  }
}

class CpfCnpjInputFormatter extends TextInputFormatter {
  @override
  TextEditingValue formatEditUpdate(TextEditingValue oldValue, TextEditingValue newValue) {
    final texto = FormatadoresBr.aplicarMascaraCpfCnpj(newValue.text);
    return TextEditingValue(
      text: texto,
      selection: TextSelection.collapsed(offset: texto.length),
    );
  }
}

class CnjInputFormatter extends TextInputFormatter {
  @override
  TextEditingValue formatEditUpdate(TextEditingValue oldValue, TextEditingValue newValue) {
    final texto = FormatadoresBr.aplicarMascaraCnj(newValue.text);
    return TextEditingValue(
      text: texto,
      selection: TextSelection.collapsed(offset: texto.length),
    );
  }
}
