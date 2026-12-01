package com.cobalion.pos.identidad.internal;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

interface UsuarioRepository extends JpaRepository<Usuario, UUID> {

    @EntityGraph(attributePaths = {"roles", "roles.permisos", "sucursales"})
    Optional<Usuario> findByUsernameIgnoreCase(String username);
}
