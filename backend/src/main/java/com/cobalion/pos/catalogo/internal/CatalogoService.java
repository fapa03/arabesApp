package com.cobalion.pos.catalogo.internal;

import com.cobalion.pos.auditoria.Bitacora;
import com.cobalion.pos.catalogo.internal.CatalogoDtos.CategoriaDto;
import com.cobalion.pos.catalogo.internal.CatalogoDtos.PresentacionRequest;
import com.cobalion.pos.catalogo.internal.CatalogoDtos.ProductoDetalle;
import com.cobalion.pos.catalogo.internal.CatalogoDtos.ProductoFila;
import com.cobalion.pos.catalogo.internal.CatalogoDtos.ProductoProveedorRequest;
import com.cobalion.pos.catalogo.internal.CatalogoDtos.ProductoRequest;
import com.cobalion.pos.catalogo.internal.CatalogoDtos.UnidadDto;
import com.cobalion.pos.compartido.Pagina;
import com.cobalion.pos.identidad.UsuarioAutenticado;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

@Service
@Transactional(readOnly = true)
class CatalogoService {

    private final ProductoRepository productos;
    private final CategoriaRepository categorias;
    private final UnidadMedidaRepository unidades;
    private final EtiquetaRepository etiquetas;
    private final ProveedorRepository proveedores;
    private final BusquedaProductos busqueda;
    private final Bitacora bitacora;
    private final JsonMapper json;
    private final String prefijoSku;

    CatalogoService(ProductoRepository productos, CategoriaRepository categorias, UnidadMedidaRepository unidades,
            EtiquetaRepository etiquetas, ProveedorRepository proveedores, BusquedaProductos busqueda,
            Bitacora bitacora, JsonMapper json,
            @Value("${app.catalogo.prefijo-sku:PRD}") String prefijoSku) {
        this.productos = productos;
        this.categorias = categorias;
        this.unidades = unidades;
        this.etiquetas = etiquetas;
        this.proveedores = proveedores;
        this.busqueda = busqueda;
        this.bitacora = bitacora;
        this.json = json;
        this.prefijoSku = prefijoSku;
    }

    List<UnidadDto> unidades() {
        return unidades.findByActivaTrueOrderByNombre().stream().map(UnidadDto::de).toList();
    }

    List<CategoriaDto> categorias() {
        return categorias.findByActivaTrueOrderByNombre().stream().map(CategoriaDto::de).toList();
    }

    @Transactional
    CategoriaDto crearCategoria(String nombre) {
        if (categorias.findByNombreIgnoreCase(nombre.strip()).isPresent()) {
            throw conflicto("Ya existe la categoría '" + nombre.strip() + "'");
        }
        return CategoriaDto.de(categorias.save(new Categoria(nombre)));
    }

    Pagina<ProductoFila> buscar(String q, boolean incluirInactivos, int pagina, int tamano, boolean conCosto) {
        Pagina<ProductoFila> resultado = busqueda.buscar(q, incluirInactivos, Math.max(pagina, 0),
                Math.clamp(tamano, 1, 200));
        if (conCosto) {
            return resultado;
        }
        return new Pagina<>(resultado.elementos().stream().map(ProductoFila::sinCosto).toList(), resultado.total(),
                resultado.pagina(), resultado.tamano());
    }

    ProductoDetalle detalle(UUID id, boolean conCosto) {
        return ProductoDetalle.de(buscarProducto(id), conCosto);
    }

    @Transactional
    ProductoDetalle crear(ProductoRequest req, boolean conCosto) {
        return ProductoDetalle.de(crear(req, conCosto, null), conCosto);
    }

    /** Alta desde {@link ImportadorOdoo}: igual que en pantalla, más el id que tenía en Odoo. */
    @Transactional
    void importar(ProductoRequest req, int legacyOdooId) {
        crear(req, true, legacyOdooId);
    }

    private Producto crear(ProductoRequest req, boolean conCosto, Integer legacyOdooId) {
        String sku = req.sku() == null || req.sku().isBlank() ? nuevoSku() : req.sku().strip().toUpperCase(Locale.ROOT);
        if (productos.existsBySkuIgnoreCase(sku)) {
            throw conflicto("Ya existe un producto con el SKU " + sku);
        }
        Producto p = new Producto(sku, req.nombre(), unidad(req.unidadId()), req.claveSat(), req.precioMenudeo());
        validarCodigos(req, null);
        aplicar(p, req, conCosto);
        p.vincularOdoo(legacyOdooId);
        productos.save(p);
        bitacora.registrarCambio("PRODUCTO_CREADO", usuarioActual(), "producto", p.getId(),
                "{\"sku\":\"%s\",\"precioMenudeo\":\"%s\"}".formatted(sku, p.getPrecioMenudeo()));
        registrarPreciosDePresentaciones(p, Map.of());
        registrarEtiquetas(p, Set.of());
        registrarProveedores(p, Map.of());
        return p;
    }

