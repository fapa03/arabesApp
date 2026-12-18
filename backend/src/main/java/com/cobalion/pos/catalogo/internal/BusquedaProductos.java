package com.cobalion.pos.catalogo.internal;

import com.cobalion.pos.catalogo.internal.CatalogoDtos.PresentacionEncontrada;
import com.cobalion.pos.catalogo.internal.CatalogoDtos.ProductoFila;
import com.cobalion.pos.compartido.Pagina;
import com.cobalion.pos.compartido.TextoBusqueda;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Búsqueda difusa de productos con pg_trgm sobre {@code texto_busqueda} (sku + nombre + marca + códigos,
 * en minúsculas y sin acentos). Cada palabra de la consulta debe aparecer tal cual o parecerse a una
 * palabra del producto ("rotomartio" encuentra "rotomartillo"). Si la consulta es exactamente un SKU o
 * un código (de barras, referencia, de una presentación o de un proveedor), solo se devuelve esa coincidencia;
 * dos proveedores pueden usar el mismo código y entonces salen sus productos.
 */
@Component
class BusquedaProductos {

    /** Máximo de palabras que se toman de la consulta. */
    private static final int MAX_PALABRAS = 6;

    /** Parecido mínimo (strict_word_similarity de pg_trgm) para aceptar una palabra con errores. */
    private static final double UMBRAL_PARECIDO = 0.45;

    private static final Pattern DIGITO = Pattern.compile("\\d");

    /** Si el producto tiene varias etiquetas con regla cuenta la más alta: no se suman. */
    private static final String PORCENTAJE_FACTURA = """
            (SELECT max(r.porcentaje_factura) FROM producto_etiqueta pe
                JOIN etiqueta e ON e.id = pe.etiqueta_id AND e.activa
                JOIN regla_precio r ON r.etiqueta_id = e.id
                WHERE pe.producto_id = p.id) AS porcentaje_factura
            """;

    private static final String SELECT = """
            SELECT p.id, p.sku, p.nombre, p.marca, c.nombre AS categoria, u.codigo AS unidad,
                   p.precio_menudeo, p.precio_mayoreo, p.costo, p.activo,
                   p.mayoreo_desde,
                   """ + PORCENTAJE_FACTURA + """
            FROM producto p
            JOIN unidad_medida u ON u.id = p.unidad_id
            LEFT JOIN categoria c ON c.id = p.categoria_id
            """;

    private static final String COINCIDENCIA_EXACTA = """
             WHERE (upper(p.sku) = upper(:exacto)
                OR p.id IN (SELECT producto_id FROM producto_codigo WHERE upper(codigo) = upper(:exacto))
                OR p.id IN (SELECT producto_id FROM presentacion WHERE upper(codigo_barras) = upper(:exacto))
                OR p.id IN (SELECT producto_id FROM producto_proveedor WHERE upper(codigo) = upper(:exacto)))
            """;

    private static final String PARTE_DE_REFERENCIA = """
             WHERE p.id IN (SELECT producto_id FROM producto_codigo WHERE tipo = 'REFERENCIA'
                AND upper(:exacto) = ANY (regexp_split_to_array(upper(codigo), '\\s+/\\s+')))
            """;

    /** Partes más cortas ("12", "8N") se dejan a la búsqueda normal para no tapar medidas y calibres. */
    private static final int MIN_PARTE_REFERENCIA = 3;

    private final JdbcClient jdbc;

