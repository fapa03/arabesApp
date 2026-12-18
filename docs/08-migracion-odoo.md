---
tipo: flujo
estado: en-curso
modulo: migracion
ultima_revision: 2026-12-18
---

# 08 · Migración desde Odoo

## Qué se extrae

| Tabla en Odoo | Qué tiene | Destino |
|---|---|---|
| `product_template` / `product_product` | Producto y variantes | `producto` |
| `product_category`, `uom_uom` | Categorías y unidades | `categoria`, `unidad` |
| `product_supplierinfo` | Código y precio por proveedor | `producto_proveedor` |
| `stock_warehouse`, `stock_location` | Almacenes y ubicaciones | `almacen`, `ubicacion` |
| `stock_quant` | Existencia por ubicación | Solo referencia (manda el conteo físico) |
| `stock_warehouse_orderpoint` | Reglas de mínimos y máximos | `regla_min_max` |
| `res_partner` | Clientes y proveedores (con RFC) | `cliente`, `proveedor` |
| `pos_order`, `pos_order_line`, `sale_order` | Ventas históricas | Resumen para dashboards |
| `account_move`, `account_payment` | Facturas y pagos | Saldos iniciales de CxC (Fase 2) |

## Cómo extraer (en orden de preferencia)

1. **Acceso a la BD** (el servidor de Odoo es on premise): réplica o `pg_dump` de solo lectura.
2. **API externa de Odoo** (XML-RPC o JSON-RPC) con un usuario de consulta (incluido en la orden de servicio de la Fase 0).
3. **Último recurso:** exportaciones a Excel desde la interfaz.

## Proceso

1. **Extracción de prueba en la Fase 0:** medir calidad (duplicados, sin código de barras, sin clave SAT, RFC mal capturado).
2. **Scripts ETL** versionados en `migracion/` (carpeta por crear): Odoo → tablas temporales `migr_*` → limpieza →
   tablas finales, conservando `legacy_odoo_id`.
3. **Ensayos:** al menos 2 migraciones completas en staging antes del día real.
4. **Limpieza con el cliente:** Excel con productos dudosos para que los corrija.
5. **Día del arranque:** catálogo y clientes migrados, **conteo físico** como existencia inicial, folios desde 1
   (o desde el siguiente número de Odoo si lo prefieren).
6. **Operación en paralelo** 1 semana: se vende en Cobalion y el gerente compara contra Odoo.

## Primer export de productos (dic 2026)

Export desde la interfaz de Odoo (*Inventario → Productos → Exportar*, CSV en `cp1252`). **El archivo no se sube al
repo**: contiene costos y precios. Campos: ID, Nombre, Referencia interna, Código de barras, Precio de venta, Costo,
Unidad de medida, UdM de compra, Tipo de producto, Activo, Se puede vender, Impuestos del cliente, Categoría de UNSPSC,
Categoría del producto.

### Hallazgos (2,727 productos, todos activos)
| Tema | Hallazgo | Qué se hace al importar |
|---|---|---|
| IDs | Únicos | → `legacy_odoo_id` |
| Códigos de barras | 1,815, **ninguno repetido**; casi todos EAN-13; 3 no numéricos | Tipo *barras*; los no numéricos al reporte |
| Precios | **Sin IVA** en Odoo (× 1.16 dan pesos cerrados en 1,780 casos) | Precio × 1.16 redondeado a centavos (D-23) |
| Productos basura | 216 con nombre `,` `"` `*` `0` `....`, casi todos con precio 0 o 1 | **No se importan**; van al reporte |
| Referencia interna | 938 con 3 partes (`P727 / 46050 / CAB-8N`): es la clave de la etiqueta | Código tipo *referencia* (completa y por partes) |
| Categoría | 3 niveles: `Ferreteria / <marca o proveedor> / <categoría>`; 358 en "All" | Categoría = 3er nivel; 2º nivel → marca si es marca conocida |
| Duplicados por proveedor | El mismo producto existe por cada proveedor (ej. codo CPVC 3/4") | Reporte de posibles duplicados → se funden con `producto_proveedor` |
| "FACTURADO" | Pares "X" / "X FACTURADO" con precio distinto | Se funden: lista de precios *Facturado* ([ADR-028](decisiones/ADR-028-modelo-productos-inventario-precios.md)) |
| Unidades | Unidades, m, kg, m³, Bolsa, Juego, Set, Par, Caja, Saco, Horas. UdM de compra = UdM de venta siempre | Par, Bolsa, Hora y Servicio ya existen (V5). Casos como cable "por caja" con precio por metro → presentaciones |
| Costo > precio | 22 casos (mayoría por la unidad mal capturada) | Al reporte |
| Clave SAT (UNSPSC) | 2,572 con clave; 155 vacías | Se toma el código numérico |
| No vendibles | 87 ("Se puede vender" = falso; 41 sin contar basura) | Se importan **inactivos** |
| Nombres | 410 con espacios de más; 5 referencias repetidas | Se limpian / al reporte |
| "Grupo familia" | Vacío en todos | No se usa; el producto padre se arma por nombre |

## Datos por confirmar en la Fase 0

- [x] ¿Cuántos SKUs hay y cómo se codifican? ¿Tienen código de barras? → 2,727; ver hallazgos arriba
- [x] ¿Cuántos productos tienen **clave SAT** capturada? → 2,572 de 2,727
- [ ] ¿Venden por unidades distintas? Lista de los casos (pieza/caja/millar, m³/bulto). *Odoo no lo refleja: la UdM de compra siempre es igual a la de venta*
- [ ] ¿Quién tiene acceso administrador a la BD de Odoo?
- [ ] ¿Usan el CRM de Odoo? ¿Para qué?
