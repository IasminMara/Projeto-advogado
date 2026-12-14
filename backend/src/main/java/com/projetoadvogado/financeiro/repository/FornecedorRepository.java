package com.projetoadvogado.financeiro.repository;

import com.projetoadvogado.financeiro.domain.Fornecedor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FornecedorRepository extends JpaRepository<Fornecedor, UUID> {
    List<Fornecedor> findAllByDeletedAtIsNullOrderByRazaoSocialAsc();
    Optional<Fornecedor> findByIdAndDeletedAtIsNull(UUID id);
    boolean existsByCpfCnpjAndDeletedAtIsNull(String cpfCnpj);
}
