package com.cobalion.pos.catalogo.internal;

/**
 * Para qué sirve un código de producto. Todos se buscan por coincidencia exacta.
 * El código del proveedor no está aquí: vive en {@link ProductoProveedor}, con su proveedor.
 */
public enum TipoCodigo {
    BARRAS("código de barras"),
    REFERENCIA("código de referencia");

    private final String descripcion;

    TipoCodigo(String descripcion) {
        this.descripcion = descripcion;
    }

    String descripcion() {
        return descripcion;
    }
}
