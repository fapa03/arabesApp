package com.cobalion.pos.catalogo.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.util.Locale;

/** Código con el que se encuentra un producto. No se repite dentro del mismo tipo (sin distinguir mayúsculas). */
@Embeddable
public record CodigoProducto(
        @Enumerated(EnumType.STRING) @Column(name = "tipo", nullable = false, length = 20) TipoCodigo tipo,
        @Column(name = "codigo", nullable = false, length = 60) String codigo) {

    static CodigoProducto de(TipoCodigo tipo, String codigo) {
        return new CodigoProducto(tipo, limpiar(codigo));
    }

    /** Sin espacios a los lados ni repetidos; se aplica igual al guardar y al buscar. */
    static String limpiar(String codigo) {
        return codigo.strip().replaceAll("\\s+", " ");
    }

    /** Misma regla de unicidad que el índice de la BD. */
    String clave() {
        return tipo + ":" + codigo.toUpperCase(Locale.ROOT);
    }
}
