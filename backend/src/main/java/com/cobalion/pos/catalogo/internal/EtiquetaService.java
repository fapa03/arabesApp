package com.cobalion.pos.catalogo.internal;

import com.cobalion.pos.auditoria.Bitacora;
import com.cobalion.pos.catalogo.internal.CatalogoDtos.EtiquetaDto;
import com.cobalion.pos.catalogo.internal.CatalogoDtos.EtiquetaRequest;
import com.cobalion.pos.identidad.UsuarioAutenticado;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

/** Etiquetas y su regla de precio. Todo cambio queda en bitácora porque puede mover precios de muchos productos. */
@Service
@Transactional(readOnly = true)
class EtiquetaService {

    private final EtiquetaRepository etiquetas;
    private final Bitacora bitacora;
    private final JsonMapper json;

    EtiquetaService(EtiquetaRepository etiquetas, Bitacora bitacora, JsonMapper json) {
        this.etiquetas = etiquetas;
        this.bitacora = bitacora;
        this.json = json;
    }

    List<EtiquetaDto> todas() {
        return etiquetas.findAllByOrderByNombre().stream().map(EtiquetaDto::de).toList();
    }

    @Transactional
    EtiquetaDto crear(EtiquetaRequest req) {
        validarNombre(req.nombre(), null);
        Etiqueta e = new Etiqueta(req.nombre());
        e.definir(req.nombre(), req.activa() == null || req.activa(), req.porcentajeFactura());
        etiquetas.saveAndFlush(e);
        EtiquetaDto creada = EtiquetaDto.de(e);
        registrar("ETIQUETA_CREADA", null, creada);
        return creada;
    }

    @Transactional
    EtiquetaDto actualizar(UUID id, EtiquetaRequest req) {
        Etiqueta e = etiquetas.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La etiqueta no existe"));
        if (req.version() == null || !req.version().equals(e.getVersion())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Alguien más modificó esta etiqueta. Vuelve a cargarla.");
        }
        validarNombre(req.nombre(), id);
        EtiquetaDto antes = EtiquetaDto.de(e);
        e.definir(req.nombre(), req.activa() == null ? e.isActiva() : req.activa(), req.porcentajeFactura());
        etiquetas.flush();
        EtiquetaDto despues = EtiquetaDto.de(e);
        registrar("ETIQUETA_CAMBIADA", antes, despues);
        return despues;
    }

    private void validarNombre(String nombre, UUID id) {
        etiquetas.findByNombreIgnoreCase(nombre.strip()).filter(otra -> !otra.getId().equals(id)).ifPresent(otra -> {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe la etiqueta '" + otra.getNombre() + "'");
        });
    }

    private void registrar(String accion, EtiquetaDto antes, EtiquetaDto despues) {
        Map<String, Object> detalle = new LinkedHashMap<>();
        detalle.put("nombre", cambio(antes == null ? null : antes.nombre(), despues.nombre()));
        detalle.put("porcentajeFactura",
                cambio(antes == null ? null : antes.porcentajeFactura(), despues.porcentajeFactura()));
        detalle.put("activa", cambio(antes == null ? null : antes.activa(), despues.activa()));
        bitacora.registrarCambio(accion, UsuarioAutenticado.actual().map(UsuarioAutenticado::getId).orElse(null), "etiqueta",
                despues.id(), json.writeValueAsString(detalle));
    }

    private static List<Object> cambio(Object antes, Object despues) {
        return Arrays.asList(antes, despues);
    }
}
