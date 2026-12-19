package com.cobalion.pos.catalogo.internal;

import com.cobalion.pos.catalogo.internal.CatalogoDtos.CodigoDto;
import com.cobalion.pos.catalogo.internal.CatalogoDtos.EtiquetaRequest;
import com.cobalion.pos.catalogo.internal.CatalogoDtos.ProductoProveedorRequest;
import com.cobalion.pos.catalogo.internal.CatalogoDtos.ProductoRequest;
import com.cobalion.pos.catalogo.internal.CatalogoDtos.ProveedorRequest;
import com.cobalion.pos.catalogo.internal.PlanOdoo.Accion;
import com.cobalion.pos.catalogo.internal.PlanOdoo.Fila;
import jakarta.persistence.EntityManager;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.web.server.ResponseStatusException;

/**
 * Carga el plan de {@link PlanOdoo} con el mismo servicio que usa la pantalla (mismas validaciones y bitácora), todo en
 * una transacción. Simular hace exactamente lo mismo y al final lo revierte. Un producto ya importado se salta.
 */
@Component
class ImportadorOdoo {

    static final String ETIQUETA_FACTURA = "Sobreprecio al facturar";

    record Resultado(int cargados, int yaEstaban, BigDecimal porcentajeFactura, List<String> avisos,
            List<String> errores) {
    }

    private final CatalogoService catalogo;
    private final ProveedorService proveedorService;
    private final EtiquetaService etiquetaService;
    private final ProductoRepository productos;
    private final CategoriaRepository categorias;
    private final ProveedorRepository proveedores;
    private final EtiquetaRepository etiquetas;
    private final UnidadMedidaRepository unidades;
    private final EntityManager em;
    private final Validator validador;

    ImportadorOdoo(CatalogoService catalogo, ProveedorService proveedorService, EtiquetaService etiquetaService,
            ProductoRepository productos, CategoriaRepository categorias, ProveedorRepository proveedores,
            EtiquetaRepository etiquetas, UnidadMedidaRepository unidades, EntityManager em, Validator validador) {
        this.catalogo = catalogo;
        this.proveedorService = proveedorService;
        this.etiquetaService = etiquetaService;
        this.productos = productos;
        this.categorias = categorias;
        this.proveedores = proveedores;
        this.etiquetas = etiquetas;
        this.unidades = unidades;
        this.em = em;
        this.validador = validador;
    }

