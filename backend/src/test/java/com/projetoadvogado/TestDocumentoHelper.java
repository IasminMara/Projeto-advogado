package com.projetoadvogado;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Gera CPFs e CNPJs unicos e matematicamente validos (Modulo 11) para os testes de integracao.
 */
final class TestDocumentoHelper {

    private static final int[] PESOS_CNPJ_1 = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
    private static final int[] PESOS_CNPJ_2 = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};

    private TestDocumentoHelper() {
    }

    static String gerarCpfValido() {
        int[] d = new int[11];
        for (int i = 0; i < 9; i++) {
            d[i] = ThreadLocalRandom.current().nextInt(10);
        }
        // Garante que nao sejam todos iguais
        if (d[0] == d[1] && d[1] == d[2]) {
            d[2] = (d[2] + 1) % 10;
        }
        int s1 = 0;
        for (int i = 0; i < 9; i++) s1 += d[i] * (10 - i);
        int r1 = s1 % 11;
        d[9] = r1 < 2 ? 0 : 11 - r1;

        int s2 = 0;
        for (int i = 0; i < 10; i++) s2 += d[i] * (11 - i);
        int r2 = s2 % 11;
        d[10] = r2 < 2 ? 0 : 11 - r2;

        StringBuilder sb = new StringBuilder(11);
        for (int x : d) sb.append(x);
        return sb.toString();
    }

    static String gerarCnpjValido() {
        int[] d = new int[14];
        for (int i = 0; i < 8; i++) {
            d[i] = ThreadLocalRandom.current().nextInt(10);
        }
        d[8] = 0; d[9] = 0; d[10] = 0; d[11] = 1;
        if (d[0] == d[1] && d[1] == d[2]) {
            d[2] = (d[2] + 1) % 10;
        }
        int s1 = 0;
        for (int i = 0; i < 12; i++) s1 += d[i] * PESOS_CNPJ_1[i];
        int r1 = s1 % 11;
        d[12] = r1 < 2 ? 0 : 11 - r1;

        int s2 = 0;
        for (int i = 0; i < 13; i++) s2 += d[i] * PESOS_CNPJ_2[i];
        int r2 = s2 % 11;
        d[13] = r2 < 2 ? 0 : 11 - r2;

        StringBuilder sb = new StringBuilder(14);
        for (int x : d) sb.append(x);
        return sb.toString();
    }
}
