package com.cobalion.pos.catalogo.internal;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Decide qué hacer con cada producto del export de Odoo, sin tocar la base. Las reglas están en
 * {@code docs/08-migracion-odoo.md}. Todo lo dudoso lleva un motivo para revisarlo con el cliente.
 */
final class PlanOdoo {

    enum Accion {
        IMPORTAR, INACTIVO, OMITIR, FUSIONAR
    }

    static final class Fila {
        final int id;
        final String nombre;
        final String referencia;
        final BigDecimal precioOdoo;
        final BigDecimal costoOdoo;
        final String unidadOdoo;
        Accion accion = Accion.IMPORTAR;
        /** Id de Odoo del producto que absorbe a este (solo con FUSIONAR). */
        Integer destino;
        boolean facturado;
        String codigoReferencia;
        String barras;
        /** Con IVA. */
        BigDecimal precio;
        /** Sin IVA; null si Odoo no lo tiene. */
        BigDecimal costo;
        String unidad;
        String marca;
        String categoria;
        String proveedor;
        String claveSat;
        final List<String> motivos = new ArrayList<>();

        private Fila(int id, String nombre, String referencia, BigDecimal precioOdoo, BigDecimal costoOdoo,
                String unidadOdoo) {
            this.id = id;
            this.nombre = nombre;
            this.referencia = referencia;
            this.precioOdoo = precioOdoo;
            this.costoOdoo = costoOdoo;
            this.unidadOdoo = unidadOdoo;
        }

        boolean seCarga() {
            return accion == Accion.IMPORTAR || accion == Accion.INACTIVO;
        }
    }

    private static final Map<String, String> UNIDADES = Map.ofEntries(
            Map.entry("unidades", "PZA"), Map.entry("m", "M"), Map.entry("kg", "KG"), Map.entry("m³", "M3"),
            Map.entry("bolsa", "BOLSA"), Map.entry("juego", "JGO"), Map.entry("set", "JGO"), Map.entry("par", "PAR"),
            Map.entry("caja", "CAJA"), Map.entry("saco", "BULTO"), Map.entry("horas", "HORA"),
            Map.entry("unidad de servicio", "SERV"));

    /** Segundo nivel de la categoría que es marca; los demás son proveedores. En orden: Truper Expert → Expert. */
    private static final List<String> MARCAS = List.of("Expert", "Pretul", "Truper", "Fiero", "Foset", "Volteck",
            "Hermex", "Klintek", "Ultracraft", "Kuroda");

    private static final Pattern FACTURADO = Pattern.compile("\\(?\\bFACTURAD[OA]S?\\b\\)?", Pattern.CASE_INSENSITIVE);
    private static final Pattern PORCENTAJE = Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*%");
    private static final Pattern SOCIEDAD =
            Pattern.compile("[\\s,]+S\\.?\\s?A\\.?\\s?(P\\.?\\s?I\\.?|B\\.?)?\\s+DE\\s+C\\.?\\s?V\\.?$", Pattern.CASE_INSENSITIVE);
    /** Más que esto no es un precio: es un código de barras escrito en el campo equivocado. */
    private static final BigDecimal PRECIO_MAXIMO = new BigDecimal(1_000_000);
    private static final BigDecimal CIEN = new BigDecimal(100);

    private PlanOdoo() {
    }

    static List<Fila> analizar(List<Map<String, String>> renglones) {
        List<Map<String, String>> productos = unirContinuaciones(renglones);
        List<Fila> filas = productos.stream().map(PlanOdoo::fila).toList();
        fundirFacturados(filas);
        marcarDuplicados(filas);
        quitarCodigosRepetidos(filas);
        return filas;
    }

    /** Odoo agrega un renglón sin ID por cada impuesto extra: se suma al producto de arriba. */
    private static List<Map<String, String>> unirContinuaciones(List<Map<String, String>> renglones) {
        List<Map<String, String>> productos = new ArrayList<>();
        for (Map<String, String> r : renglones) {
            if (!r.getOrDefault("ID", "").isEmpty()) {
                productos.add(new HashMap<>(r));
            } else if (!productos.isEmpty()) {
                productos.getLast().merge("Impuestos del cliente", r.getOrDefault("Impuestos del cliente", ""),
                        (a, b) -> a + " " + b);
            }
        }
        return productos;
    }

