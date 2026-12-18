package com.cobalion.pos.catalogo.internal;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Solo en el perfil {@code dev}: si el catálogo está vacío, carga productos de ejemplo de ferretería
 * para poder probar la búsqueda y hacer demos sin datos reales. Nunca corre en producción.
 */
@Component
@Profile("dev")
class CatalogoDemo implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CatalogoDemo.class);

    /** categoría, nombre, marca, unidad, precio menudeo, precio mayoreo, costo, código de barras. */
    private record Ejemplo(String categoria, String nombre, String marca, String unidad, String menudeo,
            String mayoreo, String costo, String codigo) {
    }

    private static final List<Ejemplo> EJEMPLOS = List.of(
            new Ejemplo("Herramienta eléctrica", "Rotomartillo SDS plus 800 W", "Truper", "PZA", "1899.00", "1749.00", "1350.00", "7501206612345"),
            new Ejemplo("Herramienta eléctrica", "Taladro percutor 1/2\" 650 W", "Truper", "PZA", "1199.00", "1099.00", "820.00", "7501206612352"),
            new Ejemplo("Herramienta eléctrica", "Esmeriladora angular 4-1/2\" 700 W", "Makita", "PZA", "1450.00", "1350.00", "1010.00", "0088381123456"),
            new Ejemplo("Herramienta eléctrica", "Sierra circular 7-1/4\" 1400 W", "DeWalt", "PZA", "2899.00", null, "2150.00", "0028877123456"),
            new Ejemplo("Herramienta eléctrica", "Disco de corte para metal 4-1/2\"", "Austromex", "PZA", "28.00", "24.00", "15.50", "7501036612340"),
            new Ejemplo("Herramienta manual", "Martillo de uña 16 oz mango fibra de vidrio", "Truper", "PZA", "189.00", "169.00", "118.00", "7501206600014"),
            new Ejemplo("Herramienta manual", "Desarmador de cruz Phillips #2 x 6\"", "Pretul", "PZA", "45.00", "39.00", "24.00", "7501206600021"),
            new Ejemplo("Herramienta manual", "Pinza de electricista 8\"", "Truper", "PZA", "219.00", "199.00", "140.00", "7501206600038"),
            new Ejemplo("Herramienta manual", "Llave perica ajustable 10\"", "Urrea", "PZA", "289.00", "265.00", "190.00", "7501200100045"),
            new Ejemplo("Herramienta manual", "Flexómetro 5 m x 19 mm", "Truper", "PZA", "119.00", "105.00", "68.00", "7501206600052"),
            new Ejemplo("Herramienta manual", "Nivel de aluminio 24\"", "Pretul", "PZA", "165.00", "149.00", "98.00", "7501206600069"),
            new Ejemplo("Herramienta manual", "Segueta con arco 12\"", "Truper", "PZA", "135.00", null, "82.00", "7501206600076"),
            new Ejemplo("Tornillería", "Tornillo para tablaroca 6 x 1\" punta fina", "Fiero", "CAJA", "85.00", "75.00", "48.00", "7501206700011"),
            new Ejemplo("Tornillería", "Taquete de plástico 1/4\" (100 piezas)", "Fischer", "PAQ", "49.00", "42.00", "26.00", "7501206700028"),
            new Ejemplo("Tornillería", "Clavo estándar 2-1/2\"", null, "KG", "42.00", "38.00", "27.00", null),
            new Ejemplo("Tornillería", "Pija para lámina 1/4 x 1\" con rondana", "Fiero", "CAJA", "165.00", "149.00", "98.00", "7501206700035"),
            new Ejemplo("Tornillería", "Ancla expansiva 3/8 x 3\"", "Hilti", "PZA", "18.50", "16.00", "9.80", null),
            new Ejemplo("Plomería", "Tubo PVC hidráulico 1/2\" x 6 m", "Rotoplas", "PZA", "89.00", "79.00", "55.00", "7501234500012"),
            new Ejemplo("Plomería", "Codo PVC 90° 1/2\"", "Rotoplas", "PZA", "6.50", "5.50", "3.10", "7501234500029"),
            new Ejemplo("Plomería", "Tubería de cobre tipo M 1/2\"", "Nacobre", "M", "98.00", "92.00", "71.00", null),
            new Ejemplo("Plomería", "Llave de paso esfera 1/2\"", "Urrea", "PZA", "149.00", "135.00", "88.00", "7501200100052"),
            new Ejemplo("Plomería", "Cinta teflón 1/2\" x 10 m", "Truper", "PZA", "12.00", "10.00", "5.20", "7501206600083"),
            new Ejemplo("Plomería", "Pegamento para PVC 250 ml", "Tangit", "PZA", "119.00", "109.00", "74.00", "7501234500036"),
            new Ejemplo("Electricidad", "Cable THW calibre 12 rojo", "Condumex", "M", "16.50", "14.90", "11.20", null),
            new Ejemplo("Electricidad", "Cable THW calibre 12 rollo 100 m", "Condumex", "ROLLO", "1490.00", "1390.00", "1080.00", "7501045600019"),
            new Ejemplo("Electricidad", "Contacto dúplex polarizado blanco", "Bticino", "PZA", "59.00", "52.00", "33.00", "7501045600026"),
            new Ejemplo("Electricidad", "Apagador sencillo blanco", "Bticino", "PZA", "45.00", "39.00", "24.50", "7501045600033"),
            new Ejemplo("Electricidad", "Foco LED 9 W luz de día", "Philips", "PZA", "39.00", "33.00", "19.00", "8710103900012"),
            new Ejemplo("Electricidad", "Cinta de aislar negra 19 mm x 18 m", "3M", "PZA", "35.00", "30.00", "17.50", "0051131900015"),
            new Ejemplo("Electricidad", "Centro de carga 2 polos", "Square D", "PZA", "389.00", "359.00", "260.00", "7501045600040"),
            new Ejemplo("Pintura", "Pintura vinílica blanca 19 L", "Comex", "PZA", "1650.00", "1550.00", "1180.00", "7501100200017"),
            new Ejemplo("Pintura", "Esmalte alquidálico negro 1 L", "Comex", "L", "245.00", "225.00", "160.00", null),
            new Ejemplo("Pintura", "Brocha de cerda natural 3\"", "Perfect", "PZA", "55.00", "48.00", "29.00", "7501100200024"),
            new Ejemplo("Pintura", "Rodillo para pintar 9\" con felpa", "Perfect", "PZA", "119.00", "105.00", "70.00", "7501100200031"),
            new Ejemplo("Pintura", "Thinner estándar 1 L", null, "L", "48.00", "42.00", "28.00", null),
            new Ejemplo("Construcción", "Cemento gris 50 kg", "Cemex", "BULTO", "245.00", "232.00", "205.00", null),
            new Ejemplo("Construcción", "Mortero 50 kg", "Cemex", "BULTO", "195.00", "184.00", "160.00", null),
            new Ejemplo("Construcción", "Arena de río", null, "M3", "520.00", "480.00", "360.00", null),
            new Ejemplo("Construcción", "Grava 3/4\"", null, "M3", "560.00", "520.00", "390.00", null),
            new Ejemplo("Construcción", "Varilla corrugada 3/8\" x 12 m", "Deacero", "PZA", "185.00", "175.00", "150.00", null),
            new Ejemplo("Construcción", "Block de concreto 12 x 20 x 40", null, "PZA", "16.50", "15.00", "11.80", null),
            new Ejemplo("Jardinería", "Manguera reforzada 1/2\" x 15 m", "Truper", "PZA", "289.00", "265.00", "185.00", "7501206600090"),
            new Ejemplo("Jardinería", "Pala cuadrada mango de madera", "Truper", "PZA", "259.00", "239.00", "170.00", "7501206600106"),
            new Ejemplo("Jardinería", "Carretilla 5 pies cúbicos llanta neumática", "Truper", "PZA", "1290.00", "1190.00", "910.00", "7501206600113"));

    private final ProductoRepository productos;
    private final CategoriaRepository categorias;
    private final UnidadMedidaRepository unidades;
    private final CatalogoService catalogo;

    CatalogoDemo(ProductoRepository productos, CategoriaRepository categorias, UnidadMedidaRepository unidades,
            CatalogoService catalogo) {
        this.productos = productos;
        this.categorias = categorias;
        this.unidades = unidades;
        this.catalogo = catalogo;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (productos.count() > 0) {
            return;
        }
        Map<String, Categoria> porNombre = new HashMap<>();
        for (Ejemplo e : EJEMPLOS) {
            Categoria categoria = porNombre.computeIfAbsent(e.categoria(), n -> categorias.save(new Categoria(n)));
            UnidadMedida unidad = unidades.findByCodigo(e.unidad()).orElseThrow();
            catalogo.crear(new CatalogoDtos.ProductoRequest(null, e.nombre(), null, e.marca(), categoria.getId(),
                    unidad.getId(), null, new BigDecimal(e.menudeo()), monto(e.mayoreo()), monto(e.costo()),
                    e.codigo() == null ? List.of()
                            : List.of(new CatalogoDtos.CodigoDto(TipoCodigo.BARRAS, e.codigo())),
                    List.of(), e.mayoreo() == null ? null : BigDecimal.TEN, List.of(), List.of(), true,
                    null), true);
        }
        log.info("Catálogo de ejemplo cargado: {} productos (solo perfil dev)", EJEMPLOS.size());
    }

    private static BigDecimal monto(String s) {
        return s == null ? null : new BigDecimal(s);
    }
}
