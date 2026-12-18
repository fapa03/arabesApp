# 04 · Modelo de datos

## Convenciones (obligatorias en toda tabla nueva)

| Regla | Detalle |
|---|---|
| **IDs** | `id uuid` UUIDv7 **generado por la aplicación** (`UuidV7.nuevo()` o enviado por el cliente para el modo sin internet). Nunca secuencias para IDs |
| **Bloqueo optimista** | `version bigint NOT NULL DEFAULT 0`. En JPA, `version == null` significa entidad nueva |
| **Auditoría de columnas** | `creado_en timestamptz`, `creado_por uuid`, `actualizado_en timestamptz`, `actualizado_por uuid` (los llena Spring Data con el usuario en sesión) |
| **Dinero** | `NUMERIC(14,2)` en BD y `BigDecimal` en Java. **Nunca** `float`/`double` |
| **Cantidades** | `NUMERIC(14,3)` (se vende 0.5 m³ de arena) |
| **Fechas** | `timestamptz` y `Instant`. La JVM trabaja en UTC (`hibernate.jdbc.time_zone=UTC`) |
| **Sucursal** | `sucursal_id` en toda tabla operativa (ventas, inventario, cajas, folios) desde el día uno |
| **Borrado** | Lógico (estado/`activo`) en documentos. Nunca `DELETE` de ventas, notas, CFDI, movimientos |
| **Migración** | `legacy_odoo_id` en todo lo que venga de Odoo |
| **Nombres** | Tablas y columnas en español, singular, `snake_case` (`usuario_rol`, `nombre_completo`) |
| **Enums** | Se guardan como `varchar` con el nombre del enum (`@Enumerated(STRING)`) |
| **JSON** | `jsonb` (ej. `auditoria.detalle`) |

## Migraciones Flyway

Ubicación: `backend/src/main/resources/db/migration/`. Nombre: `V{n}__{modulo_o_tema}.sql`.

| Versión | Contenido |
|---|---|
| `V1__organizacion.sql` | Extensión `pg_trgm`; tabla `sucursal`; sucursal `MATRIZ` sembrada (id fijo `0193f2a0-0000-7000-8000-000000000001`) |
| `V2__identidad.sql` | `rol`, `rol_permiso`, `usuario` (username único sin distinguir mayúsculas), `usuario_rol`, `usuario_sucursal`; 7 roles sembrados con sus permisos |
| `V3__auditoria.sql` | `auditoria` (bitácora) + trigger `tr_auditoria_inmutable` que bloquea UPDATE/DELETE |
| `V4__catalogo.sql` | `unidad_medida` (11 sembradas con clave SAT, ids fijos `...0201`–`...0211`), `categoria`, secuencia `producto_sku_seq`, `producto`, `producto_codigo_barras`; índice GIN trigram sobre `producto.texto_busqueda` |
| `V5__catalogo_codigos_presentaciones.sql` | `producto_codigo` con tipo (reemplaza a `producto_codigo_barras`, con sus datos), `presentacion`, unidades `PAR`, `BOLSA`, `HORA`, `SERV` (ids `...0212`–`...0215`) |
| `V6__catalogo_mayoreo_etiquetas.sql` | `producto.mayoreo_desde`, `etiqueta`, `producto_etiqueta`, `regla_precio` |
| `V7__catalogo_proveedores.sql` | `proveedor`, `producto_proveedor`; `producto_codigo` deja de tener tipo `PROVEEDOR` (los que había pasan a `REFERENCIA`) |

Reglas:
- **Nunca editar una migración ya aplicada** en `main`. Siempre una nueva.
- Migraciones **compatibles hacia atrás**: primero se agrega la columna, después se usa y al final se borra la vieja
  (así un despliegue nunca rompe la tienda).
- Spring Modulith crea su tabla `event_publication` al arrancar (no está en Flyway).

## Tablas actuales

```mermaid
erDiagram
  SUCURSAL ||--o{ USUARIO_SUCURSAL : ""
  USUARIO ||--o{ USUARIO_SUCURSAL : ""
  USUARIO ||--o{ USUARIO_ROL : ""
  ROL ||--o{ USUARIO_ROL : ""
  ROL ||--o{ ROL_PERMISO : ""
  AUDITORIA }o--o| USUARIO : "usuario_id (sin FK)"
  PRODUCTO }o--|| UNIDAD_MEDIDA : "se vende en"
  PRODUCTO }o--o| CATEGORIA : ""
  PRODUCTO ||--o{ PRODUCTO_CODIGO : "barras / referencia"
  PRODUCTO ||--o{ PRESENTACION : "caja de 100"
  PRESENTACION }o--|| UNIDAD_MEDIDA : ""
  PRODUCTO }o--o{ ETIQUETA : "producto_etiqueta"
  ETIQUETA ||--o| REGLA_PRECIO : "+% al facturar"
  PRODUCTO ||--o{ PRODUCTO_PROVEEDOR : "código, unidad y costo"
  PRODUCTO_PROVEEDOR }o--|| PROVEEDOR : ""
```

### Catálogo (V4)
| Columna de `producto` | Detalle |
|---|---|
| `sku` | Único. Se genera `FER-000123` (prefijo `app.catalogo.prefijo-sku`, variable `PREFIJO_SKU`) si no se captura |
| `precio_menudeo`, `precio_mayoreo` | `NUMERIC(14,2)`, **con IVA** (D-23). Mayoreo opcional, ver V6 |
| `costo` | Sin IVA. Solo se ve y se edita con `COSTO_VER` |
| `clave_sat` | `c_ClaveProdServ`; `01010101` si no se captura. La unidad trae su `c_ClaveUnidad` |
| `texto_busqueda` | sku + nombre + marca + códigos, normalizado en Java (`TextoBusqueda`). **Si cambian las reglas de normalización hay que recalcularlo** |
| `legacy_odoo_id` | Único cuando no es nulo |

