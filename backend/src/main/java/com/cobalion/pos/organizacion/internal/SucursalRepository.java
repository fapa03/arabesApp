package com.cobalion.pos.organizacion.internal;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface SucursalRepository extends JpaRepository<Sucursal, UUID> {

    List<Sucursal> findByActivaTrueOrderByCodigo();
}
