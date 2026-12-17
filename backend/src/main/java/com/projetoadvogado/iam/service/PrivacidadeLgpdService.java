package com.projetoadvogado.iam.service;

import com.projetoadvogado.clientes.repository.ClienteRepository;
import com.projetoadvogado.contratos.repository.ContratoRepository;
import com.projetoadvogado.iam.domain.Escritorio;
import com.projetoadvogado.iam.domain.Grupo;
import com.projetoadvogado.iam.domain.SessaoAcesso;
import com.projetoadvogado.iam.domain.Usuario;
import com.projetoadvogado.iam.dto.AuthDtos.EncerrarEscritorioRequest;
import com.projetoadvogado.iam.repository.EscritorioRepository;
import com.projetoadvogado.iam.repository.NotificacaoRepository;
import com.projetoadvogado.iam.repository.SessaoAcessoRepository;
import com.projetoadvogado.iam.repository.UsuarioRepository;
import com.projetoadvogado.processos.repository.ProcessoRepository;
import com.projetoadvogado.shared.audit.AuditService;
import com.projetoadvogado.shared.exception.BusinessException;
import com.projetoadvogado.shared.exception.ResourceNotFoundException;
import com.projetoadvogado.shared.security.AuthenticatedUser;
import com.projetoadvogado.shared.storage.RespostaArquivoUtil.ArquivoDownload;
import com.projetoadvogado.shared.tenancy.TenantContext;
import com.projetoadvogado.shared.validation.DocumentoBrValidator;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Servico de privacidade e governanca LGPD (Lei 13.709/2018):
 * - Art. 18, V: Portabilidade de dados pessoais em formato estruturado (JSON)
 * - Encerramento seguro do escritorio inteiro pelo Socio Administrador (senha + CNPJ)
 */
@Service
public class PrivacidadeLgpdService {

    private static final String GRUPO_SOCIO_ADMIN = "Socio Administrador";

