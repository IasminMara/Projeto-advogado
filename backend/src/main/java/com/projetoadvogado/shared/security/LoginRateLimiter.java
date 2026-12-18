package com.projetoadvogado.shared.security;

import com.projetoadvogado.shared.audit.AuditoriaContexto;
import com.projetoadvogado.shared.exception.TooManyRequestsException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Protecao contra ataques de forca bruta no login (Rate Limiting por e-mail + IP).
 * Bloqueia temporariamente apos N tentativas falhas dentro da janela configurada (HTTP 429).
 */
@Component
public class LoginRateLimiter {

    private record JanelaTentativas(int falhas, Instant expiraEm) {
    }

    private final ConcurrentHashMap<String, JanelaTentativas> tentativas = new ConcurrentHashMap<>();
    private final int maxTentativas;
    private final long janelaMinutos;

    public LoginRateLimiter(
            @Value("${app.security.login-rate-limit.max-tentativas:5}") int maxTentativas,
            @Value("${app.security.login-rate-limit.janela-minutos:15}") long janelaMinutos
    ) {
        this.maxTentativas = maxTentativas;
        this.janelaMinutos = janelaMinutos;
    }

    public void verificarBloqueio(String email) {
        String chave = montarChave(email);
        JanelaTentativas atual = tentativas.get(chave);
        if (atual == null) {
            return;
        }
        if (atual.expiraEm().isBefore(Instant.now())) {
            tentativas.remove(chave);
            return;
        }
        if (atual.falhas() >= maxTentativas) {
            throw new TooManyRequestsException(
                    "Muitas tentativas de login invalidas. Aguarde " + janelaMinutos
                            + " minutos ou utilize a recuperacao de senha.");
        }
    }

    public void registrarFalha(String email) {
        String chave = montarChave(email);
        Instant agora = Instant.now();
        tentativas.compute(chave, (k, atual) -> {
            if (atual == null || atual.expiraEm().isBefore(agora)) {
                return new JanelaTentativas(1, agora.plus(janelaMinutos, ChronoUnit.MINUTES));
            }
            return new JanelaTentativas(atual.falhas() + 1, atual.expiraEm());
        });
    }

    public void limparFalhas(String email) {
        tentativas.remove(montarChave(email));
    }

    private String montarChave(String email) {
        String ip = AuditoriaContexto.ipAtual();
        String ipNormalizado = (ip != null && !ip.isBlank()) ? ip : "local";
        return email.trim().toLowerCase() + "|" + ipNormalizado;
    }
}
