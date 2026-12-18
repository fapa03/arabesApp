---
tipo: modulos
estado: vigente
modulo: todos
ultima_revision: 2026-12-18
---

# 05 · Módulos funcionales

Qué tiene que hacer el sistema, módulo por módulo. Los "casos" (caso 2, 3...) son los problemas que Arabes
reportó con Odoo en el kick off.

## 1. Punto de venta asistido (S3)

No es autocobro: **el vendedor acompaña y asesora al cliente**, que ve su carrito en tiempo real en un segundo
monitor. El vendedor **solo crea la nota**; la caja cobra.

### Referencias de la industria
| Referencia | Qué tomar |
|---|---|
| Shopify POS | Limpieza visual, carrito siempre visible, pantalla para el cliente |
| Square | Pocos pasos para cobrar, botones grandes |
| Lightspeed Retail | Existencias por ubicación, productos con número de serie |
| Apple Store (*clienteling*) | El vendedor ve historial y recomendaciones mientras asesora |
| **SICAR y Eleventa** | Los POS de ferretería más usados en México. **Copiar sus atajos de teclado** |
| Odoo POS | Lo que ya usan: conservar lo que les gusta (entrevistar en Fase 0) |

**Antes de programar:** prototipo navegable en **Figma** validado con los vendedores (pendiente de S0).

### Flujo
```mermaid
sequenceDiagram
  actor V as Vendedor
  participant P as Pantalla cliente
  participant S as Sistema
  actor C as Cajero
  V->>S: Busca o escanea productos
  S-->>V: Precio, existencia, ubicación, imagen
  V-->>P: El carrito se refleja en tiempo real
  V->>S: Captura el cliente (opcional, aplica convenio)
  V->>S: "Enviar a caja"
  S->>S: Asigna folio único (M1-N-000245)
  S-->>C: La nota aparece en la cola de caja (SSE)
  S-->>V: Imprime pre-ticket con código de barras del folio
  C->>S: Toma la nota (de la cola o escaneando el folio)
  C->>S: Cobra: efectivo / tarjeta / mixto / crédito
  S->>S: Descuenta inventario, evalúa mínimos
  S-->>C: Ticket (y factura si la piden)
```

### Pantalla del vendedor (boceto)
```
┌────────────────────────────────────────────────────────────────────────┐
│ ARABES · Mostrador 1 · Juan P.      🔔3   [Cambiar vendedor]  ● En línea │
├──────────────────────────────────────────┬─────────────────────────────┤
│ 🔍 Buscar: nombre, SKU o escanear...     │ NOTA (borrador)             │
├──────────────────────────────────────────┤ Cliente: Constructora Ruiz  │
│ ┌──────────┐ Rotomartillo 1/2" 850W      │  Convenio −5%   Crédito ✔   │
│ │  [foto]  │ SKU TRU-17843 · $1,489.00   │─────────────────────────────│
│ └──────────┘ Existencia: 6 pz            │ 2  Cemento gris 50kg  $ 498 │
│   📍 Exhibidor E-3 (2) · Estante C-2 (4) │ 1  Rotomartillo 1/2"  $1489 │
│   Complementos: brocas SDS, lentes...    │ 0.5 m³ Arena          $ 225 │
│                         [+ Agregar]      │─────────────────────────────│
├──────────────────────────────────────────┤ Subtotal          $2,212.00 │
│ Resultados: Rotomartillo 3/4"... (12)    │ Convenio −5%       −$110.60 │
│                                          │ TOTAL             $2,101.40 │
│                                          │ [Guardar cotización]        │
│                                          │ [   ENVIAR A CAJA  (F12)  ] │
└──────────────────────────────────────────┴─────────────────────────────┘
```
- **Ubicación siempre visible** (caso 3), separada en exhibidor y estante con cantidad en cada uno.
- **Complementos sugeridos** por categoría: la asesoría hecha sistema.
- **Todo con teclado** (escáner, F2 buscar, F12 enviar). Táctil opcional.
- **Unidades distintas:** pieza / caja / millar, bulto / kg, m³. Precio de menudeo o mayoreo automático.

