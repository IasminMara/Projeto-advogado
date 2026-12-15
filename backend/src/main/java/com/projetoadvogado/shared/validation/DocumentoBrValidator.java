package com.projetoadvogado.shared.validation;

import com.projetoadvogado.shared.exception.BusinessException;

/**
 * Validacao matematica oficial (Modulo 11 - Receita Federal) de CPF (11 digitos)
 * e CNPJ (14 digitos), rejeitando sequencias repetidas e digitos verificadores invalidos.
 */
public final class DocumentoBrValidator {

    private static final int[] PESOS_CNPJ_1 = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
    private static final int[] PESOS_CNPJ_2 = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};

    private DocumentoBrValidator() {
    }

    public static String apenasDigitos(String raw) {
        return raw == null ? "" : raw.replaceAll("\\D", "");
    }

    public static boolean isCpfValido(String raw) {
        String d = apenasDigitos(raw);
        if (d.length() != 11 || todosDigitosIguais(d)) {
            return false;
        }
        int dv1 = calcularDigitoCpf(d, 9, 10);
        int dv2 = calcularDigitoCpf(d, 10, 11);
        return (d.charAt(9) - '0') == dv1 && (d.charAt(10) - '0') == dv2;
    }

    public static boolean isCnpjValido(String raw) {
        String d = apenasDigitos(raw);
        if (d.length() != 14 || todosDigitosIguais(d)) {
            return false;
        }
        int dv1 = calcularDigitoCnpj(d, PESOS_CNPJ_1);
        int dv2 = calcularDigitoCnpj(d, PESOS_CNPJ_2);
        return (d.charAt(12) - '0') == dv1 && (d.charAt(13) - '0') == dv2;
    }

    public static String normalizarEValidarCnpj(String raw) {
        String d = apenasDigitos(raw);
        if (!isCnpjValido(d)) {
            throw new BusinessException("CNPJ invalido. Verifique os 14 digitos e os digitos verificadores.");
        }
        return d;
    }

    public static String normalizarEValidarCpf(String raw) {
        String d = apenasDigitos(raw);
        if (!isCpfValido(d)) {
            throw new BusinessException("CPF invalido. Verifique os 11 digitos e os digitos verificadores.");
        }
        return d;
    }

    public static String normalizarEValidarCpfOuCnpj(String raw) {
        String d = apenasDigitos(raw);
        boolean valido = (d.length() == 11 && isCpfValido(d))
                || (d.length() == 14 && isCnpjValido(d));
        if (!valido) {
            throw new BusinessException("CPF/CNPJ invalido. Informe um CPF (11 digitos) ou CNPJ (14 digitos) valido.");
        }
        return d;
    }

    private static boolean todosDigitosIguais(String digits) {
        char primeiro = digits.charAt(0);
        for (int i = 1; i < digits.length(); i++) {
            if (digits.charAt(i) != primeiro) {
                return false;
            }
        }
        return true;
    }

    private static int calcularDigitoCpf(String digits, int quantidade, int pesoInicial) {
        int soma = 0;
        for (int i = 0; i < quantidade; i++) {
            soma += (digits.charAt(i) - '0') * (pesoInicial - i);
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }

    private static int calcularDigitoCnpj(String digits, int[] pesos) {
        int soma = 0;
        for (int i = 0; i < pesos.length; i++) {
            soma += (digits.charAt(i) - '0') * pesos[i];
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }
}
