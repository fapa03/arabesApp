package com.cobalion.pos.catalogo.internal;

import com.cobalion.pos.compartido.EntidadBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Otra forma de vender un producto: "caja de 100 m" tiene factor 100 sobre la unidad base (metro).
 * Sin precio propio se cobra el precio base por el factor.
 */
@Entity
@Table(name = "presentacion")
public class Presentacion extends EntidadBase {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", nullable = false, updatable = false)
    private Producto producto;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "unidad_id", nullable = false)
    private UnidadMedida unidad;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal factor;

    @Column(name = "codigo_barras", length = 60)
    private String codigoBarras;

    @Column(precision = 14, scale = 2)
    private BigDecimal precio;

    protected Presentacion() {
    }

    public Presentacion(Producto producto) {
        this.producto = Objects.requireNonNull(producto);
    }

    public void definir(UnidadMedida unidad, BigDecimal factor, String codigoBarras, BigDecimal precio) {
        this.unidad = Objects.requireNonNull(unidad);
        this.factor = factor.setScale(3, RoundingMode.UNNECESSARY);
        this.codigoBarras = codigoBarras;
        this.precio = precio == null ? null : precio.setScale(2, RoundingMode.HALF_UP);
    }

    public UnidadMedida getUnidad() {
        return unidad;
    }

    public BigDecimal getFactor() {
        return factor;
    }

    public String getCodigoBarras() {
        return codigoBarras;
    }

    public BigDecimal getPrecio() {
        return precio;
    }
}
