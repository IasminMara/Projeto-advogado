package com.projetoadvogado.shared.email;

/**
 * Contrato de envio de e-mails transacionais (SOLID).
 * Em dev/CI utiliza NotificadorEmailLog; em producao pode ser trocado por SMTP / Resend / SendGrid.
 */
public interface NotificadorEmail {
    void enviarCodigoRecuperacaoSenha(String destinatarioEmail, String nomeUsuario, String codigoRecuperacao);
}