    private final EscritorioRepository escritorioRepository;
    private final UsuarioRepository usuarioRepository;
    private final SessaoAcessoRepository sessaoAcessoRepository;
    private final NotificacaoRepository notificacaoRepository;
    private final ClienteRepository clienteRepository;
    private final ProcessoRepository processoRepository;
    private final ContratoRepository contratoRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public PrivacidadeLgpdService(
            EscritorioRepository escritorioRepository,
            UsuarioRepository usuarioRepository,
            SessaoAcessoRepository sessaoAcessoRepository,
            NotificacaoRepository notificacaoRepository,
            ClienteRepository clienteRepository,
            ProcessoRepository processoRepository,
            ContratoRepository contratoRepository,
            PasswordEncoder passwordEncoder,
            AuditService auditService,
            ObjectMapper objectMapper
    ) {
        this.escritorioRepository = escritorioRepository;
        this.usuarioRepository = usuarioRepository;
        this.sessaoAcessoRepository = sessaoAcessoRepository;
        this.notificacaoRepository = notificacaoRepository;
        this.clienteRepository = clienteRepository;
        this.processoRepository = processoRepository;
        this.contratoRepository = contratoRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public ArquivoDownload exportarMeusDados() {
        UUID usuarioId = AuthenticatedUser.currentUserId();
        UUID tenantId = TenantContext.requireCurrentTenant();

        Usuario usuario = usuarioRepository.findByIdAndExcluidoEmIsNull(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado nao encontrado."));
        Escritorio escritorio = escritorioRepository.findById(tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Escritorio nao encontrado."));

        Map<String, Object> pacote = new LinkedHashMap<>();
        pacote.put("geradoEmUtc", Instant.now().toString());
        pacote.put("baseLegal", "LGPD Lei 13.709/2018 - Art. 18, V (Direito de Portabilidade)");

        Map<String, Object> dadosUsuario = new LinkedHashMap<>();
        dadosUsuario.put("id", usuario.getId());
        dadosUsuario.put("nome", usuario.getNome());
        dadosUsuario.put("email", usuario.getEmail());
        dadosUsuario.put("tipoAcesso", usuario.isClientePortal() ? "CLIENTE" : "EQUIPE");
        dadosUsuario.put("ativo", usuario.isAtivo());
        dadosUsuario.put("ultimoAcesso", usuario.getUltimoAcesso());
        dadosUsuario.put("criadoEm", usuario.getCriadoEm());
        dadosUsuario.put("grupos", usuario.getGrupos().stream().map(Grupo::getNome).sorted().toList());
        pacote.put("usuario", dadosUsuario);

        pacote.put("escritorio", Map.of(
                "razaoSocial", escritorio.getRazaoSocial(),
                "nomeFantasia", escritorio.getNomeFantasia() != null ? escritorio.getNomeFantasia() : "",
                "cnpj", escritorio.getCnpj()
        ));

        if (usuario.isClientePortal()) {
            UUID clienteId = usuario.getClienteId();
            clienteRepository.findByIdAndExcluidoEmIsNull(clienteId).ifPresent(c -> {
                Map<String, Object> cliMap = new LinkedHashMap<>();
                cliMap.put("id", c.getId());
                cliMap.put("nomeRazaoSocial", c.getNomeRazaoSocial());
                cliMap.put("cpfCnpj", c.getCpfCnpj());
                cliMap.put("email", c.getEmail());
                cliMap.put("telefone", c.getTelefone());
                cliMap.put("rgIe", c.getRgIe());
                pacote.put("dadosCliente", cliMap);
            });

            List<Map<String, Object>> processos = processoRepository
                    .findAllByClienteIdAndExcluidoEmIsNullOrderByCriadoEmDesc(clienteId)
                    .stream()
                    .map(p -> Map.<String, Object>of(
                            "numeroCnj", p.getNumeroCnj(),
                            "titulo", p.getTitulo(),
                            "areaDireito", p.getAreaDireito().name(),
                            "status", p.getStatus().name()
                    ))
                    .toList();
            pacote.put("meusProcessos", processos);

            List<Map<String, Object>> contratos = contratoRepository
                    .findAllByClienteIdAndExcluidoEmIsNullOrderByDataInicioDesc(clienteId)
                    .stream()
                    .map(ct -> Map.<String, Object>of(
                            "numeroContrato", ct.getNumeroContrato(),
                            "titulo", ct.getTitulo(),
                            "valorTotal", ct.getValorTotal(),
                            "status", ct.getStatus().name()
                    ))
                    .toList();
            pacote.put("meusContratos", contratos);
        } else {
            List<Map<String, Object>> notificacoes = notificacaoRepository
                    .findAllByUsuarioIdAndExcluidoEmIsNullOrderByCriadoEmDesc(usuarioId)
                    .stream()
                    .map(n -> Map.<String, Object>of(
                            "tipo", n.getTipo().name(),
                            "titulo", n.getTitulo(),
                            "mensagem", n.getMensagem(),
                            "lida", n.isLida()
                    ))
                    .toList();
            pacote.put("minhasNotificacoes", notificacoes);
        }

        auditService.registrar(
                "USUARIO",
                usuario.getId(),
                "EXPORTACAO_DADOS_LGPD",
                null,
                Map.of("tipoAcesso", usuario.isClientePortal() ? "CLIENTE" : "EQUIPE")
        );

        byte[] bytes = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(pacote);
        return new ArquivoDownload("meus-dados-lgpd.json", "application/json", bytes);
    }

    @Transactional
    public void encerrarEscritorio(EncerrarEscritorioRequest request) {
        UUID usuarioId = AuthenticatedUser.currentUserId();
        UUID tenantId = TenantContext.requireCurrentTenant();

        Usuario usuario = usuarioRepository.findByIdAndExcluidoEmIsNull(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado nao encontrado."));

        boolean isAdmin = !usuario.isClientePortal() && usuario.getGrupos().stream()
                .anyMatch(g -> GRUPO_SOCIO_ADMIN.equalsIgnoreCase(g.getNome()));
        if (!isAdmin) {
            throw new AccessDeniedException("Apenas um Socio Administrador pode encerrar o escritorio.");
        }

        if (!passwordEncoder.matches(request.senhaAtual(), usuario.getSenhaCriptografada())) {
            throw new BadCredentialsException("Senha atual incorreta.");
        }

        Escritorio escritorio = escritorioRepository.findById(tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Escritorio nao encontrado."));

        String cnpjInformado = DocumentoBrValidator.normalizarEValidarCnpj(request.cnpjConfirmacao());
        if (!escritorio.getCnpj().equals(cnpjInformado)) {
            throw new BusinessException("O CNPJ informado nao confere com o CNPJ do escritorio.");
        }

        // 1. Inativa e marca exclusao logica do escritorio (preservando retencao legal Art. 16 LGPD)
        escritorio.setStatus("INATIVO");
        escritorio.marcarExcluido();
        escritorioRepository.save(escritorio);

        // 2. Desativa todos os usuarios do escritorio (equipe + clientes do portal)
        List<Usuario> usuarios = usuarioRepository.findAllByExcluidoEmIsNullOrderByNomeAsc();
        for (Usuario u : usuarios) {
            u.setAtivo(false);
        }
        usuarioRepository.saveAll(usuarios);

        // 3. Revoga todas as sessoes (refresh tokens) ativas do escritorio
        List<SessaoAcesso> sessoes = sessaoAcessoRepository.findAllByRevogadaFalseAndExcluidoEmIsNull();
        for (SessaoAcesso s : sessoes) {
            s.setRevogada(true);
        }
        sessaoAcessoRepository.saveAll(sessoes);

        auditService.registrar(
                "ESCRITORIO",
                escritorio.getId(),
                "ENCERRAMENTO_ESCRITORIO_LGPD",
                Map.of("razaoSocial", escritorio.getRazaoSocial(), "cnpj", escritorio.getCnpj()),
                Map.of(
                        "motivo", request.motivo() != null ? request.motivo().trim() : "",
                        "usuariosDesativados", usuarios.size(),
                        "sessoesRevogadas", sessoes.size()
                )
        );
    }
}
