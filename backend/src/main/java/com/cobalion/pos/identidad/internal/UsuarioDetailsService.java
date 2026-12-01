package com.cobalion.pos.identidad.internal;

import com.cobalion.pos.identidad.Permiso;
import com.cobalion.pos.identidad.UsuarioAutenticado;
import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class UsuarioDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarios;

    UsuarioDetailsService(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) {
        Usuario u = usuarios.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
        Set<String> roles = u.getRoles().stream().map(Rol::getCodigo).collect(Collectors.toSet());
        Set<Permiso> permisos = EnumSet.noneOf(Permiso.class);
        u.getRoles().forEach(r -> permisos.addAll(r.getPermisos()));
        return new UsuarioAutenticado(u.getId(), u.getUsername(), u.getNombreCompleto(),
                u.getPasswordHash(), u.isActivo(), roles, permisos, u.getSucursales());
    }
}
