-- Catálogo V7 (ADR-028): proveedores y lo que cada uno vende de cada producto.

CREATE TABLE proveedor (
    id              uuid PRIMARY KEY,
    version         bigint       NOT NULL DEFAULT 0,
    nombre          varchar(120) NOT NULL,
    rfc             varchar(13),
    activo          boolean      NOT NULL DEFAULT true,
    legacy_odoo_id  integer UNIQUE,
    creado_en       timestamptz  NOT NULL DEFAULT now(),
    creado_por      uuid,
    actualizado_en  timestamptz  NOT NULL DEFAULT now(),
    actualizado_por uuid
);
CREATE UNIQUE INDEX ux_proveedor_nombre ON proveedor (lower(nombre));
-- El RFC identificará al emisor del XML (S5). Los genéricos del SAT sí se pueden repetir.
CREATE UNIQUE INDEX ux_proveedor_rfc ON proveedor (rfc) WHERE rfc NOT IN ('XAXX010101000', 'XEXX010101000');

CREATE TABLE producto_proveedor (
    id               uuid PRIMARY KEY,
    version          bigint        NOT NULL DEFAULT 0,
    producto_id      uuid          NOT NULL REFERENCES producto (id) ON DELETE CASCADE,
    proveedor_id     uuid          NOT NULL REFERENCES proveedor (id),
    codigo           varchar(60),                                   -- con el que factura el proveedor
    unidad_compra_id uuid          NOT NULL REFERENCES unidad_medida (id),
    factor_compra    numeric(14,3) NOT NULL CHECK (factor_compra > 0), -- unidades base por unidad de compra
    ultimo_costo     numeric(14,2) CHECK (ultimo_costo >= 0),       -- sin IVA, por unidad de compra
    creado_en        timestamptz   NOT NULL DEFAULT now(),
    creado_por       uuid,
    actualizado_en   timestamptz   NOT NULL DEFAULT now(),
    actualizado_por  uuid,
    UNIQUE (producto_id, proveedor_id)
);
-- Dos proveedores pueden usar la misma clave; un mismo proveedor, no.
CREATE UNIQUE INDEX ux_producto_proveedor_codigo ON producto_proveedor (proveedor_id, upper(codigo));
CREATE INDEX ix_producto_proveedor_codigo ON producto_proveedor (upper(codigo));

-- El código del proveedor ahora vive con su proveedor. De los capturados en V5 no se sabe de quién son: pasan a
-- REFERENCIA para que se sigan encontrando, salvo los que el producto ya tenía como referencia. Si alguno choca con
-- la referencia de otro producto la migración falla a propósito: hay que decidir a mano, no perder el código.
DELETE FROM producto_codigo c
WHERE c.tipo = 'PROVEEDOR'
  AND EXISTS (SELECT 1 FROM producto_codigo r
              WHERE r.tipo = 'REFERENCIA' AND r.producto_id = c.producto_id AND upper(r.codigo) = upper(c.codigo));
UPDATE producto_codigo SET tipo = 'REFERENCIA' WHERE tipo = 'PROVEEDOR';
ALTER TABLE producto_codigo
    DROP CONSTRAINT producto_codigo_tipo_check,
    ADD CONSTRAINT producto_codigo_tipo_check CHECK (tipo IN ('BARRAS', 'REFERENCIA'));
