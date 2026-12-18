package com.cobalion.pos.catalogo.internal;

import com.cobalion.pos.compartido.EntidadBase;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/** Marca que se pone a los productos ("Sobreprecio al facturar"). Puede traer una regla de precio. */
@Entity
@Table(name = "etiqueta")
public class Etiqueta extends EntidadBase {

    @Column(nullable = false, length = 60)
    private String nombre;

    @Column(nullable = false)
    private boolean activa = true;

    @OneToOne(mappedBy = "etiqueta", cascade = CascadeType.ALL, orphanRemoval = true)
    private ReglaPrecio regla;

    protected Etiqueta() {
    }

    public Etiqueta(String nombre) {
        this.nombre = nombre.strip();
    }

    /** {@code porcentajeFactura} null = la etiqueta no cambia precios. */
    public void definir(String nombre, boolean activa, BigDecimal porcentajeFactura) {
        this.nombre = nombre.strip();
        this.activa = activa;
        if (porcentajeFactura == null) {
            regla = null;
        } else {
            if (regla == null) {
                regla = new ReglaPrecio(this);
            }
            regla.cambiarPorcentaje(porcentajeFactura);
        }
        if (getVersion() != null) {
            marcarModificada();
        }
    }

    public String getNombre() {
        return nombre;
    }

    public boolean isActiva() {
        return activa;
    }

    public BigDecimal getPorcentajeFactura() {
        return regla == null ? null : regla.getPorcentajeFactura();
    }
}