    @Transactional
    ProductoDetalle actualizar(UUID id, ProductoRequest req, boolean conCosto) {
        Producto p = buscarProducto(id);
        if (req.version() == null || !req.version().equals(p.getVersion())) {
            throw conflicto("Alguien más modificó este producto. Vuelve a cargarlo.");
        }
        validarCodigos(req, id);
        Map<UUID, PrecioPresentacion> presentacionesAntes = preciosDePresentaciones(p);
        BigDecimal menudeoAntes = p.getPrecioMenudeo();
        BigDecimal mayoreoAntes = p.getPrecioMayoreo();
        BigDecimal desdeAntes = p.getMayoreoDesde();
        Set<Etiqueta> etiquetasAntes = p.getEtiquetas();
        Map<UUID, CompraAProveedor> proveedoresAntes = compras(p);
        p.clasificar(unidad(req.unidadId()), req.claveSat());
        aplicar(p, req, conCosto);
        productos.flush();
        if (!mismoMonto(menudeoAntes, p.getPrecioMenudeo()) || !mismoMonto(mayoreoAntes, p.getPrecioMayoreo())
                || !mismoMonto(desdeAntes, p.getMayoreoDesde())) {
            bitacora.registrarCambio("PRECIO_CAMBIADO", usuarioActual(), "producto", p.getId(),
                    "{\"sku\":\"%s\",\"menudeo\":[\"%s\",\"%s\"],\"mayoreo\":[\"%s\",\"%s\"],\"mayoreoDesde\":[\"%s\",\"%s\"]}".formatted(
                            p.getSku(), menudeoAntes, p.getPrecioMenudeo(), mayoreoAntes, p.getPrecioMayoreo(),
                            desdeAntes, p.getMayoreoDesde()));
        }
        registrarEtiquetas(p, etiquetasAntes);
        registrarPreciosDePresentaciones(p, presentacionesAntes);
        registrarProveedores(p, proveedoresAntes);
        return ProductoDetalle.de(p, conCosto);
    }

    private void aplicar(Producto p, ProductoRequest req, boolean conCosto) {
        Categoria categoria = req.categoriaId() == null ? null
                : categorias.findById(req.categoriaId()).orElseThrow(() -> invalido("La categoría no existe"));
        p.describir(req.nombre(), req.descripcion(), req.marca(), categoria);
        if ((req.precioMayoreo() == null) != (req.mayoreoDesde() == null)) {
            throw invalido("Para el mayoreo captura el precio y a partir de cuántas unidades aplica");
        }
        if (req.mayoreoDesde() != null) {
            exigirEnteroSiNoSeFracciona(p, req.mayoreoDesde(), "La cantidad mínima de mayoreo");
        }
        p.cambiarPrecios(req.precioMenudeo(), req.precioMayoreo(), req.mayoreoDesde());
        if (conCosto) {
            // Quien no puede ver el costo tampoco lo puede cambiar: se conserva el que había.
            p.cambiarCosto(req.costo());
        }
        if (req.activo() != null) {
            p.activar(req.activo());
        }
        // De una en una: findAllById es una consulta y provocaría un flush a medio cambio.
        p.etiquetar(lista(req.etiquetaIds()).stream().distinct()
                .map(id -> etiquetas.findById(id).orElseThrow(() -> invalido("La etiqueta no existe"))).toList());
        p.reemplazarCodigos(codigos(req));
        p.reemplazarPresentaciones(presentaciones(p, req));
        p.reemplazarProveedores(proveedores(p, req, conCosto));
    }

    /**
     * Un código no se repite dentro de su tipo y el de una presentación tampoco puede ser el de barras de un
     * producto: lo que lee el escáner nunca debe ser ambiguo. El del proveedor solo es único dentro de ese
     * proveedor. Va antes de tocar la entidad porque las consultas
     * provocan un flush.
     */
    private void validarCodigos(ProductoRequest req, UUID productoId) {
        Set<String> barras = new HashSet<>();
        for (CodigoProducto c : codigos(req)) {
            if (productos.codigoEnOtroProducto(c.tipo().name(), c.codigo(), productoId)
                    || c.tipo() == TipoCodigo.BARRAS
                            && productos.codigoEnPresentacionDeOtroProducto(c.codigo(), productoId)) {
                throw conflicto("El " + c.tipo().descripcion() + " " + c.codigo() + " ya está en otro producto");
            }
            if (c.tipo() == TipoCodigo.BARRAS) {
                barras.add(c.codigo().toUpperCase(Locale.ROOT));
            }
        }
        for (PresentacionRequest pr : lista(req.presentaciones())) {
            String codigo = codigoBarras(pr);
            if (codigo == null) {
                continue;
            }
            if (!barras.add(codigo.toUpperCase(Locale.ROOT))) {
                throw conflicto("El código de barras " + codigo + " está repetido en este producto");
            }
            if (productos.codigoEnOtroProducto(TipoCodigo.BARRAS.name(), codigo, productoId)
                    || productos.codigoEnPresentacionDeOtroProducto(codigo, productoId)) {
                throw conflicto("El código de barras " + codigo + " ya está en otro producto");
            }
        }
        for (ProductoProveedorRequest pr : lista(req.proveedores())) {
            String codigo = codigoOpcional(pr.codigo());
            if (codigo != null
                    && productos.codigoDeProveedorEnOtroProducto(pr.proveedorId(), codigo, productoId)) {
                throw conflicto("Ese proveedor ya usa el código " + codigo + " en otro producto");
            }
        }
    }

