package com.cobalion.pos.compartido;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/**
 * Base de todas las entidades: id UUIDv7 asignado en la aplicación, bloqueo optimista
 * y columnas de auditoría (creado_en/por, actualizado_en/por).
 *
 * <p>El id se asigna al construir el objeto (o lo manda el cliente), por eso {@code version}
 * es la que le dice a Spring Data si la entidad es nueva (version == null).
 */
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class EntidadBase {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Version
    private Long version;

    @CreatedDate
    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    @CreatedBy
    @Column(name = "creado_por", updatable = false)
    private UUID creadoPor;

    @LastModifiedDate
    @Column(name = "actualizado_en", nullable = false)
    private Instant actualizadoEn;

    @LastModifiedBy
    @Column(name = "actualizado_por")
    private UUID actualizadoPor;

    protected EntidadBase() {
        this.id = UuidV7.nuevo();
    }

    protected EntidadBase(UUID id) {
        this.id = Objects.requireNonNull(id);
    }

    public UUID getId() {
        return id;
    }

    public Long getVersion() {
        return version;
    }

    public Instant getCreadoEn() {
        return creadoEn;
    }

    public UUID getCreadoPor() {
        return creadoPor;
    }

    public Instant getActualizadoEn() {
        return actualizadoEn;
    }

    public UUID getActualizadoPor() {
        return actualizadoPor;
    }

    /**
     * Fuerza un UPDATE (y con él, la versión siguiente) aunque solo hayan cambiado entidades hijas, para que el
     * bloqueo optimista proteja al conjunto. La fecha definitiva la pone la auditoría de Spring Data.
     */
    protected void marcarModificada() {
        this.actualizadoEn = Instant.now();
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        // Solo por id: los UUID son únicos globalmente y así funciona con proxies de Hibernate.
        return o instanceof EntidadBase otra && id.equals(otra.getId());
    }

    @Override
    public final int hashCode() {
        return id.hashCode();
    }
}
