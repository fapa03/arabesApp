package com.cobalion.pos.organizacion.internal;

import com.cobalion.pos.organizacion.SucursalResumen;
import com.cobalion.pos.organizacion.Sucursales;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class SucursalService implements Sucursales {

    private final SucursalRepository repository;

    SucursalService(SucursalRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<SucursalResumen> activas() {
        return repository.findByActivaTrueOrderByCodigo().stream()
                .map(s -> new SucursalResumen(s.getId(), s.getCodigo(), s.getNombre()))
                .toList();
    }
}
