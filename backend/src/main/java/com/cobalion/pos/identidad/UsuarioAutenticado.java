package com.cobalion.pos.identidad;

import java.io.Serial;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * Usuario en sesión. Sus authorities son {@code ROLE_<codigo>} por cada rol y el nombre
 * de cada {@link Permiso}, así los endpoints usan {@code hasAuthority('CAJA_COBRAR')}.
 */
public final class UsuarioAutenticado implements UserDetails, CredentialsContainer {

    @Serial
    private static final long serialVersionUID = 1L;

    private final UUID id;
    private final String username;
    private final String nombreCompleto;
    private String passwordHash;
    private final boolean activo;
    private final Set<String> roles;
    private final Set<Permiso> permisos;
    private final Set<UUID> sucursales;
    private final List<GrantedAuthority> authorities;

    public UsuarioAutenticado(UUID id, String username, String nombreCompleto, String passwordHash,
            boolean activo, Set<String> roles, Set<Permiso> permisos, Set<UUID> sucursales) {
        this.id = id;
        this.username = username;
        this.nombreCompleto = nombreCompleto;
        this.passwordHash = passwordHash;
        this.activo = activo;
        this.roles = Set.copyOf(roles);
        this.permisos = Set.copyOf(permisos);
        this.sucursales = Set.copyOf(sucursales);
        this.authorities = Stream.concat(
                        roles.stream().map(r -> "ROLE_" + r),
                        permisos.stream().map(Enum::name))
                .<GrantedAuthority>map(SimpleGrantedAuthority::new)
                .toList();
    }

    /** Usuario de la petición actual, si hay sesión. */
    public static Optional<UsuarioAutenticado> actual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UsuarioAutenticado u) {
            return Optional.of(u);
        }
        return Optional.empty();
    }

    public UUID getId() {
        return id;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public Set<String> getRoles() {
        return roles;
    }

    public Set<Permiso> getPermisos() {
        return permisos;
    }

    public Set<UUID> getSucursales() {
        return sucursales;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isEnabled() {
        return activo;
    }

    @Override
    public void eraseCredentials() {
        this.passwordHash = null;
    }
}
