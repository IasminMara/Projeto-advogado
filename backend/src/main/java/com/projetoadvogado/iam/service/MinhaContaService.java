package com.projetoadvogado.iam.service;

import com.projetoadvogado.iam.domain.Notificacao;
import com.projetoadvogado.iam.domain.SessaoAcesso;
import com.projetoadvogado.iam.domain.Usuario;
import com.projetoadvogado.iam.dto.AuthDtos.ExcluirMinhaContaRequest;
import com.projetoadvogado.iam.repository.NotificacaoRepository;
import com.projetoadvogado.iam.repository.SessaoAcessoRepository;
import com.projetoadvogado.iam.repository.UsuarioRepository;
import com.projetoadvogado.shared.audit.AuditService;
import com.projetoadvogado.shared.exception.BusinessException;
import com.projetoadvogado.shared.exception.ResourceNotFoundException;
import com.projetoadvogado.shared.security.AuthenticatedUser;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Autoexclusao segura de conta (LGPD Art. 16 + requisitos Google Play Store / Apple App Store):
 * - Confirma senha atual
 * - Impede exclusao do unico Socio Administrador ativo do escritorio
 * - Executa soft delete + anonimizacao do e-mail de login + revogacao de todas as sessoes
 * - Preserva processos, contratos e auditoria do escritorio
 */
@Service
public class MinhaContaService {

    private static final String GRUPO_SOCIO_ADMIN = "Socio Administrador";

    private final UsuarioRepository usuarioRepository;
    private final SessaoAcessoRepository sessaoAcessoRepository;
    private final NotificacaoRepository notificacaoRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public MinhaContaService(
            UsuarioRepository usuarioRepository,
            SessaoAcessoRepository sessaoAcessoRepository,
            NotificacaoRepository notificacaoRepository,
            PasswordEncoder passwordEncoder,
            AuditService auditService
    ) {
        this.usuarioRepository = usuarioRepository;
        this.sessaoAcessoRepository = sessaoAcessoRepository;
        this.notificacaoRepository = notificacaoRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @Transactional
    public void excluirMinhaConta(ExcluirMinhaContaRequest request) {
        UUID usuarioId = AuthenticatedUser.currentUserId();
        Usuario usuario = usuarioRepository.findByIdAndExcluidoEmIsNull(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado nao encontrado."));

        if (!passwordEncoder.matches(request.senhaAtual(), usuario.getSenhaCriptografada())) {
            throw new BadCredentialsException("Senha atual incorreta.");
        }

        List<Usuario> todosUsuarios = usuarioRepository.findAllByExcluidoEmIsNullOrderByNomeAsc();
        if (!usuario.isClientePortal() && isSocioAdministrador(usuario)) {
            long adminsAtivos = todosUsuarios.stream()
                    .filter(u -> u.isAtivo() && !u.isClientePortal() && isSocioAdministrador(u))
                    .count();
            if (adminsAtivos <= 1) {
                throw new BusinessException(
                        "Nao e possivel excluir a conta do unico Socio Administrador ativo do escritorio. "
                                + "Promova outro administrador antes de continuar.");
            }
        }

        String emailOriginal = usuario.getEmail();
        String nomeOriginal = usuario.getNome();
        boolean eraClientePortal = usuario.isClientePortal();

        // Soft delete + anonimizacao LGPD do e-mail de login (mantendo UUID para integridade da auditoria)
        usuario.setAtivo(false);
        usuario.setEmail("excluido_" + usuario.getId() + "@anonimizado.local");
        usuario.marcarExcluido();
        usuarioRepository.save(usuario);

        // Revoga imediatamente todas as sessoes (refresh tokens) em todos os dispositivos
        List<SessaoAcesso> sessoesAtivas =
                sessaoAcessoRepository.findAllByUsuarioIdAndRevogadaFalseAndExcluidoEmIsNull(usuario.getId());
        for (SessaoAcesso sessao : sessoesAtivas) {
            sessao.setRevogada(true);
        }
        sessaoAcessoRepository.saveAll(sessoesAtivas);

        auditService.registrar(
                "USUARIO",
                usuario.getId(),
                "AUTOEXCLUSAO_LGPD",
                Map.of("emailOriginal", emailOriginal, "tipoAcesso", eraClientePortal ? "CLIENTE" : "EQUIPE"),
                Map.of(
                        "motivo", request.motivo() != null ? request.motivo().trim() : "",
                        "sessoesRevogadas", sessoesAtivas.size()
                )
        );

        if (eraClientePortal) {
            notificarAdminsSobreSaidaCliente(todosUsuarios, usuario.getClienteId(), nomeOriginal, emailOriginal);
        }
    }

    private void notificarAdminsSobreSaidaCliente(
            List<Usuario> todosUsuarios, UUID clienteId, String nomeCliente, String emailOriginal
    ) {
        List<Usuario> admins = todosUsuarios.stream()
                .filter(u -> u.isAtivo() && !u.isClientePortal() && isSocioAdministrador(u))
                .toList();
        for (Usuario admin : admins) {
            Notificacao n = new Notificacao();
            n.setUsuario(admin);
            n.setTipo(Notificacao.Tipo.SISTEMA);
            n.setTitulo("Cliente encerrou acesso ao Portal");
            n.setMensagem("O cliente " + nomeCliente + " (" + emailOriginal
                    + ") solicitou exclusao da propria conta de acesso ao Portal. "
                    + "Processos e contratos permanecem preservados conforme Art. 16 da LGPD.");
            n.setEntidadeReferencia("CLIENTE");
            n.setEntidadeId(clienteId);
            notificacaoRepository.save(n);
        }
    }

    private boolean isSocioAdministrador(Usuario usuario) {
        return usuario.getGrupos().stream()
                .anyMatch(g -> GRUPO_SOCIO_ADMIN.equalsIgnoreCase(g.getNome()));
    }
}
