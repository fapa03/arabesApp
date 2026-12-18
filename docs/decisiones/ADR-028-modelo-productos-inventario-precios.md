---
tipo: adr
estado: aceptada
modulo: catalogo
fecha: 2026-12-18
reemplaza:
reemplazada_por:
---

# ADR-028 · Modelo de productos, presentaciones, precios e inventario

> **Estado: aceptada** el 18 dic 2026 por Antonio (líder del proyecto). Ajustes del mismo día: "Facturado" como regla
> por etiqueta con porcentaje y mayoreo configurable por producto (puntos 4 y 5).

## Contexto

- El catálogo de S1 ([04 Modelo de datos](../04-modelo-de-datos.md#catálogo-v4)) cubre lo básico: un producto = un
  SKU vendible, códigos de barras, precio menudeo/mayoreo con IVA.
- El primer export de Odoo ([08 Migración](../08-migracion-odoo.md#primer-export-de-productos-dic-2026)) muestra que en
  Arabes Odoo se usó con parches que no queremos heredar:
  - **El proveedor está metido en la categoría** (`Ferreteria / RUIPASA / Tubos y conexiones`) y por eso hay
    **productos duplicados por proveedor** (el mismo codo con dos costos).
  - **"FACTURADO" es un producto duplicado** con otro precio: el vendedor tiene que escoger el correcto según si el
    cliente pide factura ([nota del cliente](../00-inbox/2026-12-18-respuestas-cliente-catalogo.md)).
  - **La referencia interna trae varios códigos** (`P727 / 46050 / CAB-8N`) que vienen en la etiqueta del producto y
    con los que el vendedor lo busca.
  - **Unidades inconsistentes**: cable vendido por metro pero capturado por caja (precio por metro, costo por caja).
- Se evaluó qué modelo seguir: Odoo (completo pero con mucha configuración) o Shopify (simple pero sin unidades,
  ubicaciones ni costeo).

## Decisión

Un modelo **estándar** (el que comparten Odoo, Shopify y SAP), quitando lo que una ferretería no usa. Los datos de Odoo
se **adaptan en el importador**; sus parches no se copian.

```mermaid
erDiagram
  PRODUCTO_PADRE |o--o{ PRODUCTO : "agrupa variantes (opcional)"
  PRODUCTO ||--o{ PRODUCTO_CODIGO : "barras / referencia / proveedor"
  PRODUCTO }o--|| UNIDAD_MEDIDA : "unidad base (inventario)"
  PRODUCTO ||--o{ PRESENTACION : "caja de 100 = factor 100"
  PRESENTACION }o--|| UNIDAD_MEDIDA : ""
  PRODUCTO }o--o{ ETIQUETA : "p. ej. Sobreprecio al facturar"
  ETIQUETA ||--o| REGLA_PRECIO : "+% al facturar"
  PRODUCTO ||--o{ PRODUCTO_PROVEEDOR : "costo y código del proveedor"
  PRODUCTO }o--o| CATEGORIA : "qué es"
  PRODUCTO }o--o| MARCA : "quién lo fabrica"
  PRODUCTO ||--o{ EXISTENCIA : "saldo por ubicación (S2)"
  PRODUCTO ||--o{ MOVIMIENTO_INV : "libro mayor (S2)"
```

1. **Producto = unidad vendible** (como hoy, D-24). Un **producto padre** opcional agrupa variantes ("Codo CPVC 90°" →
   sus medidas) y equivale al producto de Shopify. Se arma después agrupando por nombre: el campo "Grupo familia" de
   Odoo viene vacío.
2. **Códigos con tipo**: `BARRAS`, `REFERENCIA` (lo que trae la etiqueta, p. ej. `P727 / 46050 / CAB-8N`, y cada una de
   sus partes) y `PROVEEDOR`. Todos se buscan por coincidencia exacta, igual que el escáner. Reemplaza a
   `producto_codigo_barras`.
3. **Unidad base + presentaciones**: el inventario se lleva en la unidad base (pieza, metro, kg, m³). Una presentación
   (caja de 100 m) tiene factor, código de barras y precio propios; vender 1 caja descuenta 100 m.
4. **Precios**: todos con IVA (D-23).
   - **Público**: el precio base de cada producto (hoy `precio_menudeo`).
   - **Mayoreo, configurable por producto**: el Gerente marca un producto como "de mayoreo" y captura **a partir de
     cuántas unidades** aplica y el **precio de mayoreo**. En la nota, si la cantidad de la línea llega al mínimo, se usa
     ese precio. Sin configuración no hay mayoreo. (No se sabe aún cómo lo decide hoy el cliente: por eso es
     parametrizable.)
   - Las presentaciones pueden tener precio propio.
5. **"FACTURADO" deja de ser producto: es una regla por etiqueta.** Los productos llevan **etiquetas** (p. ej.
   *"Sobreprecio al facturar"*) y cada etiqueta puede tener una **regla de precio: +N % sobre el precio Público**. Si la
   nota se marca **"Requiere factura"**, las líneas cuyos productos tengan una etiqueta con regla se recalculan con ese
   porcentaje. Un solo producto, un solo inventario. Las etiquetas y sus porcentajes los configura el Gerente.
   Al importar, los pares "X" / "X FACTURADO" se funden: "X" recibe la etiqueta y el importador **mide** la diferencia
   real de cada par para proponer el porcentaje (si varía mucho, se revisa; un precio fijo por producto se puede agregar
   después sin rehacer nada).
6. **Proveedor, categoría y marca separados**. `producto_proveedor` (proveedor, su código, último costo, UdM de compra)
   se adelanta a la importación para fundir los duplicados por proveedor; las órdenes de compra siguen en S5.
7. **Inventario (S2)**: ubicaciones jerárquicas `Sucursal > Almacén > Zona > Ubicación`, movimientos inmutables + saldo,
   costo promedio ponderado, cantidades `NUMERIC(14,3)`. Sin lotes ni números de serie.

## Alternativas descartadas

| Alternativa | Por qué no |
|---|---|
| Copiar la estructura de Odoo | Hereda los parches (proveedor en la categoría, duplicados, FACTURADO) y su complejidad de configuración |
| Copiar Shopify | No maneja unidades ni conversiones, ni ubicaciones jerárquicas, ni costeo |
| Mantener "FACTURADO" como producto aparte | Inventario partido en dos, riesgo de escoger el producto equivocado, el doble de altas |
| Listas de precios completas (estilo Odoo) desde ya | Más de lo necesario hoy; etiquetas + reglas resuelven "Facturado" y los convenios por cliente (Fase 2) se agregan como otra regla |
| "Facturado" con precio fijo capturado por producto | No se sabe si la diferencia es constante; el porcentaje por etiqueta es más fácil de mantener y se puede cambiar después |
| Mayoreo con una cantidad mínima global | Una ferretería vende cosas muy distintas (tornillos vs. cemento); cada producto necesita su propio mínimo |
| Tabla de variantes obligatoria desde ya | El POS vende SKUs; obligar a capturar padre + variante complica el alta sin beneficio hoy |

## Consecuencias

- Migraciones nuevas (V4 ya está en `main` y no se edita):
  - **V5**: `producto_codigo` con tipo (migra los códigos de barras actuales), unidades Par / Bolsa / Servicio,
    `presentacion`.
  - **V6**: precios: `mayoreo_desde` (cantidad mínima) por producto; `etiqueta`, `producto_etiqueta` y
    `regla_precio` (+% al facturar). `precio_menudeo` queda como precio Público.
  - **V7**: `proveedor` + `producto_proveedor`.
- El API y las pantallas del catálogo cambian para capturar códigos por tipo, presentaciones y precios por lista.
- El POS (S3) necesita el interruptor "Requiere factura" en la nota y aplicar mayoreo por cantidad al agregar líneas.
- Permisos: configurar mayoreo, etiquetas y reglas de precio requiere `CATALOGO_ADMINISTRAR` (lo tienen Gerente y Admin).
- Hay que confirmar con el contador de Arabes la política de precio al facturar: en el sistema nuevo las ventas sin
  factura también se timbran en la factura global (D-07).
- El importador de Odoo depende de V5–V7.

## Referencias
- [Respuestas del cliente, 18 dic 2026](../00-inbox/2026-12-18-respuestas-cliente-catalogo.md)
- [05 Módulos funcionales · Catálogo](../05-modulos-funcionales.md)
- [08 Migración desde Odoo](../08-migracion-odoo.md)
- D-23 (precios con IVA), D-24 (producto = variante), D-25 (búsqueda) en [12 Decisiones](../12-decisiones.md)
