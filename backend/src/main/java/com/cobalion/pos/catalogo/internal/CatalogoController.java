package com.cobalion.pos.catalogo.internal;

import com.cobalion.pos.catalogo.internal.CatalogoDtos.CategoriaDto;
import com.cobalion.pos.catalogo.internal.CatalogoDtos.CategoriaRequest;
import com.cobalion.pos.catalogo.internal.CatalogoDtos.ProductoDetalle;
import com.cobalion.pos.catalogo.internal.CatalogoDtos.ProductoFila;
import com.cobalion.pos.catalogo.internal.CatalogoDtos.ProductoRequest;
import com.cobalion.pos.catalogo.internal.CatalogoDtos.UnidadDto;
import com.cobalion.pos.compartido.Pagina;
import com.cobalion.pos.identidad.Permiso;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class CatalogoController {

    private final CatalogoService catalogo;

    CatalogoController(CatalogoService catalogo) {
        this.catalogo = catalogo;
    }

    @GetMapping("/api/unidades")
    @PreAuthorize("hasAuthority('PRODUCTO_CONSULTAR')")
    List<UnidadDto> unidades() {
        return catalogo.unidades();
    }

    @GetMapping("/api/categorias")
    @PreAuthorize("hasAuthority('PRODUCTO_CONSULTAR')")
    List<CategoriaDto> categorias() {
        return catalogo.categorias();
    }

    @PostMapping("/api/categorias")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('CATALOGO_ADMINISTRAR')")
    CategoriaDto crearCategoria(@Valid @RequestBody CategoriaRequest body) {
        return catalogo.crearCategoria(body.nombre());
    }

    /** Búsqueda difusa por nombre, marca, SKU o código de barras. Sin {@code q}, lista por nombre. */
    @GetMapping("/api/productos")
    @PreAuthorize("hasAuthority('PRODUCTO_CONSULTAR')")
    Pagina<ProductoFila> buscar(@RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "false") boolean incluirInactivos,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "50") int tamano,
            Authentication auth) {
        return catalogo.buscar(q, incluirInactivos, pagina, tamano, veCosto(auth));
    }

    @GetMapping("/api/productos/{id}")
    @PreAuthorize("hasAuthority('PRODUCTO_CONSULTAR')")
    ProductoDetalle detalle(@PathVariable UUID id, Authentication auth) {
        return catalogo.detalle(id, veCosto(auth));
    }

    @PostMapping("/api/productos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('CATALOGO_ADMINISTRAR')")
    ProductoDetalle crear(@Valid @RequestBody ProductoRequest body, Authentication auth) {
        return catalogo.crear(body, veCosto(auth));
    }

    @PutMapping("/api/productos/{id}")
    @PreAuthorize("hasAuthority('CATALOGO_ADMINISTRAR')")
    ProductoDetalle actualizar(@PathVariable UUID id, @Valid @RequestBody ProductoRequest body, Authentication auth) {
        return catalogo.actualizar(id, body, veCosto(auth));
    }

    private static boolean veCosto(Authentication auth) {
        return auth.getAuthorities().stream().anyMatch(a -> Permiso.COSTO_VER.name().equals(a.getAuthority()));
    }
}
