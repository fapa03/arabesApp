package com.cobalion.pos.catalogo.internal;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface CategoriaRepository extends JpaRepository<Categoria, UUID> {

    List<Categoria> findByActivaTrueOrderByNombre();

    Optional<Categoria> findByNombreIgnoreCase(String nombre);
}
