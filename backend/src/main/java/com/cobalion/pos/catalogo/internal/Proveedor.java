package com.cobalion.pos.catalogo.internal;

import com.cobalion.pos.compartido.EntidadBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.Locale;

/** A quién se le compra. Vive en el catálogo porque los productos lo usan; compras (S5) dependerá de este módulo. */
@Entity
@Table(name = "proveedor")
public class Proveedor extends EntidadBase {

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(length = 13)
    private String rfc;

    @Column(nullable = false)
    private boolean activo = true;

    protected Proveedor() {
    }

    public Proveedor(String nombre, String rfc) {
        definir(nombre, rfc, true);
    }

    public void definir(String nombre, String rfc, boolean activo) {
        this.nombre = nombre.strip();
        this.rfc = rfc == null ? null : rfc.toUpperCase(Locale.ROOT);
        this.activo = activo;
    }

    public String getNombre() {
        return nombre;
    }

    public String getRfc() {
        return rfc;
    }

    public boolean isActivo() {
        return activo;
    }
}
