package com.cobalion.pos.catalogo.internal;

import com.cobalion.pos.catalogo.internal.CatalogoDtos.ProveedorDto;
import com.cobalion.pos.catalogo.internal.CatalogoDtos.ProveedorRequest;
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
@RequestMapping("/api/proveedores")
@PreAuthorize("hasAuthority('CATALOGO_ADMINISTRAR')")
class ProveedorController {

    private final ProveedorService proveedores;

    ProveedorController(ProveedorService proveedores) {
        this.proveedores = proveedores;
    }

    /** Todos, también los inactivos. */
    @GetMapping
    List<ProveedorDto> todos() {
        return proveedores.todos();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ProveedorDto crear(@Valid @RequestBody ProveedorRequest body) {
        return proveedores.crear(body);
    }

    @PutMapping("/{id}")
    ProveedorDto actualizar(@PathVariable UUID id, @Valid @RequestBody ProveedorRequest body) {
        return proveedores.actualizar(id, body);
    }
}
