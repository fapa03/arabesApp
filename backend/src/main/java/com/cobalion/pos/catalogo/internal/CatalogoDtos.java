package com.cobalion.pos.catalogo.internal;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.Comparator;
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

    /** {@code porcentajeFactura} ("5", "7.5") es null si la etiqueta no cambia precios. */
    record EtiquetaDto(UUID id, long version, String nombre, boolean activa, String porcentajeFactura) {

        static EtiquetaDto de(Etiqueta e) {
            return new EtiquetaDto(e.getId(), e.getVersion(), e.getNombre(), e.isActiva(),
                    e.getPorcentajeFactura() == null ? null : cantidad(e.getPorcentajeFactura()));
        }
    }

    record EtiquetaRequest(
            @NotBlank @Size(max = 60) String nombre,
            @DecimalMin("0.01") @DecimalMax("100") @Digits(integer = 3, fraction = 2) BigDecimal porcentajeFactura,
            Boolean activa,
            Long version) {
    }

    record CodigoDto(@NotNull TipoCodigo tipo, @NotBlank @Size(max = 60) String codigo) {
    }

    /** {@code factor} viaja como string sin ceros de más ("100", "0.5"). {@code precio} null = base × factor. */
    record PresentacionDto(
            UUID id,
            UUID unidadId,
            String factor,
            String codigoBarras,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal precio) {

        static PresentacionDto de(Presentacion p) {
            return new PresentacionDto(p.getId(), p.getUnidad().getId(), cantidad(p.getFactor()),
                    p.getCodigoBarras(), p.getPrecio());
        }
    }

    /** {@code id} identifica una presentación que ya existe; sin él se crea una nueva. */
    record PresentacionRequest(
            UUID id,
            @NotNull UUID unidadId,
            @NotNull @DecimalMin("0.001") @Digits(integer = 11, fraction = 3) BigDecimal factor,
            @Size(max = 60) String codigoBarras,
            @DecimalMin("0.00") @Digits(integer = 12, fraction = 2) BigDecimal precio) {
    }

    /** Presentación cuyo código se escaneó. {@code precio} ya es el que se cobra (propio o base × factor);
     * {@code precioFactura}, el que se cobra si piden factura (null si no cambia). */
    record PresentacionEncontrada(
            UUID id,
            String unidad,
            String factor,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal precio,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal precioFactura) {
    }

    static String cantidad(BigDecimal valor) {
        return valor.stripTrailingZeros().toPlainString();
    }

    /** Fila del listado / resultado de búsqueda. {@code costo} es null si el usuario no tiene COSTO_VER;
     * {@code presentacion} solo viene cuando se buscó su código de barras. {@code precioFactura} es null
     * si el producto no sube al facturar. */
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
            boolean activo,
            String mayoreoDesde,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal precioFactura,
            PresentacionEncontrada presentacion) {

        ProductoFila sinCosto() {
            return new ProductoFila(id, sku, nombre, marca, categoria, unidad, precioMenudeo, precioMayoreo, null,
                    activo, mayoreoDesde, precioFactura, presentacion);
        }

        ProductoFila con(PresentacionEncontrada encontrada) {
            return new ProductoFila(id, sku, nombre, marca, categoria, unidad, precioMenudeo, precioMayoreo, costo,
                    activo, mayoreoDesde, precioFactura, encontrada);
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
            List<CodigoDto> codigos,
            List<PresentacionDto> presentaciones,
            String mayoreoDesde,
            List<UUID> etiquetaIds) {

        static ProductoDetalle de(Producto p, boolean conCosto) {
            return new ProductoDetalle(p.getId(), p.getVersion() == null ? 0 : p.getVersion(), p.getSku(),
                    p.getNombre(), p.getDescripcion(), p.getMarca(),
                    p.getCategoria() == null ? null : p.getCategoria().getId(), p.getUnidad().getId(),
                    p.getClaveSat(), p.getPrecioMenudeo(), p.getPrecioMayoreo(), conCosto ? p.getCosto() : null,
                    p.getTasaIva(), p.isActivo(),
                    p.getCodigos().stream()
                            .sorted(Comparator.comparing(CodigoProducto::tipo).thenComparing(CodigoProducto::codigo))
                            .map(c -> new CodigoDto(c.tipo(), c.codigo())).toList(),
                    p.getPresentaciones().stream()
                            .sorted(Comparator.comparing(Presentacion::getFactor))
                            .map(PresentacionDto::de).toList(),
                    p.getMayoreoDesde() == null ? null : cantidad(p.getMayoreoDesde()),
                    p.getEtiquetas().stream().map(Etiqueta::getId).toList());
        }
    }

    /**
     * Alta o edición. En alta, si {@code sku} viene vacío se genera ({@code FER-000123}).
     * En edición, {@code version} es obligatoria (bloqueo optimista) y el SKU no cambia.
     * {@code codigos}, {@code presentaciones} y {@code etiquetaIds} reemplazan a los que había.
     * {@code precioMayoreo} y {@code mayoreoDesde} van juntos o ninguno.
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
            List<@NotNull @Valid CodigoDto> codigos,
            List<@NotNull @Valid PresentacionRequest> presentaciones,
            @DecimalMin("0.001") @Digits(integer = 11, fraction = 3) BigDecimal mayoreoDesde,
            List<@NotNull UUID> etiquetaIds,
            Boolean activo,
            Long version) {
    }
}
