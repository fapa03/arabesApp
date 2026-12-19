package com.cobalion.pos.catalogo.internal;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** CSV de Odoo o de Excel: en UTF-8 o Windows-1252, separado por comas o punto y coma, con comillas. */
final class CsvOdoo {

    private static final String BOM = "\uFEFF";

    private CsvOdoo() {
    }

    static List<Map<String, String>> leer(Path archivo) {
        try {
            byte[] bytes = Files.readAllBytes(archivo);
            try {
                return leer(StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString());
            } catch (CharacterCodingException noEsUtf8) {
                return leer(new String(bytes, Charset.forName("windows-1252")));
            }
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer " + archivo, e);
        }
    }

    /** Cada renglón como columna → valor, con los espacios de más ya quitados. */
    static List<Map<String, String>> leer(String texto) {
        String limpio = texto.startsWith(BOM) ? texto.substring(1) : texto;
        String encabezado = limpio.lines().findFirst().orElse("");
        char separador = encabezado.indexOf(',') < 0 && encabezado.indexOf(';') >= 0 ? ';' : ',';
        List<List<String>> renglones = partir(limpio, separador);
        if (renglones.isEmpty()) {
            return List.of();
        }
        List<String> columnas = renglones.getFirst();
        List<Map<String, String>> resultado = new ArrayList<>();
        for (List<String> r : renglones.subList(1, renglones.size())) {
            Map<String, String> fila = new LinkedHashMap<>();
            for (int i = 0; i < columnas.size(); i++) {
                fila.put(columnas.get(i), i < r.size() ? r.get(i) : "");
            }
            resultado.add(fila);
        }
        return resultado;
    }

    private static List<List<String>> partir(String texto, char separador) {
        List<List<String>> renglones = new ArrayList<>();
        List<String> actual = new ArrayList<>();
        StringBuilder campo = new StringBuilder();
        boolean entreComillas = false;
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if (entreComillas) {
                if (c != '"') {
                    campo.append(c);
                } else if (i + 1 < texto.length() && texto.charAt(i + 1) == '"') {
                    campo.append('"');
                    i++;
                } else {
                    entreComillas = false;
                }
            } else if (c == '"' && campo.isEmpty()) {
                entreComillas = true;
            } else if (c == separador || c == '\n') {
                actual.add(limpiar(campo));
                if (c == '\n') {
                    renglones.add(actual);
                    actual = new ArrayList<>();
                }
            } else {
                campo.append(c);
            }
        }
        if (!campo.isEmpty() || !actual.isEmpty()) {
            actual.add(limpiar(campo));
            renglones.add(actual);
        }
        return renglones;
    }

    private static String limpiar(StringBuilder campo) {
        String valor = campo.toString().replaceAll("[\\s\\u00A0]+", " ").strip();
        campo.setLength(0);
        return valor;
    }

    /** Con BOM para que Excel reconozca los acentos. */
    static String escribir(List<List<String>> renglones) {
        return BOM + renglones.stream()
                .map(r -> r.stream().map(CsvOdoo::celda).collect(Collectors.joining(",")))
                .collect(Collectors.joining("\r\n", "", "\r\n"));
    }

    private static String celda(String valor) {
        return valor == null ? "" : "\"" + valor.replace("\"", "\"\"") + "\"";
    }
}
