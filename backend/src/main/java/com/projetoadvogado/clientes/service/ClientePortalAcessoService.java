package com.projetoadvogado.clientes.service;

import com.projetoadvogado.clientes.domain.Cliente;
import com.projetoadvogado.clientes.dto.ClienteDtos.AcessoPortalResponse;
import com.projetoadvogado.clientes.dto.ClienteDtos.LiberarAcessoPortalRequest;
import com.projetoadvogado.clientes.repository.ClienteRepository;
import com.projetoadvogado.iam.domain.Grupo;
import com.projetoadvogado.iam.domain.Permissao;
import com.projetoadvogado.iam.domain.Usuario;
import com.projetoadvogado.iam.repository.GrupoRepository;
import com.projetoadvogado.iam.repository.PermissaoRepository;
import com.projetoadvogado.iam.repository.UsuarioRepository;
import com.projetoadvogado.shared.audit.AuditService;
import com.projetoadvogado.shared.exception.BusinessException;
import com.projetoadvogado.shared.exception.ConflictException;
import com.projetoadvogado.shared.exception.ResourceNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Gerencia o ciclo de vida do acesso do cliente ao Portal do Cliente
 * (liberacao, reativacao/redefinicao de senha e revogacao).
 */
@Service
public class ClientePortalAcessoService {

    public static final String GRUPO_CLIENTE_PORTAL = "Cliente Portal";
    public static final String PERMISSAO_PORTAL_LER = "PORTAL_CLIENTE:LER";

    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final GrupoRepository grupoRepository;
    private final PermissaoRepository permissaoRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public ClientePortalAcessoService(
            ClienteRepository clienteRepository,
            UsuarioRepository usuarioRepository,
            GrupoRepository grupoRepository,
            PermissaoRepository permissaoRepository,
            PasswordEncoder passwordEncoder,
            AuditService auditService
    ) {
        this.clienteRepository = clienteRepository;
        this.usuarioRepository = usuarioRepository;
        this.grupoRepository = grupoRepository;
        this.permissaoRepository = permissaoRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public AcessoPortalResponse consultarAcesso(UUID clienteId) {
        requireCliente(clienteId);
        Usuario u = usuarioRepository.findByClienteIdAndExcluidoEmIsNull(clienteId)
                .orElseThrow(() -> new ResourceNotFoundException("Este cliente ainda nao possui acesso ao Portal."));
        return toResponse(u);
    }

    @Transactional
    public AcessoPortalResponse liberarOuAtualizarAcesso(UUID clienteId, LiberarAcessoPortalRequest req) {
        Cliente cliente = requireCliente(clienteId);
        String emailResolvido = resolverEmail(req.email(), cliente.getEmail());
        Grupo grupoPortal = obterOuCriarGrupoClientePortal();

        Optional<Usuario> existenteOpt = usuarioRepository.findByClienteIdAndExcluidoEmIsNull(clienteId);
        Usuario usuario;
        if (existenteOpt.isPresent()) {
            usuario = existenteOpt.get();
            if (!usuario.getEmail().equalsIgnoreCase(emailResolvido)
                    && usuarioRepository.existsByEmailIgnoreCaseAndExcluidoEmIsNull(emailResolvido)) {
                throw new ConflictException("Ja existe outro usuario cadastrado com este e-mail.");
            }
        } else {
            if (usuarioRepository.existsByEmailIgnoreCaseAndExcluidoEmIsNull(emailResolvido)) {
                throw new ConflictException("Ja existe um usuario cadastrado com este e-mail neste escritorio.");
            }
            usuario = new Usuario();
            usuario.setClienteId(cliente.getId());
        }

        usuario.setNome(cliente.getNomeRazaoSocial());
        usuario.setEmail(emailResolvido);
        usuario.setSenhaCriptografada(passwordEncoder.encode(req.senhaInicial()));
        usuario.setAtivo(true);
        usuario.setGrupos(Set.of(grupoPortal));
        Usuario salvo = usuarioRepository.saveAndFlush(usuario);

        auditService.registrar(
                "CLIENTE_PORTAL",
                cliente.getId(),
                "LIBERAR_ACESSO",
                null,
                Map.of("usuarioId", salvo.getId().toString(), "email", salvo.getEmail())
        );

        return toResponse(salvo);
    }

    @Transactional
    public void revogarAcesso(UUID clienteId) {
        requireCliente(clienteId);
        Usuario usuario = usuarioRepository.findByClienteIdAndExcluidoEmIsNull(clienteId)
                .orElseThrow(() -> new ResourceNotFoundException("Este cliente nao possui acesso ao Portal."));
        usuario.setAtivo(false);
        usuarioRepository.save(usuario);

        auditService.registrar(
                "CLIENTE_PORTAL",
                clienteId,
                "REVOGAR_ACESSO",
                null,
                Map.of("usuarioId", usuario.getId().toString(), "email", usuario.getEmail())
        );
    }

    private Cliente requireCliente(UUID clienteId) {
        return clienteRepository.findByIdAndExcluidoEmIsNull(clienteId)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente nao encontrado neste escritorio."));
    }

    private String resolverEmail(String emailReq, String emailCliente) {
        String escolhido = (emailReq != null && !emailReq.isBlank()) ? emailReq : emailCliente;
        if (escolhido == null || escolhido.isBlank()) {
            throw new BusinessException("Informe um e-mail para liberar o acesso do cliente ao Portal.");
        }
        return escolhido.trim().toLowerCase();
    }

    private Grupo obterOuCriarGrupoClientePortal() {
        return grupoRepository.findByNomeIgnoreCaseAndExcluidoEmIsNull(GRUPO_CLIENTE_PORTAL)
                .orElseGet(() -> {
                    Permissao perm = permissaoRepository.findByCodigo(PERMISSAO_PORTAL_LER)
                            .orElseThrow(() -> new IllegalStateException("Permissao PORTAL_CLIENTE:LER ausente."));
                    Grupo g = new Grupo();
                    g.setNome(GRUPO_CLIENTE_PORTAL);
                    g.setDescricao("Acesso do cliente aos proprios processos e contratos");
                    g.setSistemaPadrao(true);
                    g.setAtivo(true);
                    g.setPermissoes(Set.of(perm));
                    return grupoRepository.save(g);
                });
    }

    private AcessoPortalResponse toResponse(Usuario u) {
        return new AcessoPortalResponse(u.getId(), u.getClienteId(), u.getNome(), u.getEmail(), u.isAtivo());
    }
}