    private static Fila fila(Map<String, String> r) {
        BigDecimal precioOdoo = numero(dato(r, "Precio de venta"));
        BigDecimal costoOdoo = numero(dato(r, "Costo"));
        Fila f = new Fila(Integer.parseInt(dato(r, "ID")), dato(r, "Nombre"), dato(r, "Referencia interna"), precioOdoo,
                costoOdoo, dato(r, "Unidad de medida"));
        precio(f, dato(r, "Impuestos del cliente"));
        f.costo = costoOdoo.signum() == 0 ? null : costoOdoo;
        f.unidad = UNIDADES.get(f.unidadOdoo.toLowerCase(Locale.ROOT));
        if (f.unidad == null) {
            f.unidad = "PZA";
            f.motivos.add("Unidad desconocida: " + f.unidadOdoo);
        }
        clasificar(f, dato(r, "Categoría del producto"));
        String unspsc = dato(r, "Categoría de UNSPSC");
        if (unspsc.matches("\\d{8}\\b.*")) {
            f.claveSat = unspsc.substring(0, 8);
        } else {
            f.motivos.add("Sin clave SAT");
        }
        f.codigoReferencia = f.referencia.isEmpty() ? null : CodigoProducto.limpiar(f.referencia);
        barras(f, dato(r, "Código de barras"));

        // ".", "-", "si", "15027": sin al menos tres letras no hay forma de saber qué es.
        if (f.nombre.codePoints().filter(Character::isLetter).count() < 3) {
            f.accion = Accion.OMITIR;
            f.motivos.add("Basura: sin nombre"
                    + (f.barras != null || f.codigoReferencia != null || precioOdoo.compareTo(BigDecimal.ONE) > 0
                            ? ", pero tiene código o precio" : ""));
            return f;
        }
        if (!esVerdadero(dato(r, "Se puede vender")) || !esVerdadero(dato(r, "Activo"))) {
            f.accion = Accion.INACTIVO;
            f.motivos.add("En Odoo no se puede vender");
        }
        revisarPrecio(f);
        return f;
    }

    /** Odoo guarda el precio sin IVA. Sin impuesto o al 0 % el cliente paga el precio tal cual, y así se conserva. */
    private static void precio(Fila f, String impuestos) {
        BigDecimal mayor = PORCENTAJE.matcher(impuestos).results().map(m -> new BigDecimal(m.group(1)))
                .max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        BigDecimal conIva = CIEN.add(mayor).divide(CIEN);
        f.precio = f.precioOdoo.multiply(conIva).setScale(2, RoundingMode.HALF_UP);
        // Odoo guardó 64.66 para un precio de 75.00, y de regreso da 75.01: se recupera el precio cerrado.
        BigDecimal cerrado = f.precio.multiply(BigDecimal.TWO).setScale(0, RoundingMode.HALF_UP)
                .divide(BigDecimal.TWO, 2, RoundingMode.UNNECESSARY);
        if (cerrado.divide(conIva, 2, RoundingMode.HALF_UP).compareTo(f.precioOdoo) == 0) {
            f.precio = cerrado;
        }
        if (mayor.signum() == 0) {
            f.motivos.add("Sin IVA en Odoo: el precio se deja igual");
        }
    }

