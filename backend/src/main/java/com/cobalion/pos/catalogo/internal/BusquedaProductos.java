package com.cobalion.pos.catalogo.internal;

import com.cobalion.pos.catalogo.internal.CatalogoDtos.ProductoFila;
import com.cobalion.pos.compartido.Pagina;
import com.cobalion.pos.compartido.TextoBusqueda;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Búsqueda difusa de productos con pg_trgm sobre {@code texto_busqueda} (sku + nombre + marca + códigos,
 * en minúsculas y sin acentos). Cada palabra de la consulta debe aparecer tal cual o parecerse a una
 * palabra del producto ("rotomartio" encuentra "rotomartillo"). Primero van las coincidencias exactas
 * de SKU o código de barras (lo que llega del escáner).
 */
@Component
class BusquedaProductos {

    /** Máximo de palabras que se toman de la consulta. */
    private static final int MAX_PALABRAS = 6;

    private static final String SELECT = """
            SELECT p.id, p.sku, p.nombre, p.marca, c.nombre AS categoria, u.codigo AS unidad,
                   p.precio_menudeo, p.precio_mayoreo, p.costo, p.activo
            FROM producto p
            JOIN unidad_medida u ON u.id = p.unidad_id
            LEFT JOIN categoria c ON c.id = p.categoria_id
            """;

    private final JdbcClient jdbc;

    BusquedaProductos(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    Pagina<ProductoFila> buscar(String consulta, boolean incluirInactivos, int pagina, int tamano) {
        Map<String, Object> params = new HashMap<>();
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        if (!incluirInactivos) {
            where.append(" AND p.activo");
        }

        List<String> palabras = TextoBusqueda.palabras(consulta).stream().limit(MAX_PALABRAS).toList();
        String orden = " ORDER BY p.nombre, p.sku";
        if (!palabras.isEmpty()) {
            String exacto = consulta.strip();
            params.put("exacto", exacto);
            String esExacto = "(upper(p.sku) = upper(:exacto) OR EXISTS (SELECT 1 FROM producto_codigo_barras cb"
                    + " WHERE cb.producto_id = p.id AND cb.codigo = :exacto))";

            List<String> condiciones = new ArrayList<>();
            List<String> similitudes = new ArrayList<>();
            for (int i = 0; i < palabras.size(); i++) {
                String palabra = palabras.get(i);
                params.put("p" + i, palabra);
                params.put("l" + i, "%" + escaparLike(palabra) + "%");
                condiciones.add("(p.texto_busqueda LIKE :l" + i + " OR CAST(:p" + i + " AS text) <% p.texto_busqueda)");
                similitudes.add("word_similarity(CAST(:p" + i + " AS text), p.texto_busqueda)");
            }
            where.append(" AND (").append(esExacto).append(" OR (").append(String.join(" AND ", condiciones))
                    .append("))");
            orden = " ORDER BY CASE WHEN " + esExacto + " THEN 0 ELSE 1 END, ("
                    + String.join(" + ", similitudes) + ") DESC, p.nombre, p.sku";
        }

        long total = jdbc.sql("SELECT count(*) FROM producto p" + where).params(params).query(Long.class).single();

        params.put("limite", tamano);
        params.put("desplazamiento", (long) pagina * tamano);
        List<ProductoFila> filas = jdbc.sql(SELECT + where + orden + " LIMIT :limite OFFSET :desplazamiento")
                .params(params)
                .query((rs, n) -> new ProductoFila(
                        rs.getObject("id", java.util.UUID.class),
                        rs.getString("sku"),
                        rs.getString("nombre"),
                        rs.getString("marca"),
                        rs.getString("categoria"),
                        rs.getString("unidad"),
                        rs.getBigDecimal("precio_menudeo"),
                        rs.getBigDecimal("precio_mayoreo"),
                        rs.getBigDecimal("costo"),
                        rs.getBoolean("activo")))
                .list();
        return new Pagina<>(filas, total, pagina, tamano);
    }

    private static String escaparLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
