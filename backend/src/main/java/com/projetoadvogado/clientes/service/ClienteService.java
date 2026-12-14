package com.projetoadvogado.clientes.service;

import com.projetoadvogado.clientes.domain.Cliente;
import com.projetoadvogado.clientes.dto.ClienteDtos.ClienteRequest;
import com.projetoadvogado.clientes.dto.ClienteDtos.ClienteResponse;
import com.projetoadvogado.clientes.repository.ClienteRepository;
import com.projetoadvogado.rh.domain.Funcionario;
import com.projetoadvogado.rh.repository.FuncionarioRepository;
import com.projetoadvogado.shared.exception.ConflictException;
import com.projetoadvogado.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class ClienteService {

    private final ClienteRepository clienteRepository;
    private final FuncionarioRepository funcionarioRepository;

    public ClienteService(ClienteRepository clienteRepository, FuncionarioRepository funcionarioRepository) {
        this.clienteRepository = clienteRepository;
        this.funcionarioRepository = funcionarioRepository;
    }

    @Transactional(readOnly = true)
    public List<ClienteResponse> listar(Cliente.Status status) {
        List<Cliente> lista = status != null
                ? clienteRepository.findAllByStatusAndDeletedAtIsNullOrderByNomeRazaoSocialAsc(status)
                : clienteRepository.findAllByDeletedAtIsNullOrderByNomeRazaoSocialAsc();
        return lista.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ClienteResponse buscarPorId(UUID id) {
        Cliente c = clienteRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente nao encontrado."));
        return toResponse(c);
    }

    @Transactional
    public ClienteResponse criar(ClienteRequest req) {
        String doc = req.cpfCnpj().replaceAll("\\D", "");
        if (clienteRepository.existsByCpfCnpjAndDeletedAtIsNull(doc)) {
            throw new ConflictException("Ja existe um cliente cadastrado com este CPF/CNPJ no escritorio.");
        }
        Cliente c = new Cliente();
        applyFields(c, req, doc);
        return toResponse(clienteRepository.save(c));
    }

    @Transactional
    public ClienteResponse atualizar(UUID id, ClienteRequest req) {
        Cliente c = clienteRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente nao encontrado."));
        String doc = req.cpfCnpj().replaceAll("\\D", "");
        applyFields(c, req, doc);
        return toResponse(clienteRepository.save(c));
    }

    @Transactional
    public ClienteResponse alterarStatus(UUID id, Cliente.Status status) {
        Cliente c = clienteRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente nao encontrado."));
        c.setStatus(status);
        return toResponse(clienteRepository.save(c));
    }

    @Transactional
    public void remover(UUID id) {
        Cliente c = clienteRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente nao encontrado."));
        c.setDeletedAt(Instant.now());
        c.setStatus(Cliente.Status.INATIVO);
        clienteRepository.save(c);
    }

    private void applyFields(Cliente c, ClienteRequest req, String normalizedDoc) {
        Funcionario resp = req.responsavelId() != null
                ? funcionarioRepository.findByIdAndDeletedAtIsNull(req.responsavelId())
                .orElseThrow(() -> new ResourceNotFoundException("Funcionario responsavel nao encontrado."))
                : null;

        c.setTipoPessoa(req.tipoPessoa());
        c.setNomeRazaoSocial(req.nomeRazaoSocial().trim());
        c.setNomeFantasia(req.nomeFantasia());
        c.setCpfCnpj(normalizedDoc);
        c.setEmail(req.email());
        c.setTelefone(req.telefone());
        c.setEndereco(req.endereco());
        c.setResponsavel(resp);
        c.setStatus(req.status() != null ? req.status() : Cliente.Status.ATIVO);
        c.setObservacoes(req.observacoes());
    }

    private ClienteResponse toResponse(Cliente c) {
        return new ClienteResponse(
                c.getId(),
                c.getTipoPessoa(),
                c.getNomeRazaoSocial(),
                c.getNomeFantasia(),
                c.getCpfCnpj(),
                c.getEmail(),
                c.getTelefone(),
                c.getEndereco(),
                c.getResponsavel() != null ? c.getResponsavel().getId() : null,
                c.getResponsavel() != null ? c.getResponsavel().getNomeCompleto() : null,
                c.getStatus(),
                c.getObservacoes()
        );
    }
}