    private static List<CodigoProducto> codigos(ProductoRequest req) {
        return lista(req.codigos()).stream().map(c -> CodigoProducto.de(c.tipo(), c.codigo())).toList();
    }

    private List<Presentacion> presentaciones(Producto p, ProductoRequest req) {
        Map<UUID, Presentacion> actuales = p.getPresentaciones().stream()
                .collect(Collectors.toMap(Presentacion::getId, Function.identity()));
        List<Presentacion> resultado = new ArrayList<>();
        for (PresentacionRequest pr : lista(req.presentaciones())) {
            // remove: el mismo id dos veces en la petición también es un error.
            Presentacion presentacion = pr.id() == null ? new Presentacion(p) : actuales.remove(pr.id());
            if (presentacion == null) {
                throw invalido("La presentación no existe en este producto");
            }
            exigirEnteroSiNoSeFracciona(p, pr.factor(), "El factor");
            presentacion.definir(unidad(pr.unidadId()), pr.factor(), codigoBarras(pr), pr.precio());
            resultado.add(presentacion);
        }
        return resultado;
    }

    private List<ProductoProveedor> proveedores(Producto p, ProductoRequest req, boolean conCosto) {
        Map<UUID, ProductoProveedor> actuales = p.getProveedores().stream()
                .collect(Collectors.toMap(pp -> pp.getProveedor().getId(), Function.identity()));
        Map<UUID, ProductoProveedor> resultado = new LinkedHashMap<>();
        for (ProductoProveedorRequest pr : lista(req.proveedores())) {
            Proveedor proveedor = proveedores.findById(pr.proveedorId())
                    .orElseThrow(() -> invalido("El proveedor no existe"));
            UnidadMedida unidadCompra = unidad(pr.unidadCompraId());
            exigirEnteroSiNoSeFracciona(p, pr.factorCompra(), "Lo que contiene la unidad de compra");
            if (unidadCompra.getId().equals(p.getUnidad().getId())
                    && pr.factorCompra().compareTo(BigDecimal.ONE) != 0) {
                throw invalido("Si se compra en la misma unidad en que se vende, contiene 1");
            }
            ProductoProveedor compra = actuales.getOrDefault(proveedor.getId(), new ProductoProveedor(p, proveedor));
            compra.definir(codigoOpcional(pr.codigo()), unidadCompra, pr.factorCompra());
            if (conCosto) {
                compra.cambiarCosto(pr.ultimoCosto());
            }
            if (resultado.put(proveedor.getId(), compra) != null) {
                throw invalido("El proveedor '" + proveedor.getNombre() + "' está repetido");
            }
        }
        return List.copyOf(resultado.values());
    }

    private static void exigirEnteroSiNoSeFracciona(Producto p, BigDecimal cantidad, String que) {
        if (!p.getUnidad().isPermiteFraccion() && cantidad.stripTrailingZeros().scale() > 0) {
            throw invalido(que + " debe ser un número entero: " + p.getUnidad().getNombre()
                    + " no se vende en fracciones");
        }
    }

    /** Las etiquetas pueden cambiar el precio al facturar. Se guardan los ids: el nombre puede cambiar después. */
    private void registrarEtiquetas(Producto p, Set<Etiqueta> antes) {
        Set<Etiqueta> despues = p.getEtiquetas();
        if (!antes.equals(despues)) {
            bitacora.registrarCambio("ETIQUETAS_DE_PRODUCTO_CAMBIADAS", usuarioActual(), "producto", p.getId(),
                    "{\"sku\":\"%s\",\"antes\":[%s],\"despues\":[%s]}".formatted(p.getSku(), ids(antes), ids(despues)));
        }
    }

