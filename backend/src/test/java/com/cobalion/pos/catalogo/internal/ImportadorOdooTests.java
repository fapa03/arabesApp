package com.cobalion.pos.catalogo.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.cobalion.pos.TestcontainersConfiguration;
import com.cobalion.pos.catalogo.internal.ImportadorOdoo.Resultado;
import com.cobalion.pos.catalogo.internal.PlanOdoo.Accion;
import com.cobalion.pos.catalogo.internal.PlanOdoo.Fila;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/** Datos inventados con los mismos problemas que el export real (que nunca se sube al repo). */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ImportadorOdooTests {

    private static final String EXPORT = """
            ID,Nombre,Referencia interna,Código de barras,Precio de venta,Costo,Unidad de medida,UdM de compra,Tipo de producto,Activo,Se puede vender,Impuestos del cliente,Categoría de UNSPSC,Categoría del producto
            1,"MARTILLO  DE UÑA 16 OZ, TRUPER",P1 / 100 / MAR-16,7501206600016,100.00,60.00,Unidades,Unidades,Producto almacenable,VERDADERO,VERDADERO,16% ventas,27111600 Martillos,Ferreteria / PROVEEDOR UNO SA DE CV /  Martillos
            2,"7 METROS ARENA",,,"1,000.00",500.00,m³,m³,Producto almacenable,VERDADERO,VERDADERO,16% ventas,,All
            3,7 METROS ARENA FACTURADO,,,"1,160.00",0.00,m³,m³,Producto almacenable,VERDADERO,VERDADERO,16% ventas,,All
            4,",",,,0.00,0.00,Unidades,Unidades,Consumible,VERDADERO,VERDADERO,16% ventas,,All
            5,CODO 1/2,CODO-1/2,,10.00,3.00,Unidades,Unidades,Consumible,VERDADERO,VERDADERO,16% ventas,40172609 Acoples,Ferreteria / PROVEEDOR UNO / Tubos
            6,Codo 1/2*,codo-1/2,,10.00,4.00,Unidades,Unidades,Consumible,VERDADERO,VERDADERO,16% ventas,40172609 Acoples,Ferreteria / Proveedor Dos S.A. de C.V. / Tubos
            7,CABLE CALIBRE 8 VOLTECK,,38753323787,20.00,"1,500.00",Caja,Caja,Producto almacenable,VERDADERO,VERDADERO,16% ventas,26121600 Cables,Ferreteria / Volteck / Cables
            8,BOMBA CARA,,PLA'006,1.00,"2,500.00",Unidades,Unidades,Producto almacenable,VERDADERO,VERDADERO,0% ventas,40151500 Bombas,All
            ,,,,,,,,,,,16% ventas,,
            9,FLETE LOCAL,,,500.00,0.00,Unidad de servicio,Unidad de servicio,Consumible,VERDADERO,FALSO,,,All
            """;

    @Autowired
    ImportadorOdoo importador;

    @Autowired
    JdbcTemplate jdbc;

    private static Map<Integer, Fila> plan() {
        return PlanOdoo.analizar(CsvOdoo.leer(EXPORT)).stream().collect(Collectors.toMap(f -> f.id, Function.identity()));
    }

    @Test
    void elPlanLimpiaLosParchesDeOdoo() {
        Map<Integer, Fila> f = plan();

        assertThat(f).hasSize(9);
        Fila martillo = f.get(1);
        assertThat(martillo.nombre).isEqualTo("MARTILLO DE UÑA 16 OZ, TRUPER");
        assertThat(martillo.precio).isEqualByComparingTo("116.00");
        assertThat(martillo.marca).isEqualTo("Truper");
        assertThat(martillo.proveedor).isEqualTo("PROVEEDOR UNO");
        assertThat(martillo.categoria).isEqualTo("Martillos");
        assertThat(martillo.claveSat).isEqualTo("27111600");
        assertThat(martillo.motivos).isEmpty();

        assertThat(f.get(2).precio).isEqualByComparingTo("1160.00");
        assertThat(f.get(3).accion).isEqualTo(Accion.FUSIONAR);
        assertThat(f.get(3).destino).isEqualTo(2);
        assertThat(PlanOdoo.sobreprecio(f.get(3), f.get(2))).isEqualByComparingTo("16");
        assertThat(f.get(4).accion).isEqualTo(Accion.OMITIR);

        assertThat(f.get(5).motivos).contains("Posible duplicado de 6");
        assertThat(f.get(6).motivos).contains("Posible duplicado de 5", "Referencia repetida: se queda en 5");
        assertThat(f.get(6).proveedor).isEqualTo("PROVEEDOR DOS");

        assertThat(f.get(7).unidad).isEqualTo("M");
        assertThat(f.get(7).costo).isEqualByComparingTo("15");
        assertThat(f.get(7).barras).isEqualTo("038753323787");
        // Tenía 0 % y, en el renglón de abajo, 16 %.
        assertThat(f.get(8).precio).isEqualByComparingTo("1.16");
        assertThat(f.get(8).accion).isEqualTo(Accion.INACTIVO);
        assertThat(f.get(8).motivos).contains("Código de barras dudoso: PLA'006", "Costo mayor que el precio");
        assertThat(f.get(9).precio).isEqualByComparingTo("500.00");
        assertThat(f.get(9).accion).isEqualTo(Accion.INACTIVO);
    }

    @Test
    void elMismoCodigoSinSuCeroInicialYUnPrecioImposibleSeDetectan() {
        String encabezado = EXPORT.substring(0, EXPORT.indexOf('\n') + 1);
        List<Fila> f = PlanOdoo.analizar(CsvOdoo.leer(encabezado + """
                11,PEGAMENTO PVC,,038753323787,10.00,5.00,Unidades,Unidades,Consumible,VERDADERO,VERDADERO,16% ventas,,All
                12,CEMENTO PVC AZUL,,38753323787,10.00,5.00,Unidades,Unidades,Consumible,VERDADERO,VERDADERO,16% ventas,,All
                13,DISCO SIERRA,,,"7,501,206,652,503.00",125.00,Unidades,Unidades,Consumible,VERDADERO,VERDADERO,16% ventas,,All
                """));
        assertThat(f.get(1).barras).isNull();
        assertThat(f.get(1).motivos).contains("Código de barras repetido: se queda en 11");
        assertThat(f.get(2).accion).isEqualTo(Accion.INACTIVO);
        assertThat(f.get(2).precio).isEqualByComparingTo("0");
    }

    @Test
    void losNombresQueNoDicenNadaSeOmitenYLosPreciosCerradosSeRecuperan() {
        String encabezado = EXPORT.substring(0, EXPORT.indexOf('\n') + 1);
        List<Fila> f = PlanOdoo.analizar(CsvOdoo.leer(encabezado + """
                21,15027,,,1.00,0.00,Unidades,Unidades,Consumible,VERDADERO,VERDADERO,16% ventas,,All
                22,000,R-22,,6.90,4.00,Unidades,Unidades,Consumible,VERDADERO,VERDADERO,16% ventas,,All
                23,cpvc,,,0.00,0.00,Unidades,Unidades,Consumible,VERDADERO,VERDADERO,16% ventas,,All
                24,BOTAS,R-24,,0.00,90.00,Par,Par,Consumible,VERDADERO,VERDADERO,16% ventas,,All
                25,CABLES DE PRUEBA,,,64.66,30.00,Juego,Juego,Consumible,VERDADERO,VERDADERO,16% ventas,,All
                26,PIJA,,,0.68,0.02,Unidades,Unidades,Consumible,VERDADERO,VERDADERO,16% ventas,,All
                """));
        assertThat(f).extracting(x -> x.accion).containsExactly(Accion.OMITIR, Accion.OMITIR, Accion.OMITIR,
                Accion.INACTIVO, Accion.IMPORTAR, Accion.IMPORTAR);
        assertThat(f.get(1).motivos).contains("Basura: sin nombre, pero tiene código o precio");
        assertThat(f.get(4).precio).isEqualByComparingTo("75.00");
        assertThat(f.get(5).precio).isEqualByComparingTo("0.79");
    }

    @Test
    void simularNoGuardaNadaYCargarEsRepetible(@TempDir Path carpeta) throws Exception {
        // Como lo exporta Odoo: Windows-1252.
        Path export = carpeta.resolve("export.csv");
        Files.write(export, EXPORT.getBytes(Charset.forName("windows-1252")));
        List<Integer> antes = conteos();

        Path simulado = new ImportarOdooComando(importador, export.toString(), "", false).ejecutar();
        assertThat(conteos()).isEqualTo(antes);
        assertThat(simulado.resolve("resumen.md")).content().contains("Simulación", "Entran al catálogo: 7", "16.00 %");

        // Se corrige el reporte: los dos codos son el mismo producto y la bomba cuesta 3,500.
        Path productos = simulado.resolve("productos.csv");
        String texto = Files.readString(productos);
        assertThat(texto).contains("\"6\",\"IMPORTAR\",\"\"").contains("\"1.00\",\"1.16\"");
        Files.writeString(productos, texto.replace("\"6\",\"IMPORTAR\",\"\"", "\"6\",\"FUSIONAR\",\"5\"")
                .replace("\"8\",\"INACTIVO\"", "\"8\",\"IMPORTAR\"").replace("\"1.00\",\"1.16\"", "\"1.00\",\"3,500.00\""));

        List<Fila> filas = PlanOdoo.analizar(CsvOdoo.leer(export));
        PlanOdoo.aplicarDecisiones(filas, CsvOdoo.leer(productos));
        Resultado carga = importador.ejecutar(filas, true);
        assertThat(carga.errores()).isEmpty();
        assertThat(carga.cargados()).isEqualTo(6);

        assertThat(jdbc.queryForList("""
                SELECT v.nombre || ':' || pp.ultimo_costo FROM producto p
                JOIN producto_proveedor pp ON pp.producto_id = p.id JOIN proveedor v ON v.id = pp.proveedor_id
                WHERE p.legacy_odoo_id = 5 ORDER BY 1
                """, String.class)).containsExactly("PROVEEDOR DOS:4.00", "PROVEEDOR UNO:3.00");
        assertThat(jdbc.queryForObject("""
                SELECT p.precio_menudeo || ' ' || r.porcentaje_factura FROM producto p
                JOIN producto_etiqueta pe ON pe.producto_id = p.id JOIN regla_precio r ON r.etiqueta_id = pe.etiqueta_id
                WHERE p.legacy_odoo_id = 2
                """, String.class)).isEqualTo("1160.00 16.00");
        assertThat(jdbc.queryForObject("""
                SELECT sku ~ '^FER-[0-9]{6}$' AND activo AND precio_menudeo = 3500 FROM producto WHERE legacy_odoo_id = 8
                """, Boolean.class)).isTrue();

        List<Integer> despues = conteos();
        Resultado otraVez = importador.ejecutar(filas, true);
        assertThat(otraVez.cargados()).isZero();
        assertThat(otraVez.yaEstaban()).isEqualTo(6);
        assertThat(conteos()).isEqualTo(despues);
    }

    @Test
    void conUnErrorNoSeGuardaNada() {
        String encabezado = EXPORT.substring(0, EXPORT.indexOf('\n') + 1);
        List<Fila> filas = PlanOdoo.analizar(CsvOdoo.leer(encabezado + """
                101,CINCEL PLANO,CIN-1,,50.00,30.00,Unidades,Unidades,Consumible,VERDADERO,VERDADERO,16% ventas,,Ferreteria / PROVEEDOR TRES / Cinceles
                102,CINCEL DE PUNTA,CIN-2,,50.00,30.00,Unidades,Unidades,Consumible,VERDADERO,VERDADERO,16% ventas,,All
                """));
        filas.getLast().unidad = "NOEXISTE";
        List<Integer> antes = conteos();

        Resultado r = importador.ejecutar(filas, true);

        assertThat(r.errores()).singleElement().asString().contains("102", "NOEXISTE");
        assertThat(conteos()).isEqualTo(antes);
    }

    private List<Integer> conteos() {
        return List.of("producto", "categoria", "proveedor", "etiqueta", "auditoria").stream()
                .map(t -> jdbc.queryForObject("SELECT count(*) FROM " + t, Integer.class)).toList();
    }
}
