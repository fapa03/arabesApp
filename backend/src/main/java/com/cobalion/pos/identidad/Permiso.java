package com.cobalion.pos.identidad;

/**
 * Permisos finos del sistema (plan, sección 7.5). Los roles son grupos de permisos
 * configurables desde el admin; el código solo revisa permisos, nunca roles.
 *
 * <p>Las acciones marcadas con 🔑 en el plan (descuento sobre el límite, cancelar, crédito
 * excedido) no se le dan al rol: se autorizan con el PIN del gerente en el momento.
 */
public enum Permiso {
    PRODUCTO_CONSULTAR,
    NOTA_CREAR,
    DESCUENTO_HASTA_LIMITE,
    DESCUENTO_SOBRE_LIMITE,
    CAJA_COBRAR,
    CAJA_CORTE,
    NOTA_CANCELAR,
    CREDITO_CARGAR,
    CREDITO_EXCEDIDO,
    CLIENTE_ALTA_BASICA,
    CLIENTE_ADMINISTRAR,
    CATALOGO_ADMINISTRAR,
    COSTO_VER,
    COMPRA_BORRADOR,
    COMPRA_ADMINISTRAR,
    INVENTARIO_RECEPCION,
    INVENTARIO_AJUSTE,
    MINMAX_ADMINISTRAR,
    NOTIFICACION_STOCK,
    DASHBOARD_TODO,
    DASHBOARD_SUCURSAL,
    DASHBOARD_FINANCIERO,
    CFDI_FACTURAR,
    CFDI_CANCELAR,
    ENTREGA_PROPIAS,
    ENTREGA_ADMINISTRAR,
    SISTEMA_ADMINISTRAR
}
