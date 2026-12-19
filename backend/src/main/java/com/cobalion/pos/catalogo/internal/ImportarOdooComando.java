package com.cobalion.pos.catalogo.internal;

import com.cobalion.pos.catalogo.internal.ImportadorOdoo.Resultado;
import com.cobalion.pos.catalogo.internal.PlanOdoo.Fila;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Importación de Odoo desde la línea de comandos: solo existe si se pasa {@code app.importar-odoo.archivo} y al
 * terminar apaga la aplicación. Cómo usarla: {@code docs/08-migracion-odoo.md}.
 */
@Component
@ConditionalOnProperty("app.importar-odoo.archivo")
class ImportarOdooComando {

    private static final Logger log = LoggerFactory.getLogger(ImportarOdooComando.class);

    private final ImportadorOdoo importador;
    private final Path archivo;
    private final String decisiones;
    private final boolean cargar;

    ImportarOdooComando(ImportadorOdoo importador, @Value("${app.importar-odoo.archivo}") String archivo,
            @Value("${app.importar-odoo.decisiones:}") String decisiones,
            @Value("${app.importar-odoo.cargar:false}") boolean cargar) {
        this.importador = importador;
        this.archivo = Path.of(archivo).toAbsolutePath();
        this.decisiones = decisiones;
        this.cargar = cargar;
    }

    @EventListener
    void alArrancar(ApplicationReadyEvent evento) {
        int salida = 1;
        try {
            Path reporte = ejecutar();
            log.info("Reporte de la importación en {}", reporte);
            salida = 0;
        } catch (Exception e) {
            log.error("No se importó nada", e);
        }
        int codigo = salida;
        System.exit(SpringApplication.exit(evento.getApplicationContext(), () -> codigo));
    }

    /** Escribe el reporte junto al export, en una carpeta nueva para no pisar decisiones ya capturadas. */
    Path ejecutar() throws IOException {
        List<Fila> filas = PlanOdoo.analizar(CsvOdoo.leer(archivo));
        if (!decisiones.isBlank()) {
            PlanOdoo.aplicarDecisiones(filas, CsvOdoo.leer(Path.of(decisiones)));
        }
        Resultado resultado = importador.ejecutar(filas, cargar);
        Path carpeta = archivo.resolveSibling(
                "reporte-odoo-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")));
        Files.createDirectory(carpeta);
        Files.writeString(carpeta.resolve("productos.csv"), CsvOdoo.escribir(tabla(filas)));
        Files.writeString(carpeta.resolve("resumen.md"), resumen(filas, resultado));
        if (!resultado.errores().isEmpty()) {
            throw new IllegalStateException(resultado.errores().size() + " errores; ver " + carpeta);
        }
        return carpeta;
    }

    private static List<List<String>> tabla(List<Fila> filas) {
        List<List<String>> tabla = new ArrayList<>();
        tabla.add(List.of("ID", "Acción", "Destino", "Motivos", "Nombre", "Precio Odoo", "Precio con IVA",
                "Costo sin IVA", "Unidad Odoo", "Unidad", "Marca", "Categoría", "Proveedor", "Clave SAT", "Referencia",
                "Código de barras"));
        // Primero lo que hay que revisar.
        filas.stream().sorted(Comparator.comparing((Fila f) -> f.motivos.isEmpty()).thenComparing(f -> f.accion)
                .thenComparing(f -> f.nombre)).forEach(f -> {
                    List<String> r = new ArrayList<>();
                    r.add(String.valueOf(f.id));
                    r.add(f.accion.name());
                    r.add(Objects.toString(f.destino, ""));
                    r.add(String.join("; ", f.motivos));
                    r.add(texto(f.nombre));
                    r.add(f.precioOdoo.toPlainString());
                    r.add(f.precio.toPlainString());
                    r.add(f.costo == null ? "" : f.costo.toPlainString());
                    r.add(f.unidadOdoo);
                    r.add(f.unidad);
                    r.add(f.marca);
                    r.add(f.categoria);
                    r.add(f.proveedor);
                    r.add(f.claveSat);
                    r.add(texto(f.referencia));
                    r.add(texto(f.barras));
                    tabla.add(r);
                });
        return tabla;
    }

    /** Como fórmula de texto, para que Excel no convierta "1/2" en fecha ni recorte un código de barras. */
    private static String texto(String valor) {
        return valor == null || valor.isEmpty() ? "" : "=\"" + valor.replace("\"", "\"\"") + "\"";
    }

    private String resumen(List<Fila> filas, Resultado r) {
        StringBuilder s = new StringBuilder("# Importación de Odoo\n\n");
        s.append(!r.errores().isEmpty() ? "**Con errores: no se guardó nada.**\n"
                : cargar ? "**Cargado en la base.**\n" : "**Simulación: no se guardó nada.**\n");
        s.append("\n- Archivo: ").append(archivo).append("\n- Productos en el export: ").append(filas.size())
                .append("\n- Entran al catálogo: ").append(r.cargados()).append("\n- Ya estaban importados: ")
                .append(r.yaEstaban()).append("\n- Sobreprecio al facturar en Odoo: ")
                .append(r.porcentajeFactura() == null ? "sin pares" : r.porcentajeFactura() + " %").append('\n');
        conteo(s, "Qué se hace", filas, f -> f.accion.name());
        s.append("\n## Motivos\n");
        filas.stream().flatMap(f -> f.motivos.stream())
                .map(m -> m.replaceFirst("^(Posible duplicado|Código de barras (?:dudoso|repetido)|Referencia repetida|Facturado).*", "$1"))
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting())).entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .forEach(e -> s.append("- ").append(e.getKey()).append(": ").append(e.getValue()).append('\n'));
        List<Fila> entran = filas.stream().filter(Fila::seCarga).toList();
        conteo(s, "Unidades", entran, f -> f.unidad);
        conteo(s, "Marcas", entran, f -> f.marca);
        conteo(s, "Proveedores", entran, f -> f.proveedor);
        lista(s, "Avisos", r.avisos());
        lista(s, "Errores", r.errores());
        return s.toString();
    }

    private static void conteo(StringBuilder s, String titulo, List<Fila> filas, Function<Fila, String> por) {
        s.append("\n## ").append(titulo).append('\n');
        filas.stream().map(por).filter(Objects::nonNull)
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting())).entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .forEach(e -> s.append("- ").append(e.getKey()).append(": ").append(e.getValue()).append('\n'));
    }

    private static void lista(StringBuilder s, String titulo, List<String> valores) {
        if (!valores.isEmpty()) {
            s.append("\n## ").append(titulo).append('\n');
            valores.forEach(v -> s.append("- ").append(v).append('\n'));
        }
    }
}
