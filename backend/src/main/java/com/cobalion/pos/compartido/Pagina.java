package com.cobalion.pos.compartido;

import java.util.List;

/** Una página de resultados y el total de registros que cumplen el filtro. */
public record Pagina<T>(List<T> elementos, long total, int pagina, int tamano) {
}
