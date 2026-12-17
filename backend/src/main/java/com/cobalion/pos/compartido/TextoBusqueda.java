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
 * Normaliza texto para la búsqueda difusa: minúsculas y sin acentos, para que "tuberia" encuentre
 * "Tubería". Se aplica igual al guardar (columna {@code texto_busqueda}) y al buscar.
 */
public final class TextoBusqueda {

    private static final Pattern MARCAS_DIACRITICAS = Pattern.compile("\\p{M}+");
    private static final Pattern ESPACIOS = Pattern.compile("\\s+");

    private TextoBusqueda() {
    }

    public static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        String sinAcentos = MARCAS_DIACRITICAS.matcher(Normalizer.normalize(texto, Normalizer.Form.NFD)).replaceAll("");
        return ESPACIOS.matcher(sinAcentos.toLowerCase(Locale.ROOT)).replaceAll(" ").strip();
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
