CREATE TABLE rol (
    id              uuid PRIMARY KEY,
    version         bigint      NOT NULL DEFAULT 0,
    codigo          varchar(40) NOT NULL UNIQUE,
    nombre          varchar(80) NOT NULL,
    creado_en       timestamptz NOT NULL DEFAULT now(),
    creado_por      uuid,
    actualizado_en  timestamptz NOT NULL DEFAULT now(),
    actualizado_por uuid
);

CREATE TABLE rol_permiso (
    rol_id  uuid        NOT NULL REFERENCES rol (id) ON DELETE CASCADE,
    permiso varchar(60) NOT NULL,
    PRIMARY KEY (rol_id, permiso)
);

CREATE TABLE usuario (
    id              uuid PRIMARY KEY,
    version         bigint       NOT NULL DEFAULT 0,
    username        varchar(60)  NOT NULL,
    nombre_completo varchar(120) NOT NULL,
    password_hash   varchar(200) NOT NULL,
    activo          boolean      NOT NULL DEFAULT true,
    creado_en       timestamptz  NOT NULL DEFAULT now(),
    creado_por      uuid,
    actualizado_en  timestamptz  NOT NULL DEFAULT now(),
    actualizado_por uuid
);
CREATE UNIQUE INDEX ux_usuario_username ON usuario (lower(username));

CREATE TABLE usuario_rol (
    usuario_id uuid NOT NULL REFERENCES usuario (id) ON DELETE CASCADE,
    rol_id     uuid NOT NULL REFERENCES rol (id),
    PRIMARY KEY (usuario_id, rol_id)
);

CREATE TABLE usuario_sucursal (
    usuario_id  uuid NOT NULL REFERENCES usuario (id) ON DELETE CASCADE,
    sucursal_id uuid NOT NULL REFERENCES sucursal (id),
    PRIMARY KEY (usuario_id, sucursal_id)
);

-- Roles iniciales (plan, sección 7.5). Se pueden editar desde el admin.
-- Las acciones que requieren PIN del gerente no se asignan al rol.
INSERT INTO rol (id, codigo, nombre) VALUES
    ('0193f2a0-0000-7000-8000-000000000101', 'ADMIN',    'Administrador'),
    ('0193f2a0-0000-7000-8000-000000000102', 'GERENTE',  'Gerente'),
    ('0193f2a0-0000-7000-8000-000000000103', 'VENDEDOR', 'Vendedor'),
    ('0193f2a0-0000-7000-8000-000000000104', 'CAJERO',   'Cajero'),
    ('0193f2a0-0000-7000-8000-000000000105', 'ALMACEN',  'Almacén'),
    ('0193f2a0-0000-7000-8000-000000000106', 'CHOFER',   'Chofer'),
    ('0193f2a0-0000-7000-8000-000000000107', 'CONTADOR', 'Contador');

