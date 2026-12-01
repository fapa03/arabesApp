package com.cobalion.pos.auditoria.internal;

import com.cobalion.pos.compartido.UuidV7;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.ColumnTransformer;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "auditoria")
class RegistroAuditoria {

    @Id
    private UUID id;

    @Column(name = "ocurrido_en", nullable = false)
    private Instant ocurridoEn;

    @Column(name = "usuario_id")
    private UUID usuarioId;

    @Column(length = 64)
    private String terminal;

    @Column(length = 64)
    private String ip;

    @Column(nullable = false, length = 60)
    private String accion;

    @Column(length = 60)
    private String entidad;

    @Column(name = "entidad_id")
    private UUID entidadId;

    @Column(columnDefinition = "jsonb")
    @ColumnTransformer(write = "?::jsonb")
    private String detalle;

    protected RegistroAuditoria() {
    }

    RegistroAuditoria(UUID usuarioId, String terminal, String ip, String accion, String entidad, UUID entidadId,
            String detalle) {
        this.id = UuidV7.nuevo();
        this.ocurridoEn = Instant.now();
        this.usuarioId = usuarioId;
        this.terminal = terminal;
        this.ip = ip;
        this.accion = accion;
        this.entidad = entidad;
        this.entidadId = entidadId;
        this.detalle = detalle;
    }
}
