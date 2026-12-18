-- Catálogo (Sprint S1): unidades de medida con clave SAT, categorías, productos con SKU interno,
-- precios con IVA incluido, códigos de barras múltiples y búsqueda difusa con pg_trgm.

CREATE TABLE unidad_medida (
    id               uuid PRIMARY KEY,
    version          bigint      NOT NULL DEFAULT 0,
    codigo           varchar(20) NOT NULL UNIQUE,
    nombre           varchar(60) NOT NULL,
    clave_sat        varchar(5)  NOT NULL,            -- catálogo c_ClaveUnidad del CFDI 4.0
    permite_fraccion boolean     NOT NULL DEFAULT false, -- se vende 0.5 m³ de arena, no media pieza
    activa           boolean     NOT NULL DEFAULT true,
    creado_en        timestamptz NOT NULL DEFAULT now(),
    creado_por       uuid,
    actualizado_en   timestamptz NOT NULL DEFAULT now(),
    actualizado_por  uuid
);

-- Unidades iniciales. Confirmar las claves SAT con el contador antes de timbrar en real.
INSERT INTO unidad_medida (id, codigo, nombre, clave_sat, permite_fraccion) VALUES
    ('0193f2a0-0000-7000-8000-000000000201', 'PZA',   'Pieza',         'H87', false),
    ('0193f2a0-0000-7000-8000-000000000202', 'CAJA',  'Caja',          'XBX', false),
    ('0193f2a0-0000-7000-8000-000000000203', 'PAQ',   'Paquete',       'XPK', false),
    ('0193f2a0-0000-7000-8000-000000000204', 'JGO',   'Juego',         'SET', false),
    ('0193f2a0-0000-7000-8000-000000000205', 'ROLLO', 'Rollo',         'XRO', false),
    ('0193f2a0-0000-7000-8000-000000000206', 'BULTO', 'Bulto / saco',  'XSA', false),
    ('0193f2a0-0000-7000-8000-000000000207', 'KG',    'Kilogramo',     'KGM', true),
    ('0193f2a0-0000-7000-8000-000000000208', 'M',     'Metro',         'MTR', true),
    ('0193f2a0-0000-7000-8000-000000000209', 'M2',    'Metro cuadrado', 'MTK', true),
    ('0193f2a0-0000-7000-8000-000000000210', 'M3',    'Metro cúbico',  'MTQ', true),
    ('0193f2a0-0000-7000-8000-000000000211', 'L',     'Litro',         'LTR', true);

CREATE TABLE categoria (
    id              uuid PRIMARY KEY,
    version         bigint      NOT NULL DEFAULT 0,
    nombre          varchar(80) NOT NULL,
    activa          boolean     NOT NULL DEFAULT true,
    creado_en       timestamptz NOT NULL DEFAULT now(),
    creado_por      uuid,
    actualizado_en  timestamptz NOT NULL DEFAULT now(),
    actualizado_por uuid
);
CREATE UNIQUE INDEX ux_categoria_nombre ON categoria (lower(nombre));

-- Consecutivo del SKU interno (FER-000123). Una secuencia basta: no importa si quedan huecos.
CREATE SEQUENCE producto_sku_seq;

-- Cada fila es una unidad vendible (en Shopify equivale a una variante). Agrupar variantes en un
-- "producto padre" se agregará después con una columna nullable, sin reestructurar.
CREATE TABLE producto (
    id              uuid PRIMARY KEY,
    version         bigint        NOT NULL DEFAULT 0,
    sku             varchar(30)   NOT NULL UNIQUE,
    nombre          varchar(200)  NOT NULL,
    descripcion     varchar(2000),
    marca           varchar(80),
    categoria_id    uuid REFERENCES categoria (id),
    unidad_id       uuid          NOT NULL REFERENCES unidad_medida (id),
    clave_sat       varchar(8)    NOT NULL DEFAULT '01010101',  -- c_ClaveProdServ del CFDI 4.0
    precio_menudeo  numeric(14,2) NOT NULL CHECK (precio_menudeo >= 0),  -- IVA incluido
    precio_mayoreo  numeric(14,2) CHECK (precio_mayoreo >= 0),           -- IVA incluido
    costo           numeric(14,2) CHECK (costo >= 0),                    -- sin IVA; solo con COSTO_VER
    tasa_iva        numeric(5,4)  NOT NULL DEFAULT 0.16,
    activo          boolean       NOT NULL DEFAULT true,
    legacy_odoo_id  integer,
    -- Texto normalizado (minúsculas, sin acentos) de sku + nombre + marca + códigos; lo llena la app.
    texto_busqueda  varchar(1000) NOT NULL,
    creado_en       timestamptz   NOT NULL DEFAULT now(),
    creado_por      uuid,
    actualizado_en  timestamptz   NOT NULL DEFAULT now(),
    actualizado_por uuid
);
CREATE INDEX ix_producto_busqueda_trgm ON producto USING gin (texto_busqueda gin_trgm_ops);
CREATE INDEX ix_producto_nombre ON producto (lower(nombre));
CREATE INDEX ix_producto_categoria ON producto (categoria_id);
CREATE UNIQUE INDEX ux_producto_legacy_odoo ON producto (legacy_odoo_id) WHERE legacy_odoo_id IS NOT NULL;

-- Un producto puede tener varios códigos de barras (el del fabricante, el de la caja, uno interno...).
CREATE TABLE producto_codigo_barras (
    producto_id uuid        NOT NULL REFERENCES producto (id) ON DELETE CASCADE,
    codigo      varchar(60) NOT NULL UNIQUE
);
CREATE INDEX ix_producto_codigo_barras_producto ON producto_codigo_barras (producto_id);
