-- Catálogo V5 (ADR-028): códigos con tipo, unidades Par / Bolsa / Hora / Servicio y presentaciones.

-- BARRAS: los del escáner. REFERENCIA: la clave de la etiqueta ("P727 / 46050 / CAB-8N").
-- PROVEEDOR: con el que factura el proveedor.
CREATE TABLE producto_codigo (
    producto_id uuid        NOT NULL REFERENCES producto (id) ON DELETE CASCADE,
    tipo        varchar(20) NOT NULL CHECK (tipo IN ('BARRAS', 'REFERENCIA', 'PROVEEDOR')),
    codigo      varchar(60) NOT NULL
);
-- Único por tipo sin distinguir mayúsculas: "cab-8n" y "CAB-8N" son el mismo código.
CREATE UNIQUE INDEX ux_producto_codigo_tipo_codigo ON producto_codigo (tipo, upper(codigo));
CREATE INDEX ix_producto_codigo_codigo ON producto_codigo (upper(codigo));
CREATE INDEX ix_producto_codigo_producto ON producto_codigo (producto_id);

INSERT INTO producto_codigo (producto_id, tipo, codigo)
SELECT producto_id, 'BARRAS', codigo FROM producto_codigo_barras;

-- Se borra en la misma versión porque todavía no hay producción que conviva con la tabla vieja.
DROP TABLE producto_codigo_barras;

-- Claves verificadas en c_ClaveUnidad de CFDI 4.0 (copia de phpcfdi/resources-sat-catalogs, 18 dic 2026).
INSERT INTO unidad_medida (id, codigo, nombre, clave_sat, permite_fraccion) VALUES
    ('0193f2a0-0000-7000-8000-000000000212', 'PAR',   'Par',      'PR',  false),
    ('0193f2a0-0000-7000-8000-000000000213', 'BOLSA', 'Bolsa',    'XBG', false),
    ('0193f2a0-0000-7000-8000-000000000214', 'HORA',  'Hora',     'HUR', true),
    ('0193f2a0-0000-7000-8000-000000000215', 'SERV',  'Servicio', 'E48', false);

-- Otra forma de vender el mismo producto: una caja de 100 m descuenta 100 de la unidad base.
CREATE TABLE presentacion (
    id              uuid PRIMARY KEY,
    version         bigint        NOT NULL DEFAULT 0,
    producto_id     uuid          NOT NULL REFERENCES producto (id) ON DELETE CASCADE,
    unidad_id       uuid          NOT NULL REFERENCES unidad_medida (id),
    factor          numeric(14,3) NOT NULL CHECK (factor > 0),  -- unidades base que contiene
    codigo_barras   varchar(60),
    precio          numeric(14,2) CHECK (precio >= 0),          -- IVA incluido; null = precio base × factor
    creado_en       timestamptz   NOT NULL DEFAULT now(),
    creado_por      uuid,
    actualizado_en  timestamptz   NOT NULL DEFAULT now(),
    actualizado_por uuid,
    -- Diferida: al editar se puede pasar un código de una presentación a otra en la misma transacción.
    CONSTRAINT ux_presentacion_codigo_barras UNIQUE (codigo_barras) DEFERRABLE INITIALLY DEFERRED
);
CREATE INDEX ix_presentacion_producto ON presentacion (producto_id);
CREATE INDEX ix_presentacion_codigo ON presentacion (upper(codigo_barras));
