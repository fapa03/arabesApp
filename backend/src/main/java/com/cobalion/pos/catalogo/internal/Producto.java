package com.cobalion.pos.catalogo.internal;

import com.cobalion.pos.compartido.EntidadBase;
import com.cobalion.pos.compartido.TextoBusqueda;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Unidad vendible del catálogo. Los precios incluyen IVA (como se ven en el mostrador);
 * el costo va sin IVA y solo lo ve quien tiene el permiso COSTO_VER.
 */
@Entity
@Table(name = "producto")
public class Producto extends EntidadBase {

    @Column(nullable = false, unique = true, length = 30)
    private String sku;

    @Column(nullable = false, length = 200)
    private String nombre;

    @Column(length = 2000)
    private String descripcion;

    @Column(length = 80)
    private String marca;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "categoria_id")
    private Categoria categoria;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "unidad_id", nullable = false)
    private UnidadMedida unidad;

    @Column(name = "clave_sat", nullable = false, length = 8)
    private String claveSat;

    @Column(name = "precio_menudeo", nullable = false, precision = 14, scale = 2)
    private BigDecimal precioMenudeo;

    @Column(name = "precio_mayoreo", precision = 14, scale = 2)
    private BigDecimal precioMayoreo;

    @Column(precision = 14, scale = 2)
    private BigDecimal costo;

    @Column(name = "tasa_iva", nullable = false, precision = 5, scale = 4)
    private BigDecimal tasaIva = new BigDecimal("0.16");

    @Column(nullable = false)
    private boolean activo = true;

    @Column(name = "legacy_odoo_id")
    private Integer legacyOdooId;

    @Column(name = "texto_busqueda", nullable = false, length = 1000)
    private String textoBusqueda;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "producto_codigo_barras", joinColumns = @JoinColumn(name = "producto_id"))
    @Column(name = "codigo", nullable = false, length = 60)
    private Set<String> codigosBarras = new LinkedHashSet<>();

    protected Producto() {
    }

    public Producto(String sku, String nombre, UnidadMedida unidad, String claveSat, BigDecimal precioMenudeo) {
        this.sku = Objects.requireNonNull(sku);
        describir(nombre, null, null, null);
        clasificar(unidad, claveSat);
        cambiarPrecios(precioMenudeo, null);
    }

    public void describir(String nombre, String descripcion, String marca, Categoria categoria) {
        this.nombre = Objects.requireNonNull(nombre).strip();
        this.descripcion = vacioANulo(descripcion);
        this.marca = vacioANulo(marca);
        this.categoria = categoria;
        recalcularTextoBusqueda();
    }

    public void clasificar(UnidadMedida unidad, String claveSat) {
        this.unidad = Objects.requireNonNull(unidad);
        this.claveSat = claveSat == null || claveSat.isBlank() ? "01010101" : claveSat.strip();
    }

    public void cambiarPrecios(BigDecimal menudeo, BigDecimal mayoreo) {
        this.precioMenudeo = monto(Objects.requireNonNull(menudeo));
        this.precioMayoreo = monto(mayoreo);
    }

    public void cambiarCosto(BigDecimal costo) {
        this.costo = monto(costo);
    }

    /** Dinero siempre con 2 decimales (la validación del API ya rechaza más de 2). */
    private static BigDecimal monto(BigDecimal valor) {
        return valor == null ? null : valor.setScale(2, RoundingMode.HALF_UP);
    }

    public void reemplazarCodigosBarras(Collection<String> codigos) {
        codigosBarras.clear();
        codigos.stream().map(String::strip).filter(c -> !c.isEmpty()).forEach(codigosBarras::add);
        recalcularTextoBusqueda();
    }

    public void activar(boolean activo) {
        this.activo = activo;
    }

    public void vincularOdoo(Integer legacyOdooId) {
        this.legacyOdooId = legacyOdooId;
    }

    private void recalcularTextoBusqueda() {
        String codigos = codigosBarras == null ? "" : String.join(" ", codigosBarras);
        String texto = TextoBusqueda.de(sku, nombre, marca, codigos);
        this.textoBusqueda = texto.length() > 1000 ? texto.substring(0, 1000) : texto;
    }

    private static String vacioANulo(String s) {
        return s == null || s.isBlank() ? null : s.strip();
    }

    public String getSku() {
        return sku;
    }

    public String getNombre() {
        return nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public String getMarca() {
        return marca;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public UnidadMedida getUnidad() {
        return unidad;
    }

    public String getClaveSat() {
        return claveSat;
    }

    public BigDecimal getPrecioMenudeo() {
        return precioMenudeo;
    }

    public BigDecimal getPrecioMayoreo() {
        return precioMayoreo;
    }

    public BigDecimal getCosto() {
        return costo;
    }

    public BigDecimal getTasaIva() {
        return tasaIva;
    }

    public boolean isActivo() {
        return activo;
    }

    public Integer getLegacyOdooId() {
        return legacyOdooId;
    }

    public Set<String> getCodigosBarras() {
        return Set.copyOf(codigosBarras);
    }
}
