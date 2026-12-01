-- Bitácora inmutable: solo INSERT. Un trigger impide UPDATE y DELETE.
CREATE TABLE auditoria (
    id          uuid PRIMARY KEY,
    ocurrido_en timestamptz NOT NULL DEFAULT now(),
    usuario_id  uuid,
    terminal    varchar(64),
    ip          varchar(64),
    accion      varchar(60) NOT NULL,
    entidad     varchar(60),
    entidad_id  uuid,
    detalle     jsonb
);
CREATE INDEX ix_auditoria_ocurrido_en ON auditoria (ocurrido_en);
CREATE INDEX ix_auditoria_usuario ON auditoria (usuario_id, ocurrido_en);
CREATE INDEX ix_auditoria_entidad ON auditoria (entidad, entidad_id);

CREATE FUNCTION auditoria_inmutable() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'La bitácora de auditoría no se puede modificar ni borrar';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER tr_auditoria_inmutable
    BEFORE UPDATE OR DELETE ON auditoria
    FOR EACH ROW EXECUTE FUNCTION auditoria_inmutable();
