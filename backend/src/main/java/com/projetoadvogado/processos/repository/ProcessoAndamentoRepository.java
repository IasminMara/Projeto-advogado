package com.projetoadvogado.processos.repository;

import com.projetoadvogado.processos.domain.ProcessoAndamento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ProcessoAndamentoRepository extends JpaRepository<ProcessoAndamento, UUID> {
    List<ProcessoAndamento> findAllByProcessoIdOrderByDataAndamentoDesc(UUID processoId);
}
