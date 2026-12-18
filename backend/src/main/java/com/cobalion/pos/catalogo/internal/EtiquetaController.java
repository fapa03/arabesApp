package com.cobalion.pos.catalogo.internal;

import com.cobalion.pos.catalogo.internal.CatalogoDtos.EtiquetaDto;
import com.cobalion.pos.catalogo.internal.CatalogoDtos.EtiquetaRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/etiquetas")
@PreAuthorize("hasAuthority('CATALOGO_ADMINISTRAR')")
class EtiquetaController {

    private final EtiquetaService etiquetas;

    EtiquetaController(EtiquetaService etiquetas) {
        this.etiquetas = etiquetas;
    }

    /** Todas, también las inactivas. */
    @GetMapping
    List<EtiquetaDto> todas() {
        return etiquetas.todas();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    EtiquetaDto crear(@Valid @RequestBody EtiquetaRequest body) {
        return etiquetas.crear(body);
    }

    @PutMapping("/{id}")
    EtiquetaDto actualizar(@PathVariable UUID id, @Valid @RequestBody EtiquetaRequest body) {
        return etiquetas.actualizar(id, body);
    }
}