    BusquedaProductos(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    Pagina<ProductoFila> buscar(String consulta, boolean incluirInactivos, int pagina, int tamano) {
        String filtroActivo = incluirInactivos ? "" : " AND p.activo";
        String exacto = consulta == null ? "" : consulta.strip();
        if (exacto.isEmpty()) {
            return consultar(" WHERE 1 = 1" + filtroActivo, " ORDER BY p.nombre, p.sku", new HashMap<>(), pagina,
                    tamano);
        }

        // 1) Lo que llega del escáner o un SKU o código tecleado completo: solo la coincidencia exacta.
        exacto = CodigoProducto.limpiar(exacto);
        Map<String, Object> params = new HashMap<>();
        params.put("exacto", exacto);
        Pagina<ProductoFila> exactos = consultar(COINCIDENCIA_EXACTA + filtroActivo, " ORDER BY p.nombre", params, pagina,
                tamano);
        if (exactos.total() > 0) {
            return conPresentacion(exactos, exacto);
        }
        // Una parte de la referencia ("46050" de "P727 / 46050 / CAB-8N") puede repetirse: salen todos.
        if (exacto.length() >= MIN_PARTE_REFERENCIA) {
            Pagina<ProductoFila> porParte = consultar(PARTE_DE_REFERENCIA + filtroActivo, " ORDER BY p.nombre, p.sku",
                    params, pagina, tamano);
            if (porParte.total() > 0) {
                return porParte;
            }
        }

        // 2) Búsqueda difusa: cada palabra debe aparecer tal cual o parecerse a una palabra del producto.
        //    Las palabras con números (medidas, códigos) no se comparan por parecido: 1/2 no es 1/4.
        List<String> palabras = TextoBusqueda.palabras(consulta).stream().limit(MAX_PALABRAS).toList();
        if (palabras.isEmpty()) {
            return new Pagina<>(List.of(), 0, pagina, tamano);
        }
        params = new HashMap<>();
        List<String> condiciones = new ArrayList<>();
        List<String> similitudes = new ArrayList<>();
        for (int i = 0; i < palabras.size(); i++) {
            String palabra = palabras.get(i);
            if (DIGITO.matcher(palabra).find()) {
                // El número debe estar completo: "12" encuentra "calibre 12" pero no "7501200...".
                params.put("r" + i, "(^|[^0-9])" + escaparRegex(palabra) + "([^0-9]|$)");
                condiciones.add("p.texto_busqueda ~ :r" + i);
            } else {
                params.put("l" + i, "%" + escaparLike(palabra) + "%");
                params.put("p" + i, palabra);
                // Parecido contra palabras completas: "cable" no debe encontrar "ajustable".
                condiciones.add("(p.texto_busqueda LIKE :l" + i + " OR CAST(:p" + i + " AS text) <<% p.texto_busqueda)");
                similitudes.add("strict_word_similarity(CAST(:p" + i + " AS text), p.texto_busqueda)");
            }
        }
        String orden = similitudes.isEmpty() ? " ORDER BY p.nombre, p.sku"
                : " ORDER BY (" + String.join(" + ", similitudes) + ") DESC, p.nombre, p.sku";
        // Umbral de parecido solo para esta transacción (el de fábrica, 0.5, deja fuera "cemnto" → "cemento").
        jdbc.sql("SELECT set_config('pg_trgm.strict_word_similarity_threshold', :umbral, true)")
                .param("umbral", String.valueOf(UMBRAL_PARECIDO)).query(String.class).single();
        return consultar(" WHERE " + String.join(" AND ", condiciones) + filtroActivo, orden, params, pagina, tamano);
    }

    private Pagina<ProductoFila> consultar(String where, String orden, Map<String, Object> params, int pagina,
            int tamano) {
        long total = jdbc.sql("SELECT count(*) FROM producto p" + where).params(params).query(Long.class).single();
        params.put("limite", tamano);
        params.put("desplazamiento", (long) pagina * tamano);
        List<ProductoFila> filas = jdbc.sql(SELECT + where + orden + " LIMIT :limite OFFSET :desplazamiento")
                .params(params)
                .query((rs, n) -> new ProductoFila(
                        rs.getObject("id", UUID.class),
                        rs.getString("sku"),
                        rs.getString("nombre"),
                        rs.getString("marca"),
                        rs.getString("categoria"),
                        rs.getString("unidad"),
                        rs.getBigDecimal("precio_menudeo"),
                        rs.getBigDecimal("precio_mayoreo"),
                        rs.getBigDecimal("costo"),
                        rs.getBoolean("activo"),
                        rs.getBigDecimal("mayoreo_desde") == null ? null
                                : CatalogoDtos.cantidad(rs.getBigDecimal("mayoreo_desde")),
                        precioFactura(rs.getBigDecimal("precio_menudeo"), rs.getBigDecimal("porcentaje_factura")),
                        null))
                .list();
        return new Pagina<>(filas, total, pagina, tamano);
    }

    /** Si lo escaneado es el código de una presentación (la caja), la agrega a la fila de su producto. */
    private Pagina<ProductoFila> conPresentacion(Pagina<ProductoFila> pagina, String codigo) {
        Map<UUID, PresentacionEncontrada> porProducto = new HashMap<>();
        jdbc.sql("""
                SELECT pr.id, pr.producto_id, u.codigo AS unidad, pr.factor,
                       coalesce(pr.precio, round(p.precio_menudeo * pr.factor, 2)) AS precio,
                       """ + PORCENTAJE_FACTURA + """
                FROM presentacion pr
                JOIN producto p ON p.id = pr.producto_id
                JOIN unidad_medida u ON u.id = pr.unidad_id
                WHERE upper(pr.codigo_barras) = upper(:codigo)
                """).param("codigo", codigo)
                .query(rs -> {
                    porProducto.put(rs.getObject("producto_id", UUID.class), new PresentacionEncontrada(
                            rs.getObject("id", UUID.class), rs.getString("unidad"),
                            CatalogoDtos.cantidad(rs.getBigDecimal("factor")), rs.getBigDecimal("precio"),
                            precioFactura(rs.getBigDecimal("precio"), rs.getBigDecimal("porcentaje_factura"))));
                });
        return new Pagina<>(pagina.elementos().stream().map(f -> f.con(porProducto.get(f.id()))).toList(),
                pagina.total(), pagina.pagina(), pagina.tamano());
    }

    private static BigDecimal precioFactura(BigDecimal precio, BigDecimal porcentaje) {
        return porcentaje == null ? null : ReglaPrecio.conSobreprecio(precio, porcentaje);
    }

    private static String escaparRegex(String s) {
        return s.replaceAll("([^\\p{Alnum}])", "\\\\$1");
    }

    private static String escaparLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
