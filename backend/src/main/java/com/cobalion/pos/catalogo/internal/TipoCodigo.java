package com.cobalion.pos.catalogo.internal;

/** Para qué sirve un código de producto. Todos se buscan por coincidencia exacta. */
public enum TipoCodigo {
    BARRAS("código de barras"),
    REFERENCIA("código de referencia"),
    PROVEEDOR("código de proveedor");

    private final String descripcion;

    TipoCodigo(String descripcion) {
        this.descripcion = descripcion;
    }

    String descripcion() {
        return descripcion;
    }
}
