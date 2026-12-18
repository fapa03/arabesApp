# Documentación de arabesApp

Sistema POS/ERP que Cobalion construye para **Arabes Ferretería** (Los Mochis, Sinaloa) para reemplazar Odoo.
Esta carpeta es la **fuente de verdad técnica** del proyecto: con ella cualquiera de los dos socios (o Claude Code)
puede retomar el trabajo en cualquier máquina sin depender de notas locales.

> **Lo comercial de Cobalion no va aquí.** Precios, contratos y estrategia viven en el vault privado `ProyectoArabes`.
> Aquí sí van las **reglas de negocio de la app** (cómo vende Arabes, qué pide el cliente). Este repo se puede entregar
> al agente de *escrow* y eventualmente al cliente.

**Principio:** el **código** dice *cómo funciona hoy* el sistema; estos documentos dicen *por qué* se diseñó así y
*qué reglas de negocio* debe cumplir. No se documenta lo que el código ya dice.

## Por dónde empezar

| Si quieres... | Lee |
|---|---|
| Saber **dónde estamos** hoy | [01 Estado actual](01-estado-actual.md) |
| Saber **qué sigue** y el calendario | [02 Roadmap](02-roadmap.md) |
| Preparar **una máquina nueva** (laptop personal ↔ trabajo) | [09 Entorno de desarrollo](09-entorno-de-desarrollo.md) |
| Saber cómo trabajamos con **git, PRs y CI** | [10 Flujo de trabajo](10-flujo-de-trabajo.md) |
| Ver lo que se ha hecho **sesión por sesión** | [Bitácora](bitacora.md) |
| Ver **qué falta y quién lo tiene** | [Tablero](tablero.md) |
| Dejar algo que dijo el cliente o una idea | [Inbox](00-inbox/README.md) |

## Índice completo

| # | Documento | Contenido |
|---|---|---|
| 01 | [Estado actual](01-estado-actual.md) | Qué está construido, qué funciona, qué falta del sprint en curso |
| 02 | [Roadmap](02-roadmap.md) | Fases, sprints de la Fase 1, horas estimadas, hitos |
| 03 | [Arquitectura](03-arquitectura.md) | Stack, monolito modular, módulos, patrones, infraestructura AWS, costos |
| 04 | [Modelo de datos](04-modelo-de-datos.md) | Convenciones de BD, tablas actuales, modelo objetivo, folios |
| 05 | [Módulos funcionales](05-modulos-funcionales.md) | POS asistido, caja, inventario, clientes y crédito, CFDI, dashboards, rentas, entregas |
| 06 | [Seguridad, roles y permisos](06-seguridad-y-permisos.md) | Autenticación, CSRF, matriz de permisos, auditoría |
| 07 | [Continuidad sin internet](07-continuidad-sin-internet.md) | Router 4G, modo contingencia, plan manual |
| 08 | [Migración desde Odoo](08-migracion-odoo.md) | Qué se extrae, cómo y el proceso |
| 09 | [Entorno de desarrollo](09-entorno-de-desarrollo.md) | Instalar todo en Windows, clonar, correr, problemas comunes |
| 10 | [Flujo de trabajo](10-flujo-de-trabajo.md) | Ramas, commits, PRs, CI, cómo trabaja Claude Code |
| 11 | [Convenciones de código](11-convenciones-de-codigo.md) | Backend, frontend, migraciones, nombres |
| 12 | [Decisiones](12-decisiones.md) | Índice de decisiones (ADR), propuestas y pendientes |
| — | [decisiones/](decisiones/) | ADRs completas de las decisiones grandes ([plantilla](decisiones/plantilla-adr.md)) |
| — | [00-inbox/](00-inbox/README.md) | Material crudo del cliente e ideas, antes de procesarlo |
| — | [Tablero](tablero.md) | Pendientes por hacer / esperando a alguien / hecho (Kanban) |
| — | [Bitácora](bitacora.md) | Diario de sesiones de trabajo |

## Cómo mantener esta documentación

- **Al cerrar cada sesión de trabajo:** actualizar [01 Estado actual](01-estado-actual.md), el [Tablero](tablero.md)
  y agregar una entrada en la [Bitácora](bitacora.md).
- **Algo nuevo del cliente o una idea:** a [00-inbox/](00-inbox/README.md) tal cual; después se procesa en reglas
  ([05](05-modulos-funcionales.md)), decisiones y pendientes.
- **Al tomar una decisión técnica:** una línea en [12 Decisiones](12-decisiones.md); si es grande, además su ADR en
  [decisiones/](decisiones/).
- **Al terminar un sprint:** marcarlo en [02 Roadmap](02-roadmap.md).
- **Diagramas** en bloques `mermaid` (se ven en GitHub y en Obsidian).
- **Enlaces** Markdown normales `[texto](archivo.md)`, nunca `[[wikilinks]]`: GitHub no los entiende.
- **Frontmatter** solo en ADRs y documentos de módulo (`tipo`, `estado`, `modulo`, fecha); el resto no lo necesita.
- Los cambios a `docs/` van en PR como cualquier otro cambio.

## Obsidian

`docs/` se abre como **bóveda de Obsidian** (*Abrir carpeta como bóveda* → `AppArabeFerreteria/docs`). Es solo una
forma de verla: los archivos son Markdown normal y se editan igual desde el IDE o desde GitHub.

- La configuración compartida está en `.obsidian/app.json` (enlaces Markdown relativos, actualizar enlaces al
  renombrar). El resto de `.obsidian/` es personal y git lo ignora.
- **Grafo** (Ctrl+G) y **backlinks**: muestran qué documentos se conectan con cada decisión o módulo.
- **Plugins recomendados** (*Ajustes → Complementos de la comunidad*): **Kanban** (abre el [Tablero](tablero.md)
  como tablero) y **Dataview** (permite la consulta de abajo). Sin ellos todo se lee igual como listas.
- El vault `ProyectoArabes` es otra bóveda, aparte: solo el negocio de Cobalion. No se enlazan entre sí.

ADRs por estado (se ve con Dataview; en GitHub aparece como código):

```dataview
TABLE estado, modulo, fecha FROM "decisiones" WHERE tipo = "adr" SORT fecha DESC
```

## Glosario rápido

| Término | Significado |
|---|---|
| **Nota** | Documento de venta que arma el vendedor y cobra la caja (en Odoo: pedido de POS) |
| **Folio** | Número visible y consecutivo de un documento, ej. `M1-N-000245` |
| **Mostrador** | PC del vendedor; tiene un segundo monitor (**pantalla del cliente**) |
| **Corte de caja** | Cierre de turno: fondo, retiros, arqueo y diferencias (reportes X/Z) |
| **CFDI** | Factura electrónica mexicana (versión 4.0) |
| **PAC** | Proveedor autorizado que timbra los CFDI ante el SAT |
| **PUE / PPD** | Factura pagada en una exhibición / pagada después (crédito) |
| **REP** | Complemento de pago: CFDI por cada abono a una factura PPD |
| **Factura global** | CFDI a "público en general" por las ventas que nadie facturó |
| **Clave SAT** | Clave de producto y de unidad que exige el CFDI |
| **Sucursal** | Tienda física. Hoy solo existe `MATRIZ`; la 2ª es configuración, no desarrollo |