### Pantalla del cliente (`/pantalla`)
Segundo monitor de la PC del mostrador. Carrito en tiempo real con **imágenes grandes** del último producto, ahorro
por convenio y total. Sin venta: promociones o logo. Ventana aparte en pantalla completa sincronizada por
**BroadcastChannel** (misma PC), así **funciona sin internet**.

## 2. Caja (S4)

- **Cola de notas** en tiempo real (SSE) o escaneando el código de barras del pre-ticket.
- **Pago mixto** (efectivo + tarjeta). Métodos configurables: los 5 actuales + crédito + vale/saldo a favor.
- Terminales bancarias BBVA y Banregio **no se integran**: se registra método y número de autorización.
- **Cancelación con regreso automático al almacén**, a la ubicación de origen. Si ya se facturó: cancelación del CFDI
  o nota de crédito.
- **Devoluciones parciales** con motivo.
- **Corte de caja:** fondo inicial, retiros, arqueo por denominación, diferencias, reportes X/Z.
- **Ticket:** HTML de 80 mm impreso con Chrome `--kiosk-printing` (sin diálogo). El cajón se abre por la impresora.

## 3. Inventario (S2) y entradas (S5)

### Modelo
- Ubicaciones `Sucursal > Almacén > Zona > Ubicación`. Zonas: **Exhibición**, **Bodega**, **Patio**
  (arena, grava, block, varilla). Códigos cortos: `C-2`, `E-3`, `PATIO-ARENA`.
