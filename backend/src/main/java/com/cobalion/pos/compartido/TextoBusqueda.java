package com.cobalion.pos.compartido;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Normaliza texto para la búsqueda difusa: minúsculas, sin acentos y con las letras que suenan igual en
 * español unificadas (z/ce/ci → s, v → b, ll → y, h muda), para que "pinsa electrisista" encuentre
 * "Pinza de electricista" y "tuberia" encuentre "Tubería". Se aplica igual al guardar (columna
 * {@code texto_busqueda}) y al buscar; si cambian estas reglas hay que recalcular la columna.
 */
public final class TextoBusqueda {

    private static final Pattern MARCAS_DIACRITICAS = Pattern.compile("\\p{M}+");
    private static final Pattern ESPACIOS = Pattern.compile("\\s+");
    private static final Pattern C_SUAVE = Pattern.compile("c([ei])");
    private static final Pattern H_MUDA = Pattern.compile("(?<!c)h");

    private TextoBusqueda() {
    }

    public static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        String sinAcentos = MARCAS_DIACRITICAS.matcher(Normalizer.normalize(texto, Normalizer.Form.NFD)).replaceAll("");
        String minusculas = ESPACIOS.matcher(sinAcentos.toLowerCase(Locale.ROOT)).replaceAll(" ").strip();
        return fonetico(minusculas);
    }

    private static String fonetico(String s) {
        String r = s.replace("ll", "y");
        r = C_SUAVE.matcher(r).replaceAll("s$1");
        r = r.replace('z', 's').replace('v', 'b');
        return H_MUDA.matcher(r).replaceAll("");
    }

    /** Une y normaliza varias partes (las nulas se ignoran). */
    public static String de(String... partes) {
        return normalizar(Stream.of(partes).filter(Objects::nonNull).collect(Collectors.joining(" ")));
    }

    /** Palabras de una consulta ya normalizadas. */
    public static List<String> palabras(String consulta) {
        String n = normalizar(consulta);
        return n.isEmpty() ? List.of() : Arrays.asList(ESPACIOS.split(n));
    }
}
