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

## Datos por confirmar en la Fase 0

- [ ] ¿Cuántos SKUs hay y cómo se codifican? ¿Tienen código de barras?
- [ ] ¿Cuántos productos tienen **clave SAT** capturada?
- [ ] ¿Venden por unidades distintas? Lista de los casos (pieza/caja/millar, m³/bulto).
- [ ] ¿Quién tiene acceso administrador a la BD de Odoo?
- [ ] ¿Usan el CRM de Odoo? ¿Para qué?
