package com.cobalion.pos.catalogo.internal;

import com.cobalion.pos.compartido.EntidadBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** Cuánto sube el precio de los productos con la etiqueta cuando la nota requiere factura. */
@Entity
@Table(name = "regla_precio")
public class ReglaPrecio extends EntidadBase {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "etiqueta_id", nullable = false, updatable = false)
    private Etiqueta etiqueta;

    @Column(name = "porcentaje_factura", nullable = false, precision = 5, scale = 2)
    private BigDecimal porcentajeFactura;

    protected ReglaPrecio() {
    }

    ReglaPrecio(Etiqueta etiqueta) {
        this.etiqueta = etiqueta;
    }

    void cambiarPorcentaje(BigDecimal porcentaje) {
        this.porcentajeFactura = porcentaje.setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getPorcentajeFactura() {
        return porcentajeFactura;
    }

    /** Precio con el sobreprecio, a centavos. */
    static BigDecimal conSobreprecio(BigDecimal precio, BigDecimal porcentaje) {
        return precio.add(precio.multiply(porcentaje).movePointLeft(2)).setScale(2, RoundingMode.HALF_UP);
    }
}
