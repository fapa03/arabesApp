package com.cobalion.pos.catalogo.internal;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface ProveedorRepository extends JpaRepository<Proveedor, UUID> {

    List<Proveedor> findAllByOrderByNombre();

    Optional<Proveedor> findByNombreIgnoreCase(String nombre);

    List<Proveedor> findByRfc(String rfc);
}
