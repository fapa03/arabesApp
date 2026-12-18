# Documentación de arabesApp

Sistema POS/ERP que Cobalion construye para **Arabes Ferretería** (Los Mochis, Sinaloa) para reemplazar Odoo.
Esta carpeta es la **fuente de verdad técnica** del proyecto: con ella cualquiera de los dos socios (o Claude Code)
puede retomar el trabajo en cualquier máquina sin depender de notas locales.

> **Lo comercial no va aquí.** Precios, contratos y estrategia de venta viven en el vault privado
> `ProyectoArabes` (Obsidian). Este repo se puede entregar al agente de *escrow* y eventualmente al cliente.

## Por dónde empezar

| Si quieres... | Lee |
|---|---|
| Saber **dónde estamos** hoy | [01 Estado actual](01-estado-actual.md) |
| Saber **qué sigue** y el calendario | [02 Roadmap](02-roadmap.md) |
| Preparar **una máquina nueva** (laptop personal ↔ trabajo) | [09 Entorno de desarrollo](09-entorno-de-desarrollo.md) |
| Saber cómo trabajamos con **git, PRs y CI** | [10 Flujo de trabajo](10-flujo-de-trabajo.md) |
| Ver lo que se ha hecho **sesión por sesión** | [Bitácora](bitacora.md) |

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
| 12 | [Decisiones](12-decisiones.md) | Registro de decisiones tomadas (ADR) y las pendientes |
| — | [Bitácora](bitacora.md) | Diario de sesiones de trabajo |

## Cómo mantener esta documentación

- **Al cerrar cada sesión de trabajo:** actualizar [01 Estado actual](01-estado-actual.md) y agregar una entrada en la [Bitácora](bitacora.md).
- **Al tomar una decisión técnica:** agregarla a [12 Decisiones](12-decisiones.md) con fecha y motivo.
- **Al terminar un sprint:** marcarlo en [02 Roadmap](02-roadmap.md).
- Los cambios a `docs/` van en PR como cualquier otro cambio.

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
