package com.cobalion.pos.catalogo.internal;

import com.cobalion.pos.auditoria.Bitacora;
import com.cobalion.pos.catalogo.internal.CatalogoDtos.CategoriaDto;
import com.cobalion.pos.catalogo.internal.CatalogoDtos.ProductoDetalle;
import com.cobalion.pos.catalogo.internal.CatalogoDtos.ProductoFila;
import com.cobalion.pos.catalogo.internal.CatalogoDtos.ProductoRequest;
import com.cobalion.pos.catalogo.internal.CatalogoDtos.UnidadDto;
import com.cobalion.pos.compartido.Pagina;
import com.cobalion.pos.identidad.UsuarioAutenticado;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
class CatalogoService {

    private final ProductoRepository productos;
    private final CategoriaRepository categorias;
    private final UnidadMedidaRepository unidades;
    private final BusquedaProductos busqueda;
    private final Bitacora bitacora;
    private final String prefijoSku;

    CatalogoService(ProductoRepository productos, CategoriaRepository categorias, UnidadMedidaRepository unidades,
            BusquedaProductos busqueda, Bitacora bitacora,
            @Value("${app.catalogo.prefijo-sku:PRD}") String prefijoSku) {
        this.productos = productos;
        this.categorias = categorias;
        this.unidades = unidades;
        this.busqueda = busqueda;
        this.bitacora = bitacora;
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
        String sku = req.sku() == null || req.sku().isBlank() ? nuevoSku() : req.sku().strip().toUpperCase(Locale.ROOT);
        if (productos.existsBySkuIgnoreCase(sku)) {
            throw conflicto("Ya existe un producto con el SKU " + sku);
        }
        Producto p = new Producto(sku, req.nombre(), unidad(req.unidadId()), req.claveSat(), req.precioMenudeo());
        aplicar(p, req, conCosto);
        productos.save(p);
        bitacora.registrar("PRODUCTO_CREADO", usuarioActual(), "producto", p.getId(),
                "{\"sku\":\"%s\",\"precioMenudeo\":\"%s\"}".formatted(sku, p.getPrecioMenudeo()));
        return ProductoDetalle.de(p, conCosto);
    }

    @Transactional
    ProductoDetalle actualizar(UUID id, ProductoRequest req, boolean conCosto) {
        Producto p = buscarProducto(id);
        if (req.version() == null || !req.version().equals(p.getVersion())) {
            throw conflicto("Alguien más modificó este producto. Vuelve a cargarlo.");
        }
        BigDecimal menudeoAntes = p.getPrecioMenudeo();
        BigDecimal mayoreoAntes = p.getPrecioMayoreo();
        p.clasificar(unidad(req.unidadId()), req.claveSat());
        aplicar(p, req, conCosto);
        productos.saveAndFlush(p);
        if (!mismoMonto(menudeoAntes, p.getPrecioMenudeo()) || !mismoMonto(mayoreoAntes, p.getPrecioMayoreo())) {
            bitacora.registrar("PRECIO_CAMBIADO", usuarioActual(), "producto", p.getId(),
                    "{\"sku\":\"%s\",\"menudeo\":[\"%s\",\"%s\"],\"mayoreo\":[\"%s\",\"%s\"]}".formatted(
                            p.getSku(), menudeoAntes, p.getPrecioMenudeo(), mayoreoAntes, p.getPrecioMayoreo()));
        }
        return ProductoDetalle.de(p, conCosto);
    }

    private void aplicar(Producto p, ProductoRequest req, boolean conCosto) {
        Categoria categoria = req.categoriaId() == null ? null
                : categorias.findById(req.categoriaId()).orElseThrow(() -> invalido("La categoría no existe"));
        p.describir(req.nombre(), req.descripcion(), req.marca(), categoria);
        p.cambiarPrecios(req.precioMenudeo(), req.precioMayoreo());
        if (conCosto) {
            // Quien no puede ver el costo tampoco lo puede cambiar: se conserva el que había.
            p.cambiarCosto(req.costo());
        }
        if (req.activo() != null) {
            p.activar(req.activo());
        }
        List<String> codigos = req.codigosBarras() == null ? List.of() : req.codigosBarras();
        for (String codigo : codigos) {
            if (productos.codigoBarrasEnUso(codigo.strip(), p.getVersion() == null ? null : p.getId())) {
                throw conflicto("El código de barras " + codigo.strip() + " ya está en otro producto");
            }
        }
        p.reemplazarCodigosBarras(codigos);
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
