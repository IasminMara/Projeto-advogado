package com.projetoadvogado;

import com.projetoadvogado.shared.exception.BusinessException;
import com.projetoadvogado.shared.validation.DocumentoBrValidator;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DocumentoBrValidatorTest {

    @Test
    void deveValidarCpfsECnpjsValidosERejeitarInvalidos() {
        String cpf = TestDocumentoHelper.gerarCpfValido();
        String cnpj = TestDocumentoHelper.gerarCnpjValido();

        assertThat(DocumentoBrValidator.isCpfValido(cpf)).isTrue();
        assertThat(DocumentoBrValidator.isCpfValido(
                cpf.substring(0, 3) + "." + cpf.substring(3, 6) + "." + cpf.substring(6, 9) + "-" + cpf.substring(9)))
                .isTrue();
        assertThat(DocumentoBrValidator.normalizarEValidarCpf(cpf)).isEqualTo(cpf);
        assertThat(DocumentoBrValidator.normalizarEValidarCpfOuCnpj(cpf)).isEqualTo(cpf);

        assertThat(DocumentoBrValidator.isCnpjValido(cnpj)).isTrue();
        assertThat(DocumentoBrValidator.normalizarEValidarCnpj(cnpj)).isEqualTo(cnpj);
        assertThat(DocumentoBrValidator.normalizarEValidarCpfOuCnpj(cnpj)).isEqualTo(cnpj);

        // Sequencias repetidas e digito verificador adulterado devem ser rejeitados
        assertThat(DocumentoBrValidator.isCpfValido("11111111111")).isFalse();
        assertThat(DocumentoBrValidator.isCpfValido("12345678900")).isFalse();
        assertThat(DocumentoBrValidator.isCpfValido(null)).isFalse();
        assertThat(DocumentoBrValidator.isCpfValido("123")).isFalse();

        assertThat(DocumentoBrValidator.isCnpjValido("00000000000000")).isFalse();
        assertThat(DocumentoBrValidator.isCnpjValido("11222333000100")).isFalse();
        assertThat(DocumentoBrValidator.isCnpjValido("")).isFalse();

        assertThatThrownBy(() -> DocumentoBrValidator.normalizarEValidarCpf("111.111.111-11"))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> DocumentoBrValidator.normalizarEValidarCnpj("11.222.333/0001-00"))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> DocumentoBrValidator.normalizarEValidarCpfOuCnpj("99999999999"))
                .isInstanceOf(BusinessException.class);
    }
}