    /** Con errores no se guarda nada. */
    @Transactional
    Resultado ejecutar(List<Fila> filas, boolean guardar) {
        List<String> avisos = new ArrayList<>();
        List<String> errores = new ArrayList<>();
        Map<Integer, Fila> porId = filas.stream().collect(Collectors.toMap(f -> f.id, Function.identity()));
        Map<Integer, List<Fila>> absorbidos = new HashMap<>();
        for (Fila f : filas) {
            if (f.accion != Accion.FUSIONAR) {
                continue;
            }
            Fila destino = porId.get(f.destino);
            if (destino == null || !destino.seCarga()) {
                errores.add(f.id + " " + f.nombre + ": el destino " + f.destino + " no existe o no se importa");
            } else {
                absorbidos.computeIfAbsent(destino.id, _ -> new ArrayList<>()).add(f);
            }
        }

        BigDecimal porcentaje = porcentajeMasComun(filas, porId);
        UUID etiqueta = porcentaje == null ? null : etiqueta(porcentaje, avisos);
        Map<String, UUID> unidadPorCodigo = new HashMap<>();
        unidades.findByActivaTrueOrderByNombre().forEach(u -> unidadPorCodigo.put(u.getCodigo(), u.getId()));
        Map<String, UUID> idCategoria = new HashMap<>();
        Map<String, UUID> idProveedor = new HashMap<>();

        int cargados = 0;
        int yaEstaban = 0;
        for (Fila f : filas) {
            if (!f.seCarga()) {
                continue;
            }
            if (productos.existsByLegacyOdooId(f.id)) {
                yaEstaban++;
                continue;
            }
            List<Fila> otros = absorbidos.getOrDefault(f.id, List.of());
            UUID unidad = unidadPorCodigo.get(f.unidad);
            if (unidad == null) {
                errores.add(f.id + " " + f.nombre + ": no existe la unidad '" + f.unidad + "'");
                continue;
            }
            UUID categoria = f.categoria == null ? null
                    : idCategoria.computeIfAbsent(f.categoria.toLowerCase(Locale.ROOT), _ -> categoria(f.categoria));
            // Al simular no se gasta el consecutivo FER-: las secuencias no se revierten.
            String sku = guardar ? null : "SIM-" + f.id;
            ProductoRequest req = new ProductoRequest(sku, f.nombre, null, f.marca, categoria, unidad, f.claveSat,
                    f.precio, null, f.costo, codigos(f, otros), List.of(), null,
                    etiqueta != null && otros.stream().anyMatch(o -> o.facturado) ? List.of(etiqueta) : List.of(),
                    compras(f, otros, unidad, idProveedor), f.accion == Accion.IMPORTAR, null);
            String invalido = validador.validate(req).stream().map(v -> v.getPropertyPath() + " " + v.getMessage())
                    .sorted().collect(Collectors.joining("; "));
            if (!invalido.isEmpty()) {
                errores.add(f.id + " " + f.nombre + ": " + invalido);
                continue;
            }
            try {
                catalogo.importar(req, f.id);
                cargados++;
            } catch (ResponseStatusException e) {
                errores.add(f.id + " " + f.nombre + ": " + e.getReason());
            }
            if (cargados % 50 == 0) {
                // Sin esto cada consulta vuelve a revisar todos los productos ya cargados.
                em.flush();
                em.clear();
            }
        }
        em.flush();
        if (!guardar || !errores.isEmpty()) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
        }
        return new Resultado(cargados, yaEstaban, porcentaje, avisos, errores);
    }

    /** Entre los pares "X" / "X FACTURADO"; null si no hay ninguno con sobreprecio. */
    private static BigDecimal porcentajeMasComun(List<Fila> filas, Map<Integer, Fila> porId) {
        return filas.stream().filter(f -> f.facturado && f.accion == Accion.FUSIONAR && porId.containsKey(f.destino))
                .map(f -> PlanOdoo.sobreprecio(f, porId.get(f.destino))).filter(p -> p.signum() > 0)
                .collect(Collectors.groupingBy(Function.identity(), LinkedHashMap::new, Collectors.counting()))
                .entrySet().stream().max(Comparator.comparing(Map.Entry<BigDecimal, Long>::getValue))
                .map(Map.Entry::getKey).orElse(null);
    }

    private UUID etiqueta(BigDecimal porcentaje, List<String> avisos) {
        return etiquetas.findByNombreIgnoreCase(ETIQUETA_FACTURA).map(e -> {
            if (e.getPorcentajeFactura() == null || e.getPorcentajeFactura().compareTo(porcentaje) != 0) {
                avisos.add("La etiqueta '" + ETIQUETA_FACTURA + "' ya existe con " + e.getPorcentajeFactura()
                        + " %; en Odoo es " + porcentaje + " %. No se cambió.");
            }
            return e.getId();
        }).orElseGet(() -> etiquetaService.crear(new EtiquetaRequest(ETIQUETA_FACTURA, porcentaje, true, null)).id());
    }

    private UUID categoria(String nombre) {
        return categorias.findByNombreIgnoreCase(nombre).map(Categoria::getId)
                .orElseGet(() -> catalogo.crearCategoria(nombre).id());
    }

    private static List<CodigoDto> codigos(Fila f, List<Fila> otros) {
        List<CodigoDto> codigos = new ArrayList<>();
        List<Fila> todas = new ArrayList<>(otros);
        todas.addFirst(f);
        for (Fila o : todas) {
            if (o.barras != null) {
                codigos.add(new CodigoDto(TipoCodigo.BARRAS, o.barras));
            }
            if (o.codigoReferencia != null) {
                codigos.add(new CodigoDto(TipoCodigo.REFERENCIA, o.codigoReferencia));
            }
        }
        return codigos;
    }

    /** En Odoo la unidad de compra siempre es la de venta: contiene 1. */
    private List<ProductoProveedorRequest> compras(Fila f, List<Fila> otros, UUID unidad, Map<String, UUID> ids) {
        Map<UUID, ProductoProveedorRequest> compras = new LinkedHashMap<>();
        List<Fila> todas = new ArrayList<>(otros);
        todas.addFirst(f);
        for (Fila o : todas) {
            if (o.proveedor == null || o.facturado) {
                continue;
            }
            UUID proveedor = ids.computeIfAbsent(o.proveedor, n -> proveedores.findByNombreIgnoreCase(n)
                    .map(Proveedor::getId)
                    .orElseGet(() -> proveedorService.crear(new ProveedorRequest(n, null, true, null)).id()));
            compras.putIfAbsent(proveedor,
                    new ProductoProveedorRequest(proveedor, null, unidad, BigDecimal.ONE, o.costo));
        }
        return List.copyOf(compras.values());
    }
}
