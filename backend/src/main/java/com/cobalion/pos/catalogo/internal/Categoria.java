package com.cobalion.pos.catalogo.internal;

import com.cobalion.pos.compartido.EntidadBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "categoria")
public class Categoria extends EntidadBase {

    @Column(nullable = false, length = 80)
    private String nombre;

    @Column(nullable = false)
    private boolean activa = true;

    protected Categoria() {
    }

    public Categoria(String nombre) {
        this.nombre = nombre.strip();
    }

    public String getNombre() {
        return nombre;
    }

    public boolean isActiva() {
        return activa;
    }
}
