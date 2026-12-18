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
 * Cómo vende un proveedor este producto: con qué código lo factura, en qué unidad y a qué costo.
 * "Caja de 100 m a $1,080" tiene factor 100 sobre la unidad base (metro) y costo por caja, sin IVA.
 */
@Entity
@Table(name = "producto_proveedor")
public class ProductoProveedor extends EntidadBase {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", nullable = false, updatable = false)
    private Producto producto;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proveedor_id", nullable = false, updatable = false)
    private Proveedor proveedor;

    @Column(length = 60)
    private String codigo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "unidad_compra_id", nullable = false)
    private UnidadMedida unidadCompra;

    @Column(name = "factor_compra", nullable = false, precision = 14, scale = 3)
    private BigDecimal factorCompra;

    @Column(name = "ultimo_costo", precision = 14, scale = 2)
    private BigDecimal ultimoCosto;

    protected ProductoProveedor() {
    }

    public ProductoProveedor(Producto producto, Proveedor proveedor) {
        this.producto = Objects.requireNonNull(producto);
        this.proveedor = Objects.requireNonNull(proveedor);
    }

    public void definir(String codigo, UnidadMedida unidadCompra, BigDecimal factorCompra) {
        this.codigo = codigo;
        this.unidadCompra = Objects.requireNonNull(unidadCompra);
        this.factorCompra = factorCompra.setScale(3, RoundingMode.UNNECESSARY);
    }

    public void cambiarCosto(BigDecimal costo) {
        this.ultimoCosto = costo == null ? null : costo.setScale(2, RoundingMode.HALF_UP);
    }

    public Proveedor getProveedor() {
        return proveedor;
    }

    public String getCodigo() {
        return codigo;
    }

    public UnidadMedida getUnidadCompra() {
        return unidadCompra;
    }

    public BigDecimal getFactorCompra() {
        return factorCompra;
    }

    public BigDecimal getUltimoCosto() {
        return ultimoCosto;
    }
}
