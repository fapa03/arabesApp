package com.cobalion.pos.identidad.internal;

import com.cobalion.pos.compartido.EntidadBase;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "usuario")
public class Usuario extends EntidadBase {

    @Column(nullable = false, unique = true, length = 60)
    private String username;

    @Column(name = "nombre_completo", nullable = false, length = 120)
    private String nombreCompleto;

    @Column(name = "password_hash", nullable = false, length = 200)
    private String passwordHash;

    @Column(nullable = false)
    private boolean activo = true;

    @ManyToMany
    @JoinTable(name = "usuario_rol",
            joinColumns = @JoinColumn(name = "usuario_id"),
            inverseJoinColumns = @JoinColumn(name = "rol_id"))
    private Set<Rol> roles = new HashSet<>();

    /** Sucursales en las que puede operar (ids del módulo organizacion). */
    @ElementCollection
    @CollectionTable(name = "usuario_sucursal", joinColumns = @JoinColumn(name = "usuario_id"))
    @Column(name = "sucursal_id", nullable = false)
    private Set<UUID> sucursales = new HashSet<>();

    protected Usuario() {
    }

    public Usuario(String username, String nombreCompleto, String passwordHash) {
        this.username = username;
        this.nombreCompleto = nombreCompleto;
        this.passwordHash = passwordHash;
    }

    public void asignarRol(Rol rol) {
        roles.add(rol);
    }

    public void asignarSucursal(UUID sucursalId) {
        sucursales.add(sucursalId);
    }

    public String getUsername() {
        return username;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public boolean isActivo() {
        return activo;
    }

    public Set<Rol> getRoles() {
        return Set.copyOf(roles);
    }

    public Set<UUID> getSucursales() {
        return Set.copyOf(sucursales);
    }
}
