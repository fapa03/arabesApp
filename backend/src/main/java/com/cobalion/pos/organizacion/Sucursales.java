package com.cobalion.pos.organizacion;

import java.util.List;

/** API pública del módulo organizacion para los demás módulos. */
public interface Sucursales {

    List<SucursalResumen> activas();
}