### Códigos y presentaciones (V5)
- **`producto_codigo`**: único por tipo, sin distinguir mayúsculas. De una referencia (`P727 / 46050 / CAB-8N`) se guarda solo
  la completa; sus partes (3 caracteres o más) se buscan exactas, pueden repetirse y entonces salen todos (D-31).
- **`presentacion.factor`**: unidades base que contiene. Entero si la unidad base no se vende en fracciones.
- **`presentacion.precio`**: con IVA; vacío = precio menudeo × factor.
- **`presentacion.codigo_barras`** no puede repetirse en otra presentación ni como código `BARRAS` de un producto. Lo segundo
  lo valida `CatalogoService` (son dos tablas).

### Mayoreo y etiquetas (V6, D-32)
- **`producto.mayoreo_desde`**: cantidad mínima en unidad base. El API exige precio y mínimo juntos; un producto anterior a
  V6 con precio pero sin mínimo no tiene mayoreo hasta configurarlo.
- **`regla_precio.porcentaje_factura`**: una por etiqueta, mayor a 0 y hasta 100. Solo cuentan las etiquetas activas; con varias
  se usa el porcentaje más alto. Se aplica al precio público y al de las presentaciones, redondeado a centavos.

### Proveedores (V7, D-33)
- **`proveedor`**: nombre único sin distinguir mayúsculas; RFC opcional y único, salvo los genéricos del SAT.
- **`producto_proveedor`**: un renglón por producto y proveedor. `codigo` es único **dentro de cada proveedor**: dos pueden usar
  la misma clave y entonces la búsqueda devuelve ambos productos.
- **`factor_compra`**: unidades base que trae la unidad de compra (caja de 100 m = 100); 1 si se compra como se vende.
- **`ultimo_costo`**: sin IVA y **por unidad de compra**. Es independiente de `producto.costo`, que va por unidad base.

## Modelo objetivo (núcleo de la Fase 1–2)

```mermaid
erDiagram
  SUCURSAL ||--o{ ALMACEN : tiene
  ALMACEN ||--o{ UBICACION : tiene
  PRODUCTO ||--o{ CODIGO_BARRAS : tiene
  PRODUCTO ||--o{ EXISTENCIA : "saldo por ubicación"
  UBICACION ||--o{ EXISTENCIA : contiene
  PRODUCTO ||--o{ MOVIMIENTO_INV : registra
  UBICACION ||--o{ MOVIMIENTO_INV : "origen/destino"
  PRODUCTO ||--o{ REGLA_MIN_MAX : tiene
  CLIENTE ||--o{ PERSONA_AUTORIZADA : tiene
  CLIENTE ||--o{ DIRECCION_ENTREGA : tiene
  CLIENTE ||--o| CUENTA_CREDITO : tiene
  NOTA ||--|{ NOTA_LINEA : contiene
  NOTA ||--o{ PAGO : "se paga con"
  NOTA }o--o| CLIENTE : para
  NOTA }o--o| CFDI : "se factura en"
  CUENTA_CREDITO ||--o{ MOVIMIENTO_CXC : "cargos y abonos"
  ORDEN_COMPRA ||--o{ RECEPCION : "se recibe en"
  RECEPCION ||--|{ RECEPCION_LINEA : contiene
```

**Compatible con Shopify desde ahora:** producto con **variantes** opcionales (medida, color), SKU y código de barras
por variante, imágenes ordenadas y existencias por ubicación. La integración futura es un *mapeo*, no una reestructura.

## Folios únicos

Problema reportado en Odoo (caso 6): folios duplicados entre terminales.

1. **ID interno** = UUIDv7, lo genera la terminal, nunca se muestra.
2. **Folio visible** = `{sucursal}-{tipo}-{consecutivo}`, ej. `M1-N-000245`.
   Tipos: `N` nota, `Q` cotización, `R` recepción, `D` devolución, `T` traspaso, `OC` orden de compra.
3. El consecutivo sale de la tabla `serie_folio` con `UPDATE ... RETURNING` **dentro de la misma transacción** que
   guarda el documento: dos terminales no pueden obtener el mismo número, y si la transacción falla el número no se
   consume (**sin huecos**).
4. `UNIQUE (sucursal_id, tipo, consecutivo)` como red de seguridad.
5. El folio lo asigna **el servidor** al "Enviar a caja", nunca la terminal.
6. **Contingencia:** cada caja tiene su serie propia (`M1-K1-000031`), no choca aunque no haya comunicación.
7. **Cancelar no borra:** el folio queda con estado `CANCELADA`, motivo y quién autorizó.
8. Sucursal nueva = fila nueva de configuración (`M2-...`).

## Inventario como libro mayor

- **Existencia = suma de movimientos** por producto y ubicación. La tabla `existencia` (saldo) se actualiza en la misma
  transacción para leer rápido.
- **Tipos de movimiento:** recepción de compra, venta, cancelación, devolución de cliente, devolución a proveedor,
  traspaso entre ubicaciones, traspaso entre sucursales, ajuste por conteo, merma, consumo en renta (Fase 3).
- **Costo:** promedio ponderado (AVCO, igual que Odoo por defecto).
- **Existencias negativas:** configurable; recomendación: permitir con advertencia y alerta al gerente.

## Búsqueda

- `pg_trgm` con índice GIN sobre `producto.texto_busqueda` (ver D-25 y `BusquedaProductos`).
- **Vistas materializadas** para dashboards, refrescadas cada pocos minutos.