    private static String ids(Set<Etiqueta> etiquetas) {
        return etiquetas.stream().map(e -> "\"" + e.getId() + "\"").sorted().collect(Collectors.joining(","));
    }

    private static String codigoBarras(PresentacionRequest pr) {
        return codigoOpcional(pr.codigoBarras());
    }

    private static String codigoOpcional(String codigo) {
        return codigo == null || codigo.isBlank() ? null : CodigoProducto.limpiar(codigo);
    }

    private static <T> List<T> lista(List<T> valores) {
        return valores == null ? List.of() : valores;
    }

    private record PrecioPresentacion(String nombre, BigDecimal precio) {
    }

    private static Map<UUID, PrecioPresentacion> preciosDePresentaciones(Producto p) {
        return p.getPresentaciones().stream().collect(Collectors.toMap(Presentacion::getId,
                pr -> new PrecioPresentacion(
                        pr.getUnidad().getCodigo() + " x " + CatalogoDtos.cantidad(pr.getFactor()), pr.getPrecio())));
    }

    /** Altas, cambios y bajas de precios propios de presentaciones. */
    private void registrarPreciosDePresentaciones(Producto p, Map<UUID, PrecioPresentacion> antes) {
        Map<UUID, PrecioPresentacion> despues = preciosDePresentaciones(p);
        Set<UUID> ids = new LinkedHashSet<>(antes.keySet());
        ids.addAll(despues.keySet());
        for (UUID id : ids) {
            PrecioPresentacion viejo = antes.get(id);
            PrecioPresentacion nuevo = despues.get(id);
            BigDecimal precioViejo = viejo == null ? null : viejo.precio();
            BigDecimal precioNuevo = nuevo == null ? null : nuevo.precio();
            if (!mismoMonto(precioViejo, precioNuevo)) {
                bitacora.registrarCambio("PRECIO_CAMBIADO", usuarioActual(), "producto", p.getId(),
                        "{\"sku\":\"%s\",\"presentacion\":\"%s\",\"precio\":[\"%s\",\"%s\"]}".formatted(p.getSku(),
                                (nuevo == null ? viejo : nuevo).nombre(), precioViejo, precioNuevo));
            }
        }
    }

    /** Foto de un renglón de proveedor para la bitácora. */
    private record CompraAProveedor(String proveedor, String codigo, String unidad, String factor, String costo) {
    }

    private static Map<UUID, CompraAProveedor> compras(Producto p) {
        return p.getProveedores().stream().collect(Collectors.toMap(pp -> pp.getProveedor().getId(),
                pp -> new CompraAProveedor(pp.getProveedor().getNombre(), pp.getCodigo(),
                        pp.getUnidadCompra().getCodigo(), CatalogoDtos.cantidad(pp.getFactorCompra()),
                        pp.getUltimoCosto() == null ? null : pp.getUltimoCosto().toPlainString())));
    }

    /** Altas, cambios (código, unidad o costo) y bajas de proveedores del producto. */
    private void registrarProveedores(Producto p, Map<UUID, CompraAProveedor> antes) {
        Map<UUID, CompraAProveedor> despues = compras(p);
        Set<UUID> ids = new LinkedHashSet<>(antes.keySet());
        ids.addAll(despues.keySet());
        for (UUID id : ids) {
            if (!Objects.equals(antes.get(id), despues.get(id))) {
                Map<String, Object> detalle = new LinkedHashMap<>();
                detalle.put("sku", p.getSku());
                detalle.put("proveedorId", id);
                detalle.put("cambio", Arrays.asList(antes.get(id), despues.get(id)));
                bitacora.registrarCambio("PROVEEDOR_DE_PRODUCTO_CAMBIADO", usuarioActual(), "producto", p.getId(),
                        json.writeValueAsString(detalle));
            }
        }
    }

    private String nuevoSku() {
        String sku;
        do {
            sku = "%s-%06d".formatted(prefijoSku, productos.siguienteConsecutivoSku());
        } while (productos.existsBySkuIgnoreCase(sku));
        return sku;
    }

    private Producto buscarProducto(UUID id) {
        return productos.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El producto no existe"));
    }

    private UnidadMedida unidad(UUID id) {
        return unidades.findById(id).orElseThrow(() -> invalido("La unidad de medida no existe"));
    }

    private static boolean mismoMonto(BigDecimal a, BigDecimal b) {
        return a == null ? b == null : b != null && a.compareTo(b) == 0;
    }

    private static UUID usuarioActual() {
        return UsuarioAutenticado.actual().map(UsuarioAutenticado::getId).orElse(null);
    }

    private static ResponseStatusException conflicto(String mensaje) {
        return new ResponseStatusException(HttpStatus.CONFLICT, mensaje);
    }

    private static ResponseStatusException invalido(String mensaje) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, mensaje);
    }
}
