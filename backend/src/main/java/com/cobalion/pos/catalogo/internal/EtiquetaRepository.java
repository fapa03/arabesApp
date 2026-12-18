package com.cobalion.pos.catalogo.internal;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface EtiquetaRepository extends JpaRepository<Etiqueta, UUID> {

    List<Etiqueta> findAllByOrderByNombre();

    Optional<Etiqueta> findByNombreIgnoreCase(String nombre);
}
