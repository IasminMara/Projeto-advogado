package com.projetoadvogado.rh.service;

import com.projetoadvogado.rh.domain.TipoVinculo;
import com.projetoadvogado.rh.repository.TipoVinculoRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Cria os tipos de vinculo padrao para cada novo escritorio (tenant) cadastrado no SaaS.
 */
@Service
public class RhSeedService {

    private final TipoVinculoRepository tipoVinculoRepository;

    public RhSeedService(TipoVinculoRepository tipoVinculoRepository) {
        this.tipoVinculoRepository = tipoVinculoRepository;
    }

    public void seedDefaultTiposVinculo() {
        List<TipoVinculo> defaults = List.of(
                build("CLT", "Funcionario CLT", true, false),
                build("TERCEIRO_PJ", "Terceiro / Prestador PJ", false, true),
                build("SOCIO", "Socio do Escritorio", false, false),
                build("ADVOGADO_ASSOCIADO", "Advogado Associado", false, true),
                build("ESTAGIARIO", "Estagiario", false, false),
                build("CORRESPONDENTE", "Advogado Correspondente", false, true)
        );
        tipoVinculoRepository.saveAll(defaults);
    }

    private TipoVinculo build(String codigo, String nome, boolean clt, boolean exigeNf) {
        TipoVinculo tv = new TipoVinculo();
        tv.setCodigo(codigo);
        tv.setNome(nome);
        tv.setGeraFolhaClt(clt);
        tv.setExigeNf(exigeNf);
        tv.setAtivo(true);
        return tv;
    }
}
