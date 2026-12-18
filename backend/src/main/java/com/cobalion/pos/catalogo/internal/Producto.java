package com.cobalion.pos.catalogo.internal;

import com.cobalion.pos.compartido.EntidadBase;
import com.cobalion.pos.compartido.TextoBusqueda;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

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

    /** Cantidad en unidad base desde la que aplica {@code precioMayoreo}; null = no hay mayoreo. */
    @Column(name = "mayoreo_desde", precision = 14, scale = 3)
    private BigDecimal mayoreoDesde;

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
    @CollectionTable(name = "producto_codigo", joinColumns = @JoinColumn(name = "producto_id"))
    private Set<CodigoProducto> codigos = new LinkedHashSet<>();

    @OneToMany(mappedBy = "producto", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("factor")
    private List<Presentacion> presentaciones = new ArrayList<>();

    @ManyToMany
    @JoinTable(name = "producto_etiqueta", joinColumns = @JoinColumn(name = "producto_id"),
            inverseJoinColumns = @JoinColumn(name = "etiqueta_id"))
    private Set<Etiqueta> etiquetas = new LinkedHashSet<>();

    @OneToMany(mappedBy = "producto", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProductoProveedor> proveedores = new ArrayList<>();

    protected Producto() {
    }

    public Producto(String sku, String nombre, UnidadMedida unidad, String claveSat, BigDecimal precioMenudeo) {
        this.sku = Objects.requireNonNull(sku);
        describir(nombre, null, null, null);
        clasificar(unidad, claveSat);
        cambiarPrecios(precioMenudeo, null, null);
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

    public void cambiarPrecios(BigDecimal menudeo, BigDecimal mayoreo, BigDecimal mayoreoDesde) {
        this.precioMenudeo = monto(Objects.requireNonNull(menudeo));
        this.precioMayoreo = monto(mayoreo);
        this.mayoreoDesde = mayoreoDesde == null ? null : mayoreoDesde.setScale(3, RoundingMode.UNNECESSARY);
    }

    public void cambiarCosto(BigDecimal costo) {
        this.costo = monto(costo);
    }

    /** Dinero siempre con 2 decimales (la validación del API ya rechaza más de 2). */
    private static BigDecimal monto(BigDecimal valor) {
        return valor == null ? null : valor.setScale(2, RoundingMode.HALF_UP);
    }

    /** Deja exactamente estos códigos; los repetidos (mismo tipo, sin distinguir mayúsculas) se ignoran. */
    public void reemplazarCodigos(Collection<CodigoProducto> nuevos) {
        Map<String, CodigoProducto> unicos = new LinkedHashMap<>();
        nuevos.forEach(c -> unicos.putIfAbsent(c.clave(), c));
        codigos.clear();
        codigos.addAll(unicos.values());
        recalcularTextoBusqueda();
    }

    /** Deja exactamente estas presentaciones: las que ya no vienen se borran. */
    public void reemplazarPresentaciones(Collection<Presentacion> nuevas) {
        presentaciones.removeIf(p -> !nuevas.contains(p));
        nuevas.stream().filter(p -> !presentaciones.contains(p)).forEach(presentaciones::add);
        recalcularTextoBusqueda();
        if (getVersion() != null) {
            marcarModificada();
        }
    }

    /** Deja exactamente estos proveedores: los que ya no vienen se quitan del producto. */
    public void reemplazarProveedores(Collection<ProductoProveedor> nuevos) {
        proveedores.removeIf(p -> !nuevos.contains(p));
        nuevos.stream().filter(p -> !proveedores.contains(p)).forEach(proveedores::add);
        recalcularTextoBusqueda();
        if (getVersion() != null) {
            marcarModificada();
        }
    }

    public void etiquetar(Collection<Etiqueta> nuevas) {
        etiquetas.retainAll(nuevas);
        etiquetas.addAll(nuevas);
    }

    public void activar(boolean activo) {
        this.activo = activo;
    }

    public void vincularOdoo(Integer legacyOdooId) {
        this.legacyOdooId = legacyOdooId;
    }

    private void recalcularTextoBusqueda() {
        String todos = Stream.of(codigos.stream().map(CodigoProducto::codigo),
                        presentaciones.stream().map(Presentacion::getCodigoBarras),
                        proveedores.stream().map(ProductoProveedor::getCodigo))
                .flatMap(Function.identity()).filter(Objects::nonNull).distinct().collect(Collectors.joining(" "));
        String texto = TextoBusqueda.de(sku, nombre, marca, todos);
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

    public BigDecimal getMayoreoDesde() {
        return mayoreoDesde;
    }

    public Set<Etiqueta> getEtiquetas() {
        return Set.copyOf(etiquetas);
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

    public Set<CodigoProducto> getCodigos() {
        return Set.copyOf(codigos);
    }

    public List<Presentacion> getPresentaciones() {
        return List.copyOf(presentaciones);
    }

    public List<ProductoProveedor> getProveedores() {
        return List.copyOf(proveedores);
    }
}
