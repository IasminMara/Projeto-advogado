package com.projetoadvogado.rh.service;

import com.projetoadvogado.rh.domain.Cargo;
import com.projetoadvogado.rh.domain.Departamento;
import com.projetoadvogado.rh.domain.TipoVinculo;
import com.projetoadvogado.rh.dto.RhDtos.*;
import com.projetoadvogado.rh.repository.CargoRepository;
import com.projetoadvogado.rh.repository.DepartamentoRepository;
import com.projetoadvogado.rh.repository.TipoVinculoRepository;
import com.projetoadvogado.shared.exception.ConflictException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class EstruturaRhService {

    private final TipoVinculoRepository tipoVinculoRepository;
    private final DepartamentoRepository departamentoRepository;
    private final CargoRepository cargoRepository;

    public EstruturaRhService(
            TipoVinculoRepository tipoVinculoRepository,
            DepartamentoRepository departamentoRepository,
            CargoRepository cargoRepository
    ) {
        this.tipoVinculoRepository = tipoVinculoRepository;
        this.departamentoRepository = departamentoRepository;
        this.cargoRepository = cargoRepository;
    }

    @Transactional(readOnly = true)
    public List<TipoVinculoResponse> listarTiposVinculo() {
        return tipoVinculoRepository.findAllByOrderByNomeAsc().stream()
                .map(EstruturaRhService::toResponse)
                .toList();
    }

    @Transactional
    public TipoVinculoResponse criarTipoVinculo(TipoVinculoRequest req) {
        String codigo = req.codigo().trim().toUpperCase();
        if (tipoVinculoRepository.existsByCodigoIgnoreCase(codigo)) {
            throw new ConflictException("Ja existe um tipo de vinculo com o codigo " + codigo);
        }
        TipoVinculo tv = new TipoVinculo();
        tv.setCodigo(codigo);
        tv.setNome(req.nome().trim());
        tv.setGeraFolhaClt(Boolean.TRUE.equals(req.geraFolhaClt()));
        tv.setExigeNf(Boolean.TRUE.equals(req.exigeNf()));
        return toResponse(tipoVinculoRepository.save(tv));
    }

    @Transactional(readOnly = true)
    public List<DepartamentoResponse> listarDepartamentos() {
        return departamentoRepository.findAllByOrderByNomeAsc().stream()
                .map(EstruturaRhService::toResponse)
                .toList();
    }

    @Transactional
    public DepartamentoResponse criarDepartamento(DepartamentoRequest req) {
        if (departamentoRepository.existsByNomeIgnoreCase(req.nome().trim())) {
            throw new ConflictException("Ja existe um departamento com este nome.");
        }
        Departamento dep = new Departamento();
        dep.setNome(req.nome().trim());
        dep.setDescricao(req.descricao());
        return toResponse(departamentoRepository.save(dep));
    }

    @Transactional(readOnly = true)
    public List<CargoResponse> listarCargos() {
        return cargoRepository.findAllByOrderByNomeAsc().stream()
                .map(EstruturaRhService::toResponse)
                .toList();
    }

    @Transactional
    public CargoResponse criarCargo(CargoRequest req) {
        if (cargoRepository.existsByNomeIgnoreCase(req.nome().trim())) {
            throw new ConflictException("Ja existe um cargo com este nome.");
        }
        Cargo cargo = new Cargo();
        cargo.setNome(req.nome().trim());
        cargo.setNivel(req.nivel());
        cargo.setDescricao(req.descricao());
        return toResponse(cargoRepository.save(cargo));
    }

    public static TipoVinculoResponse toResponse(TipoVinculo tv) {
        return new TipoVinculoResponse(tv.getId(), tv.getCodigo(), tv.getNome(),
                tv.isGeraFolhaClt(), tv.isExigeNf(), tv.isAtivo());
    }

    public static DepartamentoResponse toResponse(Departamento d) {
        return new DepartamentoResponse(d.getId(), d.getNome(), d.getDescricao(), d.isAtivo());
    }

    public static CargoResponse toResponse(Cargo c) {
        return new CargoResponse(c.getId(), c.getNome(), c.getNivel(), c.getDescricao(), c.isAtivo());
    }
}