INSERT INTO rol_permiso (rol_id, permiso)
SELECT r.id, p.permiso
FROM rol r
JOIN (VALUES
    ('ADMIN', 'PRODUCTO_CONSULTAR'), ('ADMIN', 'NOTA_CREAR'), ('ADMIN', 'DESCUENTO_HASTA_LIMITE'),
    ('ADMIN', 'DESCUENTO_SOBRE_LIMITE'), ('ADMIN', 'CAJA_COBRAR'), ('ADMIN', 'CAJA_CORTE'),
    ('ADMIN', 'NOTA_CANCELAR'), ('ADMIN', 'CREDITO_CARGAR'), ('ADMIN', 'CREDITO_EXCEDIDO'),
    ('ADMIN', 'CLIENTE_ALTA_BASICA'), ('ADMIN', 'CLIENTE_ADMINISTRAR'), ('ADMIN', 'CATALOGO_ADMINISTRAR'),
    ('ADMIN', 'COSTO_VER'), ('ADMIN', 'COMPRA_BORRADOR'), ('ADMIN', 'COMPRA_ADMINISTRAR'),
    ('ADMIN', 'INVENTARIO_RECEPCION'), ('ADMIN', 'INVENTARIO_AJUSTE'), ('ADMIN', 'MINMAX_ADMINISTRAR'),
    ('ADMIN', 'NOTIFICACION_STOCK'), ('ADMIN', 'DASHBOARD_TODO'), ('ADMIN', 'DASHBOARD_FINANCIERO'),
    ('ADMIN', 'CFDI_FACTURAR'), ('ADMIN', 'CFDI_CANCELAR'), ('ADMIN', 'ENTREGA_ADMINISTRAR'),
    ('ADMIN', 'SISTEMA_ADMINISTRAR'),

    ('GERENTE', 'PRODUCTO_CONSULTAR'), ('GERENTE', 'NOTA_CREAR'), ('GERENTE', 'DESCUENTO_HASTA_LIMITE'),
    ('GERENTE', 'DESCUENTO_SOBRE_LIMITE'), ('GERENTE', 'CAJA_COBRAR'), ('GERENTE', 'CAJA_CORTE'),
    ('GERENTE', 'NOTA_CANCELAR'), ('GERENTE', 'CREDITO_CARGAR'), ('GERENTE', 'CREDITO_EXCEDIDO'),
    ('GERENTE', 'CLIENTE_ALTA_BASICA'), ('GERENTE', 'CLIENTE_ADMINISTRAR'), ('GERENTE', 'CATALOGO_ADMINISTRAR'),
    ('GERENTE', 'COSTO_VER'), ('GERENTE', 'COMPRA_BORRADOR'), ('GERENTE', 'COMPRA_ADMINISTRAR'),
    ('GERENTE', 'INVENTARIO_RECEPCION'), ('GERENTE', 'INVENTARIO_AJUSTE'), ('GERENTE', 'MINMAX_ADMINISTRAR'),
    ('GERENTE', 'NOTIFICACION_STOCK'), ('GERENTE', 'DASHBOARD_SUCURSAL'),
    ('GERENTE', 'CFDI_FACTURAR'), ('GERENTE', 'CFDI_CANCELAR'), ('GERENTE', 'ENTREGA_ADMINISTRAR'),

    ('VENDEDOR', 'PRODUCTO_CONSULTAR'), ('VENDEDOR', 'NOTA_CREAR'), ('VENDEDOR', 'DESCUENTO_HASTA_LIMITE'),
    ('VENDEDOR', 'CLIENTE_ALTA_BASICA'), ('VENDEDOR', 'NOTIFICACION_STOCK'),

    ('CAJERO', 'PRODUCTO_CONSULTAR'), ('CAJERO', 'NOTA_CREAR'), ('CAJERO', 'DESCUENTO_HASTA_LIMITE'),
    ('CAJERO', 'CAJA_COBRAR'), ('CAJERO', 'CAJA_CORTE'), ('CAJERO', 'CREDITO_CARGAR'),
    ('CAJERO', 'CLIENTE_ALTA_BASICA'), ('CAJERO', 'CFDI_FACTURAR'),

    ('ALMACEN', 'PRODUCTO_CONSULTAR'), ('ALMACEN', 'COMPRA_BORRADOR'), ('ALMACEN', 'INVENTARIO_RECEPCION'),
    ('ALMACEN', 'NOTIFICACION_STOCK'),

    ('CHOFER', 'ENTREGA_PROPIAS'),

    -- Contador: lo de "solo lectura" se resolverá con permisos *_CONSULTAR por módulo.
    ('CONTADOR', 'PRODUCTO_CONSULTAR'), ('CONTADOR', 'COSTO_VER'), ('CONTADOR', 'DASHBOARD_FINANCIERO'),
    ('CONTADOR', 'CFDI_FACTURAR'), ('CONTADOR', 'CFDI_CANCELAR')
) AS p (rol, permiso) ON p.rol = r.codigo;