    private static void revisarPrecio(Fila f) {
        if (f.precioOdoo.compareTo(PRECIO_MAXIMO) > 0) {
            f.accion = Accion.INACTIVO;
            f.motivos.add("Precio imposible: entra en 0");
            f.precio = BigDecimal.ZERO.setScale(2);
            return;
        }
        if (f.precioOdoo.signum() == 0 || f.precioOdoo.compareTo(BigDecimal.ONE) == 0 && f.costo == null) {
            boolean vacio = f.costo == null && f.codigoReferencia == null && f.barras == null;
            f.accion = vacio ? Accion.OMITIR : Accion.INACTIVO;
            f.motivos.add(vacio ? "Basura: solo tiene nombre" : "Precio sin capturar");
            return;
        }
        if (f.costo == null) {
            f.motivos.add("Sin costo");
            return;
        }
        if (f.costo.compareTo(f.precioOdoo) <= 0) {
            return;
        }
        BigDecimal porMetro = f.costo.divide(CIEN, 2, RoundingMode.HALF_UP);
        if (f.nombre.toUpperCase(Locale.ROOT).startsWith("CABLE ") && porMetro.compareTo(f.precioOdoo) < 0) {
            f.unidad = "M";
            f.costo = porMetro;
            f.motivos.add("Precio por metro con costo por rollo de 100: se importa por metro");
        } else {
            f.accion = Accion.INACTIVO;
            f.motivos.add("Costo mayor que el precio");
        }
    }

    /** {@code Ferreteria / <marca o proveedor> / <categoría>}; "All" = sin clasificar. */
    private static void clasificar(Fila f, String ruta) {
        String[] niveles = ruta.split("/", 3);
        String segundo = niveles.length > 1 ? niveles[1].strip() : "";
        String nombre = " " + String.join(" ", palabras(f.nombre)) + " ";
        f.marca = MARCAS.stream().filter(m -> nombre.contains(" " + m.toLowerCase(Locale.ROOT) + " ")).findFirst()
                .orElse(null);
        String marcaDeCategoria = MARCAS.stream().filter(m -> m.equalsIgnoreCase(segundo)).findFirst().orElse(null);
        if (f.marca == null) {
            f.marca = marcaDeCategoria;
        }
        if (marcaDeCategoria == null && !segundo.isEmpty()) {
            f.proveedor = SOCIEDAD.matcher(segundo).replaceFirst("").toUpperCase(Locale.ROOT);
        }
        f.categoria = niveles.length > 2 && !niveles[2].isBlank() ? niveles[2].strip() : null;
        if (f.categoria == null) {
            f.motivos.add("Sin categoría");
        }
    }

    private static void barras(Fila f, String codigo) {
        if (codigo.isEmpty()) {
            return;
        }
        f.barras = CodigoProducto.limpiar(codigo);
        // Excel se come el cero inicial de los UPC; el escáner sí lo lee.
        if (codigo.matches("\\d{11}") && digitoVerificadorCorrecto("0" + codigo)) {
            f.barras = "0" + codigo;
        } else if (!codigo.matches("\\d{8}|\\d{12,14}") || !digitoVerificadorCorrecto(codigo)) {
            f.motivos.add("Código de barras dudoso: " + codigo);
        }
    }

    static boolean digitoVerificadorCorrecto(String codigo) {
        int suma = 0;
        for (int i = codigo.length() - 2, peso = 3; i >= 0; i--, peso = 4 - peso) {
            suma += (codigo.charAt(i) - '0') * peso;
        }
        return (10 - suma % 10) % 10 == codigo.charAt(codigo.length() - 1) - '0';
    }

    /** "X FACTURADO" se funde en "X", que recibe la etiqueta de sobreprecio. */
    private static void fundirFacturados(List<Fila> filas) {
        Map<String, List<Fila>> porNombre = filas.stream().filter(f -> f.accion != Accion.OMITIR)
                .collect(Collectors.groupingBy(f -> String.join(" ", palabras(f.nombre))));
        for (Fila f : filas) {
            Matcher m = FACTURADO.matcher(f.nombre);
            if (f.accion == Accion.OMITIR || !m.find()) {
                continue;
            }
            f.facturado = true;
            List<Fila> bases = porNombre.getOrDefault(String.join(" ", palabras(m.replaceAll(" "))), List.of());
            if (bases.size() != 1) {
                f.motivos.add("FACTURADO sin un producto base claro");
                continue;
            }
            Fila base = bases.getFirst();
            f.accion = Accion.FUSIONAR;
            f.destino = base.id;
            f.motivos.add("Facturado: " + sobreprecio(f, base) + " % sobre " + base.precio);
            base.motivos.add("Lleva sobreprecio al facturar");
        }
    }

