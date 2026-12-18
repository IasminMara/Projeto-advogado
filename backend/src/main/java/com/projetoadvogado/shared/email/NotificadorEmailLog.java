package com.projetoadvogado.shared.email;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

@Service
@Primary
public class NotificadorEmailLog implements NotificadorEmail {

    private static final Logger log = LoggerFactory.getLogger(NotificadorEmailLog.class);

    @Override
    public void enviarCodigoRecuperacaoSenha(String destinatarioEmail, String nomeUsuario, String codigoRecuperacao) {
        log.info("[EMAIL-DEV] Recuperacao de senha solicitada para {} ({}). Codigo valido por 30 minutos: {}",
                nomeUsuario, destinatarioEmail, codigoRecuperacao);
    }
}
