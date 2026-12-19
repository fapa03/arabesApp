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
2. **Importador en el backend** (D-34), conservando `legacy_odoo_id`. Catálogo listo; faltan clientes y mínimos y máximos.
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
| "FACTURADO" | Pares "X" / "X FACTURADO" con precio distinto | Se funden: etiqueta con sobreprecio ([ADR-028](decisiones/ADR-028-modelo-productos-inventario-precios.md)) |
| Unidades | Unidades, m, kg, m³, Bolsa, Juego, Set, Par, Caja, Saco, Horas. UdM de compra = UdM de venta siempre | Par, Bolsa, Hora y Servicio ya existen (V5). Casos como cable "por caja" con precio por metro → presentaciones |
| Costo > precio | 22 casos (mayoría por la unidad mal capturada) | Al reporte |
| Clave SAT (UNSPSC) | 2,572 con clave; 155 vacías | Se toma el código numérico |
| No vendibles | 87 ("Se puede vender" = falso; 41 sin contar basura) | Se importan **inactivos** |
| Nombres | 410 con espacios de más; 5 referencias repetidas | Se limpian / al reporte |
| "Grupo familia" | Vacío en todos | No se usa; el producto padre se arma por nombre |

## Importador del catálogo

Vive en el backend (`catalogo/internal/{PlanOdoo,ImportadorOdoo,ImportarOdooComando}.java`) y da de alta con el mismo
servicio que la pantalla: mismas validaciones, SKU y bitácora (D-34). Se corre desde la línea de comandos y al terminar se apaga:

```bash
cd backend && ./mvnw -DskipTests package
# 1. Simular: no guarda nada y deja el reporte junto al export (siempre fuera del repo)
java -jar target/pos-backend-0.0.1-SNAPSHOT.jar --server.port=0 "--app.importar-odoo.archivo=<export.csv>"
# 2. Cargar, con las correcciones hechas en el reporte
java -jar target/pos-backend-0.0.1-SNAPSHOT.jar --server.port=0 "--app.importar-odoo.archivo=<export.csv>" \
  "--app.importar-odoo.decisiones=<reporte>/productos.csv" --app.importar-odoo.cargar=true
```

- La base es la de `DB_URL` (por defecto, la local). Sin el perfil `dev`, para no mezclar los productos de ejemplo.
- **Todo o nada**: con un solo error no se guarda nada. Se puede repetir: lo ya importado (`legacy_odoo_id`) se salta.
- `resumen.md` trae los conteos; `productos.csv`, un renglón por producto con lo que se hará y por qué, primero lo dudoso.
- En `productos.csv` se pueden corregir **Acción**, **Destino**, **Unidad**, **Precio con IVA** y **Costo sin IVA**. Lo demás se lee
  siempre del export, porque Excel altera códigos y medidas.
- Acciones: `IMPORTAR`, `INACTIVO` (entra sin poderse vender), `OMITIR` y `FUSIONAR` (pasa sus códigos y su proveedor al
  producto cuyo ID se pone en Destino).

### Reglas que aplica solo
| Caso | Qué hace |
|---|---|
| Nombre sin al menos 3 letras (`.`, `-`, `15027`) | Se omite. Si tiene código o precio, el motivo lo dice, para rescatarlo en Odoo |
| Solo tiene nombre: sin precio, costo ni códigos | Se omite |
| Precio que al sumar IVA queda a un centavo de uno cerrado (75.01) | Se usa el cerrado (75.00): Odoo lo había redondeado sin IVA |
| Sin IVA o al 0 % en Odoo | El precio se deja igual: es lo que hoy paga el cliente |
| Par "X" / "X FACTURADO" | Se funden; "X" recibe la etiqueta *Sobreprecio al facturar* con el porcentaje más común entre los pares |
| Cable con precio por metro y costo por rollo | Unidad metro y costo entre 100 |
| Costo mayor que el precio, precio sin capturar o imposible | Entra **inactivo** |
| UPC sin su cero inicial | Se le agrega si el dígito verificador coincide |
| Código o referencia repetidos | Se los queda el primero; los demás entran sin él |
| Posibles duplicados | Entran los dos, marcados. Para unirlos: `FUSIONAR` |
| Set → Juego; Saco → Bulto | Equivalencia de unidades |
| 2º nivel de la categoría | Marca si es conocida; si no, proveedor, sin "SA de CV" |

### Resultado de la simulación (18 dic 2026)
De 2,726 productos entran 2,497 (59 inactivos); se omiten 224 de basura y se funden 5 "FACTURADO". En los pares, el
sobreprecio es **16 %, igual que el IVA**, salvo uno mal capturado. El renglón 2,727 del export es solo el segundo impuesto de un producto.

## Datos por confirmar en la Fase 0

- [x] ¿Cuántos SKUs hay y cómo se codifican? ¿Tienen código de barras? → 2,727; ver hallazgos arriba
- [x] ¿Cuántos productos tienen **clave SAT** capturada? → 2,572 de 2,727
- [ ] ¿Venden por unidades distintas? Lista de los casos (pieza/caja/millar, m³/bulto). *Odoo no lo refleja: la UdM de compra siempre es igual a la de venta*
- [ ] ¿Quién tiene acceso administrador a la BD de Odoo?
- [ ] ¿Usan el CRM de Odoo? ¿Para qué?
