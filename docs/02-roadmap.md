# 02 · Roadmap

## Fases del proyecto

| Fase | Alcance | Fecha objetivo | Estado |
|---|---|---|---|
| **Fase 0 · Diagnóstico** | Mapa de procesos, extracción de datos de Odoo, alcance detallado de la Fase 1 (Anexo A) | Dic 2026 | ⬜ Por firmar |
| **Fase 1 · Mostrador e Inventario** | POS asistido + pantalla del cliente, caja, inventario con ubicaciones, compras y recepciones, mínimos/máximos, folios únicos, migración del catálogo, **CFDI básico (PUE en caja + factura global)**, dashboard básico | Go-live **~12 abr 2027** | 🟡 S0 en curso |
| **Fase 1.1 · Contingencia** | Modo sin internet en caja (QR mostrador → caja), simulacro, ajustes post-arranque | 3 – 28 may 2027 | ⬜ |
| **Fase 2 · Clientes y Crédito** | Registro completo de clientes, convenios, ventas a crédito, CxC con corte mensual, CFDI PPD + complementos de pago + notas de crédito, CRM ligero, cotizaciones, exportación al contador | Por definir | ⬜ |
| **Fase 3 · Operación y Dirección** | Dashboards completos, rentas de maquinaria con calendario, entregas a domicilio + app de choferes | Por definir | ⬜ |

Después de la Fase 1, Odoo queda solo para las facturas de clientes a crédito y como consulta histórica.

## Fase 1: sprints de 2 semanas

| Sprint | Fechas | Entregable | Estado |
|---|---|---|---|
| **S0** | Dic 2026 (durante Fase 0) | Repo, CI/CD, AWS, autenticación y roles, base de diseño, **prototipo Figma validado por vendedores** | 🟡 En curso |
| **S1** | 4 – 15 ene 2027 | Catálogo: productos, unidades, códigos, precios e imágenes. Primera importación desde Odoo. Búsqueda | 🟡 Adelantado (dic 2026) |
| **S2** | 18 – 29 ene | Inventario: ubicaciones, existencias, movimientos, ajustes, búsqueda por ubicación e impresión | ⬜ |
| **S3** | 1 – 12 feb | POS de mostrador + pantalla del cliente + folios únicos | ⬜ |
| **S4** | 15 – 26 feb | Caja: cobros, pago mixto, ticket, cancelaciones con regreso y corte de caja. **🎯 Demo funcional** | ⬜ |
| **S5** | 1 – 12 mar | Compras y recepciones (OC, XML, escáner). Mínimos y máximos + campanita | ⬜ |
| **S6** | 15 – 26 mar | Facturación básica (PUE + factura global), configuración del router 4G, dashboard básico | ⬜ |
| **S7** | 29 mar – 9 abr | Pentest interno, migración final, conteo físico, capacitación, semana en paralelo con Odoo | ⬜ |
| **Go-live** | ~12 abr 2027 | **Fase 1 en producción** | ⬜ |

### Detalle por sprint

#### S0 — Base técnica
Ver los pendientes en el [Tablero](tablero.md).

#### S1 — Catálogo
- Módulo `catalogo`: producto (con variantes opcionales, compatible con Shopify), categoría, unidad de medida
  con factor de conversión (pieza / caja / millar, bulto / kg, m³), códigos de barras múltiples, código por proveedor,
  precio de menudeo y mayoreo, imágenes ordenadas en S3 (local: disco), **clave SAT de producto y de unidad**.
- SKU interno estable (`FER-000123`).
- Búsqueda difusa con `pg_trgm` (nombre, SKU, código de barras) — "rotomartio" encuentra "rotomartillo".
- Pantalla de admin: alta, edición, búsqueda con TanStack Table.
- Primer script de importación desde Odoo (`migracion/`), aunque sea con un export de prueba.
- Permisos: `PRODUCTO_CONSULTAR`, `CATALOGO_ADMINISTRAR`, `COSTO_VER`.

**Avance (17 dic 2026, rama `feat/catalogo`):** ✅ producto, categoría, unidad con clave SAT, códigos de barras
múltiples, precios menudeo/mayoreo, costo protegido, clave SAT, SKU `FER-000123`, búsqueda difusa, pantalla de admin
(tabla simple, sin TanStack Table todavía) y consulta de precios en `/mostrador`.
⬜ Falta: presentaciones con factor de conversión (caja de 100 → pieza), código por proveedor (va con S5),
imágenes, importación desde Odoo, desactivar/renombrar categorías. Modelo completo en [ADR-028](decisiones/ADR-028-modelo-productos-inventario-precios.md).

