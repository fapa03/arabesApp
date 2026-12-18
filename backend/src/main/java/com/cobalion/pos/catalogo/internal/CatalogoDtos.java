package com.cobalion.pos.catalogo.internal;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * DTOs del API del catálogo. El dinero viaja como <b>string</b> con 2 decimales ("125.50") para que
 * JavaScript nunca lo convierta a float; al recibir se aceptan string o número.
 */
final class CatalogoDtos {

    private CatalogoDtos() {
    }

    record UnidadDto(UUID id, String codigo, String nombre, String claveSat, boolean permiteFraccion) {

        static UnidadDto de(UnidadMedida u) {
            return new UnidadDto(u.getId(), u.getCodigo(), u.getNombre(), u.getClaveSat(), u.isPermiteFraccion());
        }
    }

    record CategoriaDto(UUID id, String nombre) {

        static CategoriaDto de(Categoria c) {
            return new CategoriaDto(c.getId(), c.getNombre());
        }
    }

    record CategoriaRequest(@NotBlank @Size(max = 80) String nombre) {
    }

    /** Fila del listado / resultado de búsqueda. {@code costo} es null si el usuario no tiene COSTO_VER. */
    record ProductoFila(
            UUID id,
            String sku,
            String nombre,
            String marca,
            String categoria,
            String unidad,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal precioMenudeo,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal precioMayoreo,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal costo,
            boolean activo) {

        ProductoFila sinCosto() {
            return new ProductoFila(id, sku, nombre, marca, categoria, unidad, precioMenudeo, precioMayoreo, null,
                    activo);
        }
    }

    record ProductoDetalle(
            UUID id,
            long version,
            String sku,
            String nombre,
            String descripcion,
            String marca,
            UUID categoriaId,
            UUID unidadId,
            String claveSat,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal precioMenudeo,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal precioMayoreo,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal costo,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal tasaIva,
            boolean activo,
            List<String> codigosBarras) {

        static ProductoDetalle de(Producto p, boolean conCosto) {
            return new ProductoDetalle(p.getId(), p.getVersion() == null ? 0 : p.getVersion(), p.getSku(),
                    p.getNombre(), p.getDescripcion(), p.getMarca(),
                    p.getCategoria() == null ? null : p.getCategoria().getId(), p.getUnidad().getId(),
                    p.getClaveSat(), p.getPrecioMenudeo(), p.getPrecioMayoreo(), conCosto ? p.getCosto() : null,
                    p.getTasaIva(), p.isActivo(), p.getCodigosBarras().stream().sorted().toList());
        }
    }

    /**
     * Alta o edición. En alta, si {@code sku} viene vacío se genera ({@code FER-000123}).
     * En edición, {@code version} es obligatoria (bloqueo optimista) y el SKU no cambia.
     */
    record ProductoRequest(
            @Pattern(regexp = "[A-Za-z0-9._-]{1,30}", message = "solo letras, números, punto, guion y guion bajo")
            String sku,
            @NotBlank @Size(max = 200) String nombre,
            @Size(max = 2000) String descripcion,
            @Size(max = 80) String marca,
            UUID categoriaId,
            @NotNull UUID unidadId,
            @Pattern(regexp = "\\d{8}", message = "la clave SAT de producto tiene 8 dígitos") String claveSat,
            @NotNull @DecimalMin("0.00") @Digits(integer = 12, fraction = 2) BigDecimal precioMenudeo,
            @DecimalMin("0.00") @Digits(integer = 12, fraction = 2) BigDecimal precioMayoreo,
            @DecimalMin("0.00") @Digits(integer = 12, fraction = 2) BigDecimal costo,
            List<@NotBlank @Size(max = 60) String> codigosBarras,
            Boolean activo,
            Long version) {
    }
}
