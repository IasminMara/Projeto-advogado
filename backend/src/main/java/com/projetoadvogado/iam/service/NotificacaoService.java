package com.projetoadvogado.iam.service;

import com.projetoadvogado.iam.domain.Notificacao;
import com.projetoadvogado.iam.domain.Usuario;
import com.projetoadvogado.iam.dto.NotificacaoDtos.NotificacaoRequest;
import com.projetoadvogado.iam.dto.NotificacaoDtos.NotificacaoResponse;
import com.projetoadvogado.iam.repository.NotificacaoRepository;
import com.projetoadvogado.iam.repository.UsuarioRepository;
import com.projetoadvogado.shared.exception.ResourceNotFoundException;
import com.projetoadvogado.shared.security.AuthenticatedUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class NotificacaoService {

    private final NotificacaoRepository notificacaoRepository;
    private final UsuarioRepository usuarioRepository;

    public NotificacaoService(NotificacaoRepository notificacaoRepository, UsuarioRepository usuarioRepository) {
        this.notificacaoRepository = notificacaoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public List<NotificacaoResponse> listarMinhas(boolean apenasNaoLidas) {
        UUID usuarioId = AuthenticatedUser.currentUserId();
        List<Notificacao> lista = apenasNaoLidas
                ? notificacaoRepository.findAllByUsuarioIdAndLidaFalseAndExcluidoEmIsNullOrderByCriadoEmDesc(usuarioId)
                : notificacaoRepository.findAllByUsuarioIdAndExcluidoEmIsNullOrderByCriadoEmDesc(usuarioId);
        return lista.stream().map(this::toResponse).toList();
    }

    @Transactional
    public NotificacaoResponse criar(NotificacaoRequest req) {
        UUID destinoId = req.usuarioId() != null ? req.usuarioId() : AuthenticatedUser.currentUserId();
        Usuario destino = usuarioRepository.findByIdAndExcluidoEmIsNull(destinoId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario destinatario nao encontrado."));

        Notificacao n = new Notificacao();
        n.setUsuario(destino);
        n.setTipo(req.tipo());
        n.setTitulo(req.titulo().trim());
        n.setMensagem(req.mensagem().trim());
        n.setEntidadeReferencia(req.entidadeReferencia());
        n.setEntidadeId(req.entidadeId());
        return toResponse(notificacaoRepository.save(n));
    }

    @Transactional
    public NotificacaoResponse marcarComoLida(UUID id) {
        UUID usuarioId = AuthenticatedUser.currentUserId();
        Notificacao n = notificacaoRepository.findByIdAndUsuarioIdAndExcluidoEmIsNull(id, usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Notificacao nao encontrada."));
        if (!n.isLida()) {
            n.setLida(true);
            n.setLidaEm(Instant.now());
            n = notificacaoRepository.save(n);
        }
        return toResponse(n);
    }

    @Transactional
    public int marcarTodasComoLidas() {
        UUID usuarioId = AuthenticatedUser.currentUserId();
        List<Notificacao> naoLidas = notificacaoRepository
                .findAllByUsuarioIdAndLidaFalseAndExcluidoEmIsNullOrderByCriadoEmDesc(usuarioId);
        Instant agora = Instant.now();
        for (Notificacao n : naoLidas) {
            n.setLida(true);
            n.setLidaEm(agora);
        }
        notificacaoRepository.saveAll(naoLidas);
        return naoLidas.size();
    }

    @Transactional
    public void remover(UUID id) {
        UUID usuarioId = AuthenticatedUser.currentUserId();
        Notificacao n = notificacaoRepository.findByIdAndUsuarioIdAndExcluidoEmIsNull(id, usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Notificacao nao encontrada."));
        n.marcarExcluido();
        notificacaoRepository.save(n);
    }

    private NotificacaoResponse toResponse(Notificacao n) {
        return new NotificacaoResponse(
                n.getId(),
                n.getUsuario().getId(),
                n.getTipo(),
                n.getTitulo(),
                n.getMensagem(),
                n.getEntidadeReferencia(),
                n.getEntidadeId(),
                n.isLida(),
                n.getLidaEm(),
                n.getCriadoEm()
        );
    }
}