    static BigDecimal sobreprecio(Fila facturado, Fila base) {
        return base.precio.signum() == 0 ? BigDecimal.ZERO
                : facturado.precio.multiply(CIEN).divide(base.precio, 2, RoundingMode.HALF_UP).subtract(CIEN);
    }

    /** Mismas palabras en el nombre, sin importar orden, acentos ni signos. No se funden solos: se proponen. */
    private static void marcarDuplicados(List<Fila> filas) {
        Map<String, List<Fila>> grupos = filas.stream().filter(Fila::seCarga).collect(Collectors.groupingBy(
                f -> palabras(f.nombre).stream().sorted().collect(Collectors.joining(" ")), LinkedHashMap::new,
                Collectors.toList()));
        grupos.values().stream().filter(g -> g.size() > 1).forEach(g -> g.forEach(f -> f.motivos.add(
                "Posible duplicado de " + g.stream().filter(o -> o != f).map(o -> String.valueOf(o.id))
                        .collect(Collectors.joining(", ")))));
    }

    /** Un código completo es único: se lo queda el primero y los demás se cargan sin él. */
    private static void quitarCodigosRepetidos(List<Fila> filas) {
        Map<String, Integer> referencias = new HashMap<>();
        Map<String, Integer> barras = new HashMap<>();
        for (Fila f : filas) {
            if (f.accion == Accion.OMITIR) {
                continue;
            }
            Integer otro = f.codigoReferencia == null ? null
                    : referencias.putIfAbsent(f.codigoReferencia.toUpperCase(Locale.ROOT), f.id);
            if (otro != null) {
                f.motivos.add("Referencia repetida: se queda en " + otro);
                f.codigoReferencia = null;
            }
            otro = f.barras == null ? null : barras.putIfAbsent(f.barras.toUpperCase(Locale.ROOT), f.id);
            if (otro != null) {
                f.motivos.add("Código de barras repetido: se queda en " + otro);
                f.barras = null;
            }
        }
    }

    /** Aplica lo que se corrigió a mano en {@code productos.csv}. Los códigos no se leen de ahí: Excel los altera. */
    static void aplicarDecisiones(List<Fila> filas, List<Map<String, String>> decisiones) {
        Map<Integer, Fila> porId = filas.stream().collect(Collectors.toMap(f -> f.id, f -> f));
        for (Map<String, String> d : decisiones) {
            String id = dato(d, "ID");
            try {
                Fila f = Objects.requireNonNull(porId.get(Integer.valueOf(id)), "no está en el export");
                f.accion = Accion.valueOf(dato(d, "Acción").toUpperCase(Locale.ROOT));
                String destino = dato(d, "Destino");
                f.destino = f.accion != Accion.FUSIONAR || destino.isEmpty() ? null : Integer.valueOf(destino);
                f.unidad = dato(d, "Unidad").toUpperCase(Locale.ROOT);
                f.precio = numero(dato(d, "Precio con IVA"));
                String costo = dato(d, "Costo sin IVA");
                f.costo = costo.isEmpty() ? null : numero(costo);
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Decisión inválida para el producto " + id + ": " + e.getMessage(), e);
            }
        }
    }

    static List<String> palabras(String texto) {
        String plano = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9/]+", " ").strip();
        return plano.isEmpty() ? List.of() : Arrays.asList(plano.split(" "));
    }

    private static String dato(Map<String, String> r, String columna) {
        String valor = r.get(columna);
        if (valor == null) {
            throw new IllegalArgumentException("Falta la columna '" + columna + "'");
        }
        return valor;
    }

    /** "3,390.00" → 3390.00. */
    private static BigDecimal numero(String texto) {
        return texto.isEmpty() ? BigDecimal.ZERO : new BigDecimal(texto.replaceAll("[,$ ]", ""));
    }

    private static boolean esVerdadero(String valor) {
        return valor.equalsIgnoreCase("VERDADERO") || valor.equalsIgnoreCase("TRUE") || valor.equals("1");
    }
}
