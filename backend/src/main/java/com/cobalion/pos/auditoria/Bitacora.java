package com.cobalion.pos.auditoria;

import java.util.UUID;

/**
 * Bitácora inmutable: quién hizo qué, cuándo y desde dónde (plan, sección 5).
 * Los demás módulos la usan para acciones sensibles (cancelaciones, autorizaciones con PIN,
 * cambios de precio...). Solo se inserta, nunca se modifica ni se borra.
 */
public interface Bitacora {

    /**
     * @param accion     código corto, ej. {@code LOGIN}, {@code NOTA_CANCELADA}
     * @param usuarioId  quién (null si no hay sesión, ej. login fallido)
     * @param entidad    tipo de registro afectado, ej. {@code nota} (opcional)
     * @param entidadId  id del registro afectado (opcional)
     * @param detalleJson JSON con el antes/después u otros datos (opcional)
     */
    void registrar(String accion, UUID usuarioId, String entidad, UUID entidadId, String detalleJson);
}
