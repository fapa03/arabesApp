package com.cobalion.pos.organizacion.internal;

import com.cobalion.pos.organizacion.SucursalResumen;
import com.cobalion.pos.organizacion.Sucursales;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sucursales")
class SucursalController {

    private final Sucursales sucursales;

    SucursalController(Sucursales sucursales) {
        this.sucursales = sucursales;
    }

    @GetMapping
    List<SucursalResumen> activas() {
        return sucursales.activas();
    }
}