#### S2 — Inventario
- Ubicaciones jerárquicas `Sucursal > Almacén > Zona > Ubicación` (`C-2`, `E-3`, `PATIO-ARENA`).
- Libro mayor de movimientos inmutables + tabla de saldos `existencia` actualizada en la misma transacción.
- Costo promedio ponderado.
- Ajustes (con PIN de gerente para Almacén), búsqueda por ubicación, impresión/exportación de la selección (hoja de conteo).

#### S3 — POS de mostrador
- Pantalla del vendedor (según Figma), carrito en Zustand, pantalla del cliente sincronizada por BroadcastChannel.
- Folio asignado por el servidor al "Enviar a caja" (`serie_folio` con `UPDATE ... RETURNING`).
- Idempotencia: la nota llega con su UUID.

#### S4 — Caja
- Cola de notas en tiempo real (SSE), cobro, pago mixto, ticket HTML 80 mm (`--kiosk-printing`).
- Cancelación con movimiento inverso a la ubicación de origen, devoluciones parciales, corte de caja X/Z.

#### S5 — Compras y recepciones
- OC simple, importación del XML CFDI del proveedor (`NoIdentificacion`), equivalencias código proveedor ↔ SKU,
  confirmación con escáner, recepción parcial.
- Reglas de mínimos/máximos, pantalla "Bajo stock", campanita por SSE.
- ⚠️ Que las compras vayan en la Fase 1 **sigue pendiente de confirmar** (ver [12](12-decisiones.md)).

#### S6 — Facturación básica
- Integración con PAC (Facturapi): factura PUE en caja y factura global. XML/PDF guardados en S3.
- Dashboard básico (ventas del día, ticket promedio, métodos de pago).

#### S7 — Salida a producción
- Pentest interno (OWASP ASVS nivel 2), 2 ensayos de migración en staging, conteo físico, capacitación
  (incluye el procedimiento manual sin internet), semana en paralelo con Odoo.

## Esfuerzo estimado de la Fase 1

| Bloque | Horas |
|---|---|
| Base: repo, CI/CD, infra, autenticación, roles, auditoría | 40 |
| Catálogo + unidades + importación de Odoo | 45 |
| Inventario (ubicaciones, movimientos, ajustes, búsqueda, impresión, conteos) | 60 |
| Compras y recepciones (OC, XML, escáner) | 50 |
| POS de mostrador + pantalla del cliente | 70 |
| Caja (cobros, ticket, cancelaciones, devoluciones, cortes) | 55 |
| Folios, notificaciones, mínimos y máximos | 40 |
| Facturación básica (PAC, PUE, global) | 40 |
| Router 4G (configuración) y procedimiento manual | 5 |
| Dashboard básico | 20 |
| Pruebas, pentest, migración, capacitación y salida a producción | 60 |
| **Total Fase 1** | **~485 h** |
| *Fase 1.1: modo contingencia sin internet* | *45* |

**Capacidad:** 2 personas × ~15 h/semana × 15 semanas ≈ **450 h** → ~35 h arriba. Se compensa con asistentes de
código. Si a mediados de enero hay atraso, la palanca es mover el go-live a finales de abril.

## Más allá (no se construye todavía, pero el diseño lo permite)

| Futuro | Qué se deja listo |
|---|---|
| Shopify / e-commerce | Modelo de producto con variantes; eventos `ExistenciaCambiada`, `PrecioCambiado` |
| Chatbot de WhatsApp | API de consulta de catálogo/precio/existencia con autenticación propia |
| Instagram / Facebook | Mismo backend que el chatbot |
| PDAs de almacén | Recepción con escáner web y responsive |
| App de choferes | PWA de la Fase 3 |
| Nueva sucursal | `sucursal_id` en todo + series de folio por sucursal + traspasos |
| RRHH, nómina, checador | Módulo `personal` aparte (proyecto separado) |
| Otros clientes (reventa) | Una instancia y una BD por cliente + configuración en tabla, nada de Arabes en el código |
| Sitio web | La misma API de catálogo |
