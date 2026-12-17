package com.projetoadvogado.processos.repository;

import com.projetoadvogado.processos.domain.ProcessoDocumento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProcessoDocumentoRepository extends JpaRepository<ProcessoDocumento, UUID> {
    List<ProcessoDocumento> findAllByProcessoIdAndExcluidoEmIsNullOrderByCriadoEmDesc(UUID processoId);
    Optional<ProcessoDocumento> findByIdAndProcessoIdAndExcluidoEmIsNull(UUID id, UUID processoId);
    List<ProcessoDocumento> findAllByProcessoIdAndVisivelClienteTrueAndExcluidoEmIsNullOrderByCriadoEmDesc(UUID processoId);
    Optional<ProcessoDocumento> findByIdAndProcessoIdAndVisivelClienteTrueAndExcluidoEmIsNull(UUID id, UUID processoId);
}
