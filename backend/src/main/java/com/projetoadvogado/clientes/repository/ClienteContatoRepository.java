package com.projetoadvogado.clientes.repository;

import com.projetoadvogado.clientes.domain.ClienteContato;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ClienteContatoRepository extends JpaRepository<ClienteContato, UUID> {
    List<ClienteContato> findAllByClienteIdAndExcluidoEmIsNullOrderByPrincipalDescNomeAsc(UUID clienteId);
    Optional<ClienteContato> findByIdAndClienteIdAndExcluidoEmIsNull(UUID id, UUID clienteId);
}
