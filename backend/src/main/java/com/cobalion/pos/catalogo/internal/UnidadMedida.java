package com.cobalion.pos.catalogo.internal;

import com.cobalion.pos.compartido.EntidadBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** Unidad en que se vende un producto (pieza, caja, kg, m³...), con su clave SAT. */
@Entity
@Table(name = "unidad_medida")
public class UnidadMedida extends EntidadBase {

    @Column(nullable = false, unique = true, length = 20)
    private String codigo;

    @Column(nullable = false, length = 60)
    private String nombre;

    @Column(name = "clave_sat", nullable = false, length = 5)
    private String claveSat;

    @Column(name = "permite_fraccion", nullable = false)
    private boolean permiteFraccion;

    @Column(nullable = false)
    private boolean activa = true;

    protected UnidadMedida() {
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public String getClaveSat() {
        return claveSat;
    }

    public boolean isPermiteFraccion() {
        return permiteFraccion;
    }

    public boolean isActiva() {
        return activa;
    }
}
