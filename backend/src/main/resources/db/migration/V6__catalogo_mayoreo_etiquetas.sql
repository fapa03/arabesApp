-- Catálogo V6 (ADR-028): mayoreo por producto y etiquetas con regla de precio al facturar.

-- Cantidad (en unidad base) a partir de la cual aplica precio_mayoreo. Los productos que ya tenían precio de
-- mayoreo lo conservan, pero no aplica hasta que el Gerente capture el mínimo.
ALTER TABLE producto
    ADD COLUMN mayoreo_desde numeric(14,3) CHECK (mayoreo_desde > 0),
    ADD CONSTRAINT ck_producto_mayoreo CHECK (mayoreo_desde IS NULL OR precio_mayoreo IS NOT NULL);

CREATE TABLE etiqueta (
    id              uuid PRIMARY KEY,
    version         bigint      NOT NULL DEFAULT 0,
    nombre          varchar(60) NOT NULL,
    activa          boolean     NOT NULL DEFAULT true,
    creado_en       timestamptz NOT NULL DEFAULT now(),
    creado_por      uuid,
    actualizado_en  timestamptz NOT NULL DEFAULT now(),
    actualizado_por uuid
);
CREATE UNIQUE INDEX ux_etiqueta_nombre ON etiqueta (lower(nombre));

CREATE TABLE producto_etiqueta (
    producto_id uuid NOT NULL REFERENCES producto (id) ON DELETE CASCADE,
    etiqueta_id uuid NOT NULL REFERENCES etiqueta (id),
    PRIMARY KEY (producto_id, etiqueta_id)
);
CREATE INDEX ix_producto_etiqueta_etiqueta ON producto_etiqueta (etiqueta_id);

-- Si la nota requiere factura, los productos con la etiqueta suben este porcentaje.
CREATE TABLE regla_precio (
    id                  uuid PRIMARY KEY,
    version             bigint       NOT NULL DEFAULT 0,
    etiqueta_id         uuid         NOT NULL UNIQUE REFERENCES etiqueta (id) ON DELETE CASCADE,
    porcentaje_factura  numeric(5,2) NOT NULL CHECK (porcentaje_factura > 0 AND porcentaje_factura <= 100),
    creado_en           timestamptz  NOT NULL DEFAULT now(),
    creado_por          uuid,
    actualizado_en      timestamptz  NOT NULL DEFAULT now(),
    actualizado_por     uuid
);
