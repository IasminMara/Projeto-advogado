package com.projetoadvogado.clientes.service;

import com.projetoadvogado.clientes.domain.Cliente;
import com.projetoadvogado.clientes.domain.ClienteContato;
import com.projetoadvogado.clientes.dto.ClienteDtos.*;
import com.projetoadvogado.clientes.repository.ClienteContatoRepository;
import com.projetoadvogado.clientes.repository.ClienteRepository;
import com.projetoadvogado.rh.domain.Funcionario;
import com.projetoadvogado.rh.repository.FuncionarioRepository;
import com.projetoadvogado.shared.exception.ConflictException;
import com.projetoadvogado.shared.exception.ResourceNotFoundException;
import com.projetoadvogado.shared.validation.DocumentoBrValidator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class ClienteService {

    private final ClienteRepository clienteRepository;
    private final ClienteContatoRepository contatoRepository;
    private final FuncionarioRepository funcionarioRepository;

    public ClienteService(
            ClienteRepository clienteRepository,
            ClienteContatoRepository contatoRepository,
            FuncionarioRepository funcionarioRepository
    ) {
        this.clienteRepository = clienteRepository;
        this.contatoRepository = contatoRepository;
        this.funcionarioRepository = funcionarioRepository;
    }

    @Transactional(readOnly = true)
    public List<ClienteResponse> listar(Cliente.Status status) {
        List<Cliente> clientes = status != null
                ? clienteRepository.findAllByStatusAndExcluidoEmIsNullOrderByNomeRazaoSocialAsc(status)
                : clienteRepository.findAllByExcluidoEmIsNullOrderByNomeRazaoSocialAsc();
        return clientes.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ClienteResponse buscarPorId(UUID id) {
        return toResponse(requireCliente(id));
    }

    @Transactional
    public ClienteResponse criar(ClienteRequest req) {
        String doc = validarDocumento(req.tipoPessoa(), req.cpfCnpj());
        if (clienteRepository.existsByCpfCnpjAndExcluidoEmIsNull(doc)) {
            throw new ConflictException("Ja existe um cliente cadastrado com este CPF/CNPJ no escritorio.");
        }
        Cliente c = new Cliente();
        applyFields(c, req, doc);
        return toResponse(clienteRepository.save(c));
    }

    @Transactional
    public ClienteResponse atualizar(UUID id, ClienteRequest req) {
        Cliente c = requireCliente(id);
        String doc = validarDocumento(req.tipoPessoa(), req.cpfCnpj());
        applyFields(c, req, doc);
        return toResponse(clienteRepository.save(c));
    }

    @Transactional
    public ClienteResponse alterarStatus(UUID id, Cliente.Status status) {
        Cliente c = requireCliente(id);
        c.setStatus(status);
        return toResponse(clienteRepository.save(c));
    }

    @Transactional
    public void remover(UUID id) {
        Cliente c = requireCliente(id);
        c.marcarExcluido();
        c.setStatus(Cliente.Status.INATIVO);
        clienteRepository.save(c);
    }

    // --- Contatos do Cliente (ex.: socio, financeiro, juridico de cliente PJ) ---

    @Transactional(readOnly = true)
    public List<ContatoResponse> listarContatos(UUID clienteId) {
        requireCliente(clienteId);
        return contatoRepository.findAllByClienteIdAndExcluidoEmIsNullOrderByPrincipalDescNomeAsc(clienteId)
                .stream().map(this::toContatoResponse).toList();
    }

    @Transactional
    public ContatoResponse adicionarContato(UUID clienteId, ContatoRequest req) {
        Cliente cliente = requireCliente(clienteId);
        ClienteContato ct = new ClienteContato();
        ct.setCliente(cliente);
        applyContatoFields(ct, req);
        return toContatoResponse(contatoRepository.save(ct));
    }

    @Transactional
    public ContatoResponse atualizarContato(UUID clienteId, UUID contatoId, ContatoRequest req) {
        requireCliente(clienteId);
        ClienteContato ct = contatoRepository.findByIdAndClienteIdAndExcluidoEmIsNull(contatoId, clienteId)
                .orElseThrow(() -> new ResourceNotFoundException("Contato do cliente nao encontrado."));
        applyContatoFields(ct, req);
        return toContatoResponse(contatoRepository.save(ct));
    }

    @Transactional
    public void removerContato(UUID clienteId, UUID contatoId) {
        requireCliente(clienteId);
        ClienteContato ct = contatoRepository.findByIdAndClienteIdAndExcluidoEmIsNull(contatoId, clienteId)
                .orElseThrow(() -> new ResourceNotFoundException("Contato do cliente nao encontrado."));
        ct.marcarExcluido();
        contatoRepository.save(ct);
    }

    private Cliente requireCliente(UUID id) {
        return clienteRepository.findByIdAndExcluidoEmIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente nao encontrado."));
    }

    private String validarDocumento(Cliente.TipoPessoa tipo, String raw) {
        return tipo == Cliente.TipoPessoa.PF
                ? DocumentoBrValidator.normalizarEValidarCpf(raw)
                : DocumentoBrValidator.normalizarEValidarCnpj(raw);
    }

    private void applyFields(Cliente c, ClienteRequest req, String normalizedDoc) {
        Funcionario resp = req.responsavelId() != null
                ? funcionarioRepository.findByIdAndExcluidoEmIsNull(req.responsavelId())
                .orElseThrow(() -> new ResourceNotFoundException("Funcionario responsavel nao encontrado."))
                : null;

        c.setTipoPessoa(req.tipoPessoa());
        c.setNomeRazaoSocial(req.nomeRazaoSocial().trim());
        c.setNomeFantasia(req.nomeFantasia());
        c.setCpfCnpj(normalizedDoc);
        c.setRgIe(req.rgIe());
        c.setEmail(req.email());
        c.setTelefone(req.telefone());
        c.setEndereco(req.endereco());
        c.setResponsavel(resp);
        c.setStatus(req.status() != null ? req.status() : Cliente.Status.ATIVO);
        c.setObservacoes(req.observacoes());
    }

    private void applyContatoFields(ClienteContato ct, ContatoRequest req) {
        ct.setNome(req.nome().trim());
        ct.setCargoFuncao(req.cargoFuncao() != null ? req.cargoFuncao() : ClienteContato.CargoFuncao.OUTRO);
        ct.setEmail(req.email());
        ct.setTelefone(req.telefone());
        ct.setWhatsapp(req.whatsapp());
        ct.setPrincipal(Boolean.TRUE.equals(req.principal()));
    }

    private ClienteResponse toResponse(Cliente c) {
        return new ClienteResponse(
                c.getId(),
                c.getTipoPessoa(),
                c.getNomeRazaoSocial(),
                c.getNomeFantasia(),
                c.getCpfCnpj(),
                c.getRgIe(),
                c.getEmail(),
                c.getTelefone(),
                c.getEndereco(),
                c.getResponsavel() != null ? c.getResponsavel().getId() : null,
                c.getResponsavel() != null ? c.getResponsavel().getNomeCompleto() : null,
                c.getStatus(),
                c.getObservacoes()
        );
    }

    private ContatoResponse toContatoResponse(ClienteContato ct) {
        return new ContatoResponse(
                ct.getId(),
                ct.getCliente().getId(),
                ct.getNome(),
                ct.getCargoFuncao(),
                ct.getEmail(),
                ct.getTelefone(),
                ct.getWhatsapp(),
                ct.isPrincipal()
        );
    }
}
