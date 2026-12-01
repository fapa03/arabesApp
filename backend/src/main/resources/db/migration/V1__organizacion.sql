-- Convenciones (plan, sección 8): id UUIDv7 generado por la app, version para bloqueo
-- optimista, creado_en/por y actualizado_en/por en todas las tablas, sucursal_id en lo operativo.

CREATE EXTENSION IF NOT EXISTS pg_trgm;   -- búsqueda difusa de productos (catálogo)

CREATE TABLE sucursal (
    id              uuid PRIMARY KEY,
    version         bigint       NOT NULL DEFAULT 0,
    codigo          varchar(20)  NOT NULL UNIQUE,
    nombre          varchar(120) NOT NULL,
    direccion       varchar(300),
    activa          boolean      NOT NULL DEFAULT true,
    creado_en       timestamptz  NOT NULL DEFAULT now(),
    creado_por      uuid,
    actualizado_en  timestamptz  NOT NULL DEFAULT now(),
    actualizado_por uuid
);

INSERT INTO sucursal (id, codigo, nombre, direccion)
VALUES ('0193f2a0-0000-7000-8000-000000000001', 'MATRIZ', 'Arabes Ferretería - Matriz', 'Los Mochis, Sinaloa');
