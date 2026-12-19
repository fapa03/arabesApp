package com.cobalion.pos.catalogo.internal;

import com.cobalion.pos.auditoria.Bitacora;
import com.cobalion.pos.catalogo.internal.CatalogoDtos.ProveedorDto;
import com.cobalion.pos.catalogo.internal.CatalogoDtos.ProveedorRequest;
import com.cobalion.pos.identidad.UsuarioAutenticado;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

@Service
@Transactional(readOnly = true)
class ProveedorService {

    /** RFC genéricos del SAT (público en general y extranjeros): varios proveedores pueden compartirlos. */
    private static final Set<String> RFC_GENERICOS = Set.of("XAXX010101000", "XEXX010101000");

    private final ProveedorRepository proveedores;
    private final Bitacora bitacora;
    private final JsonMapper json;

    ProveedorService(ProveedorRepository proveedores, Bitacora bitacora, JsonMapper json) {
        this.proveedores = proveedores;
        this.bitacora = bitacora;
        this.json = json;
    }

    List<ProveedorDto> todos() {
        return proveedores.findAllByOrderByNombre().stream().map(ProveedorDto::de).toList();
    }

    @Transactional
    ProveedorDto crear(ProveedorRequest req) {
        validarUnicos(req, null);
        Proveedor p = new Proveedor(req.nombre(), req.rfc());
        p.definir(req.nombre(), req.rfc(), req.activo() == null || req.activo());
        proveedores.saveAndFlush(p);
        ProveedorDto creado = ProveedorDto.de(p);
        registrar("PROVEEDOR_CREADO", null, creado);
        return creado;
    }

    @Transactional
    ProveedorDto actualizar(UUID id, ProveedorRequest req) {
        Proveedor p = proveedores.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El proveedor no existe"));
        if (req.version() == null || !req.version().equals(p.getVersion())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Alguien más modificó este proveedor. Vuelve a cargarlo.");
        }
        validarUnicos(req, id);
        ProveedorDto antes = ProveedorDto.de(p);
        p.definir(req.nombre(), req.rfc(), req.activo() == null ? p.isActivo() : req.activo());
        proveedores.flush();
        ProveedorDto despues = ProveedorDto.de(p);
        if (!antes.equals(despues)) {
            registrar("PROVEEDOR_CAMBIADO", antes, despues);
        }
        return despues;
    }

    private void validarUnicos(ProveedorRequest req, UUID id) {
        proveedores.findByNombreIgnoreCase(req.nombre().strip()).filter(otro -> !otro.getId().equals(id))
                .ifPresent(otro -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                            "Ya existe el proveedor '" + otro.getNombre() + "'");
                });
        String rfc = req.rfc() == null ? null : req.rfc().toUpperCase(Locale.ROOT);
        if (rfc == null || RFC_GENERICOS.contains(rfc)) {
            return;
        }
        proveedores.findByRfc(rfc).stream().filter(otro -> !otro.getId().equals(id)).findFirst().ifPresent(otro -> {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El RFC " + rfc + " ya es del proveedor '" + otro.getNombre() + "'");
        });
    }

    private void registrar(String accion, ProveedorDto antes, ProveedorDto despues) {
        Map<String, Object> detalle = new LinkedHashMap<>();
        detalle.put("nombre", Arrays.asList(antes == null ? null : antes.nombre(), despues.nombre()));
        detalle.put("rfc", Arrays.asList(antes == null ? null : antes.rfc(), despues.rfc()));
        detalle.put("activo", Arrays.asList(antes == null ? null : antes.activo(), despues.activo()));
        bitacora.registrarCambio(accion, UsuarioAutenticado.actual().map(UsuarioAutenticado::getId).orElse(null),
                "proveedor", despues.id(), json.writeValueAsString(detalle));
    }
}
