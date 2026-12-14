package com.projetoadvogado.processos.repository;

import com.projetoadvogado.processos.domain.ProcessoParte;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ProcessoParteRepository extends JpaRepository<ProcessoParte, UUID> {

    @EntityGraph(attributePaths = "cliente")
    List<ProcessoParte> findAllByProcessoIdOrderByPrincipalDescNomeAsc(UUID processoId);
}