- Libro mayor + saldos, costo promedio ponderado (ver [04](04-modelo-de-datos.md#inventario-como-libro-mayor)).

### Casos que resuelve
| Caso | Solución |
|---|---|
| 3. Ubicación en el POS | La ficha muestra existencia **por ubicación** |
| 4. Recepciones por fecha | Tabla con fecha de creación, programada y de recepción; orden y filtros por estado, proveedor, fechas |
| 5. Búsqueda por ubicación e impresión parcial | Filtro real por ubicación; imprimir/exportar la selección (hoja de conteo por estante) |
| Cancelación → regreso al almacén | Movimiento inverso automático |

### Entradas (recepciones)
1. **Orden de compra** simple (proveedor, productos, cantidades, costo). La recepción se abre **contra la OC**.
2. **Importar el XML CFDI del proveedor**: cada concepto trae `NoIdentificacion`, cantidad y costo. Tabla de
   equivalencias **código Truper ↔ SKU interno** que se aprende con el uso. *Validar en Fase 0 que Truper manda el
   código en el XML.*
3. **Confirmación con escáner** artículo por artículo: esperado vs. escaneado, faltantes/sobrantes, recepción parcial.
4. **Ubicación destino** sugerida.
5. **Beta 2:** artículos desconocidos o sin OC (línea "sin producto" que el gerente da de alta).

### Catálogo: códigos, unidades y precios (S1) · ver [ADR-028](decisiones/ADR-028-modelo-productos-inventario-precios.md)
- **SKU interno** estable (`FER-000123`).
- **Códigos**, todos buscables por coincidencia exacta como el escáner:
  - *Barras*: varios por producto (fabricante, caja, interno impreso).
  - *Referencia*: la clave que trae la **etiqueta** del producto, p. ej. `P727 / 46050 / CAB-8N`. Los vendedores la
    usan para buscar; también se busca por cada una de sus partes.
  - *Del proveedor*: con el que factura cada proveedor (para leer su XML en S5). Se captura en el renglón del proveedor.
- **Unidad base + presentaciones**: el inventario se cuenta en la unidad base; una presentación (caja de 100 m) tiene
  factor, código y precio propios.
- **Precios** con IVA: *Público* (precio base) y **mayoreo configurable por producto**: el Gerente marca el producto
  como de mayoreo y captura **a partir de cuántas unidades** aplica y el precio. En la nota, si la cantidad de la línea
  llega al mínimo, se usa el precio de mayoreo.
- **Regla "Facturado"**: hoy en Odoo hay productos duplicados con la etiqueta "FACTURADO" y precio más alto, y el
  vendedor escoge uno u otro según si el cliente pide factura. En el sistema nuevo **es un solo producto con una
  etiqueta** (p. ej. *"Sobreprecio al facturar"*) que tiene una regla **+N %**. Si la nota se marca *"Requiere
  factura"*, esas líneas suben ese porcentaje. El Gerente configura etiquetas y porcentajes.
- **Proveedor, categoría y marca son cosas distintas**: un producto puede tener varios proveedores, cada uno con su
  código, unidad de compra y último costo.
- **Clave SAT de producto y de unidad** desde la Fase 1 (obligatorias para facturar).
- Impresión de **etiquetas** de código y precio para anaquel.

### Mínimos, máximos y notificaciones (caso 2)
- Regla: producto o categoría + sucursal + mínimo + máximo + a quién avisar. Solo la crea el **Gerente**.
- Pantalla **"Bajo stock"**: existencia vs. mínimo, faltante y **sugerencia de compra** (máx − actual) → botón a OC.
- **Campanita** estilo Facebook por SSE, a vendedores y gerente.
- **Sin spam:** un aviso al cruzar el mínimo, no en cada venta.
- Diseñado para salir mañana también por WhatsApp o correo.

### Conteos
- **Conteo cíclico** por ubicación, clasificación **ABC**.
- **Conteo físico total el día del arranque** = existencia inicial real (lo de Odoo es solo referencia).

## 4. Clientes, crédito y CRM (Fase 2; registro básico en Fase 1)

### Registro de clientes
| Grupo | Campos |
|---|---|
| Identificación | Persona física o moral, nombre/razón social, nombre comercial, segmento (contratista, constructora, particular, empresa, gobierno) |
| **Fiscales (CFDI 4.0)** | **RFC, nombre exacto de la constancia, régimen fiscal, CP fiscal, uso de CFDI habitual**, correo para facturas, PDF de la constancia |
| Contacto | Teléfono/WhatsApp, correo |
| Direcciones de entrega | Varias ("obras") con referencia y ubicación en mapa |
| **Personas autorizadas** | Quién puede comprar a nombre del cliente (con límite propio opcional) |
| Convenio | Descuento global % o lista de precios especial |
| Crédito | ¿Tiene?, límite, días, día de corte, estado |
| Legal | Aceptación del aviso de privacidad (fecha) |

### Convenios de descuento
- Se captura el cliente en la nota (número, nombre o RFC) → descuento automático, visible en la pantalla del cliente.
- Fase 1–2: **convenio de confianza**; el vendedor ve las personas autorizadas.
- Después: **PIN del cliente** o código por WhatsApp al titular.

### Ventas a crédito
- "Cargar a crédito" en caja solo si el cliente tiene crédito activo.
- Validación: saldo + nota ≤ límite **y** sin vencidos; si no, **PIN del gerente**.
- Cuenta por cobrar con **abonos** aplicados a lo más antiguo o a una nota específica.
- **Corte mensual:** estado de cuenta PDF y, si lo pide, factura **PPD** del periodo.
- Reportes: saldo por cliente, **antigüedad de saldos** (0–30, 31–60, 61–90, 90+), por vencer y vencidos.

### CRM ligero
Lo opera el gerente (y un vendedor de cuentas si existe). Ficha 360° del cliente, **cotizaciones** convertibles a
venta (lo que más valor tiene), recordatorios de seguimiento, segmentación, clientes dormidos (60+ días).
*Confirmar en Fase 0 si usan el CRM de Odoo.*

## 5. Facturación (CFDI básico en Fase 1, completo en Fase 2)

### Qué hace el sistema y qué no
| ✅ Sí | ❌ No |
|---|---|
| Emite CFDI 4.0 vía **PAC** (facturas, global, notas de crédito, complementos de pago) | Contabilidad electrónica (catálogo de cuentas, balanza, pólizas) |
| Guarda XML y PDF de cada CFDI | Declaraciones |
| Cortes de caja y conciliación por método de pago | Nómina |
| Cuentas por cobrar (y por pagar básicas) | Conciliación bancaria completa |
| Valor del inventario y costo de lo vendido | Activos fijos |
| **Exportación para el contador** (Excel/CSV; pólizas CONTPAQi/Aspel si lo pide) | |

### Conceptos CFDI
| Concepto | Qué es | Cuándo |
|---|---|---|
| **PUE** | Factura ya pagada | Contado que pide factura en caja — **Fase 1** |
| **Factura global** | Un CFDI a público en general (`XAXX010101000`) por lo no facturado del periodo | Obligatoria — **Fase 1** |
| **PPD** | Se paga después; forma de pago "99 – Por definir" | Clientes a crédito — Fase 2 |
| **Complemento de pago (REP)** | Un CFDI **por cada abono** a una PPD, a más tardar el día 5 del mes siguiente | Fase 2. **Es lo que más se olvida** |
| **Nota de crédito** (egreso) | Disminuye una factura (devolución, descuento) | Fase 2 |
| "Nota de crédito sin factura" | **No es CFDI**: saldo a favor / vale interno | Método de pago "Vale" |
| Cancelación | Ante el SAT con motivo; montos altos requieren aceptación del receptor | Notas canceladas ya facturadas |

### PAC
| Opción | Comentario |
|---|---|
| **Facturapi** | API para desarrolladores, buen sandbox, soporta REP y global. **Primera opción** |
| Facturama | Muy usada, API REST, buen precio |
| SW Sapien / Finkok | Más baratos, más trabajo manual con el XML |

- Arabes sube su **CSD** al PAC. Cobalion nunca necesita su e.firma.
- Probar en el sandbox del PAC **junto con su contador** antes de timbrar en real.

## 6. Dashboards y reportes (básico Fase 1, completo Fase 3)

| Tablero | KPIs |
|---|---|
| **Dirección** | Ventas netas vs. periodo anterior, utilidad bruta y margen %, tickets y ticket promedio, ventas por sucursal/categoría/vendedor, mezcla de métodos de pago, cartera |
| **Sucursal (gerente)** | Ventas por hora y día, desempeño por vendedor (ventas, ticket, % descuentos y cancelaciones), cotizaciones abiertas y conversión, notas pendientes, cortes y diferencias |
| **Inventario** | Valor a costo, rotación y días de inventario, bajo mínimo y quiebres, sin movimiento 90+ días, top 20 (ABC) |
| **Cartera** | Saldo por cliente, antigüedad, DSO, por vencer esta semana |

Vistas materializadas + ECharts, filtros por sucursal y periodo, exportación a Excel.
**Migrar 12–24 meses de ventas históricas de Odoo** (aunque sea resumidas) da comparativos desde el primer día.

## 7. Rentas de maquinaria (Fase 3)

- Equipo rentable como **unidad individual** con número de serie/económico (no producto con existencia).
- Tarifas por hora, día, semana o mes + depósito.
- **Calendario** (FullCalendar): reservado, rentado, mantenimiento, disponible.
- Contrato PDF con firma, identificación y fotos de salida.
- Entrega/devolución con checklist (combustible, horómetro, daños, fotos), días extra y recargos automáticos.
- Mantenimiento por horas de uso. Conecta con entregas si incluye operador o traslado.

## 8. Entregas a domicilio (Fase 3)

- Nota marcada **"para entrega"** con dirección de obra, fecha y horario.
- **Tablero de despacho:** asignar chofer y unidad, orden de ruta.
- **App de chofer (PWA):** lista de entregas, Google Maps y, al entregar: **foto, firma en pantalla, GPS y escaneo
  del QR de la unidad**. Cualquier Android sirve; un PDA dedicado después usa la misma app.
- WhatsApp "su pedido va en camino" (roadmap).
- **Pendiente:** ¿los choferes cobran contra entrega?
