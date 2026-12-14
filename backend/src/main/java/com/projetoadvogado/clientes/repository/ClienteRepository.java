package com.projetoadvogado.clientes.repository;

import com.projetoadvogado.clientes.domain.Cliente;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ClienteRepository extends JpaRepository<Cliente, UUID> {

    @EntityGraph(attributePaths = "responsavel")
    List<Cliente> findAllByDeletedAtIsNullOrderByNomeRazaoSocialAsc();

    @EntityGraph(attributePaths = "responsavel")
    List<Cliente> findAllByStatusAndDeletedAtIsNullOrderByNomeRazaoSocialAsc(Cliente.Status status);

    @EntityGraph(attributePaths = "responsavel")
    Optional<Cliente> findByIdAndDeletedAtIsNull(UUID id);

    boolean existsByCpfCnpjAndDeletedAtIsNull(String cpfCnpj);
}
