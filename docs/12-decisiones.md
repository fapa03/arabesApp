# 12 · Decisiones

Índice de decisiones de arquitectura y alcance (estilo ADR), una línea por decisión.
- Las decisiones **chicas** viven solo en esta tabla.
- Las **grandes** (cambian el modelo de datos, varios módulos o el alcance) tienen además su archivo en
  [decisiones/](decisiones/) con contexto, alternativas y consecuencias. Usa la [plantilla](decisiones/plantilla-adr.md).
- Nunca se borra ni se reescribe una decisión: se agrega una nueva que la reemplace y la vieja se marca como obsoleta.

## Tomadas

| # | Fecha | Decisión | Motivo | Alternativas descartadas |
|---|---|---|---|---|
| D-01 | 29 nov 2026 | **Backend Java + Spring Boot** | Experiencia del equipo; sistema transaccional con dinero e inventario | Node.js |
| D-02 | 29 nov 2026 | **Frontend React + TypeScript + Vite como PWA** | Pedido del equipo; la PWA habilita modo sin internet y app de choferes sin tienda | App nativa |
| D-03 | 29 nov 2026 | **PostgreSQL** | Transaccional, gratis, `pg_trgm` para búsqueda difusa, vistas materializadas; Odoo también usa Postgres | MySQL |
| D-04 | 29 nov 2026 | **Monolito modular con Spring Modulith** + eventos con outbox | Dos personas no pueden operar microservicios; los módulos se separan después si hace falta | Microservicios, K8s, CQRS, event sourcing |
| D-05 | 29 nov 2026 | **AWS `us-west-2` (Oregón)**: EC2 + RDS + S3 + CloudFront | Más barata que `mx-central-1`; latencia aceptable; declarado en el contrato de encargo | Servidor en tienda, `mx-central-1` |
| D-06 | 29 nov 2026 | **GitHub + GitHub Actions**, monorepo | Estándar, gratis a este tamaño, facilita el escrow | GitLab |
| D-07 | 29 nov 2026 | **Facturación básica (PUE en caja + factura global) en la Fase 1** | Con POS en Cobalion y facturación en Odoo habría que recapturar cada venta | Dejarla en Fase 2 |
| D-08 | 29 nov 2026 | **Modo contingencia en la Fase 1.1 (mayo)**; router 4G + procedimiento manual en el go-live | Que la Fase 1 quepa en las horas | Contingencia en Fase 1 |
| D-09 | 29 nov 2026 | **No construir contabilidad**: CFDI vía PAC + exportación al contador | Riesgo fiscal y meses de trabajo sin valor nuevo | Módulo contable |
| D-10 | 29 nov 2026 | **Folios** por sucursal + tipo con `UPDATE ... RETURNING` en la misma transacción + `UNIQUE` | Elimina duplicados entre terminales sin huecos | Secuencias, folio en cliente |
| D-11 | 29 nov 2026 | **Sesión en cookie HttpOnly + CSRF**, no JWT | Más simple y seguro en una SPA del mismo origen | JWT en localStorage |
| D-12 | 29 nov 2026 | **IDs UUIDv7 generados en la aplicación** | Ordenables por tiempo, generables sin servidor (modo sin internet) | Secuencias, UUIDv4 |
| D-13 | 30 nov 2026 | **Spring Boot 4.2 + Java 25 + Maven** (versiones estables vigentes al arrancar) | El plan pedía la última LTS y la versión estable vigente | Java 21, Gradle |
| D-14 | 30 nov 2026 | **Postgres 17** local y en RDS | Versión estable con soporte amplio en RDS | 18 (muy reciente al arrancar) |
| D-15 | 30 nov 2026 | **Outbox de Modulith con JDBC** (no JPA) | Trae su propio esquema; no choca con `ddl-auto=validate` | Starter JPA |
| D-16 | 30 nov 2026 | **Permisos finos en enum + roles en BD**; el código revisa permisos, nunca roles | Roles configurables desde el admin sin programar | Roles fijos en código |
| D-17 | 30 nov 2026 | Acciones que requieren PIN del gerente **no se asignan a ningún rol** | Se autorizan en el momento y quedan en bitácora | Permiso permanente |
| D-18 | 30 nov 2026 | **Bitácora inmutable** con trigger en BD y transacción propia | Que el registro sobreviva aunque la operación falle y nadie lo pueda alterar | Solo logs |
| D-19 | 30 nov 2026 | Repo **`fapa03/arabesApp`**; el código interno conserva el nombre `pos` | Decisión del equipo; renombrar después cuesta poco en el repo y mucho en el código | `cobalion-erp` |
| D-20 | 30 nov 2026 | **Claude Code maneja git del día a día** (ramas, commits, push, PRs) pero **no hace merge** | Mantener la revisión cruzada humana | — |
| D-21 | 30 nov 2026 | Documentación técnica en `docs/` dentro del repo; lo comercial queda fuera | Retomar en cualquier máquina; el repo puede ir a escrow | Solo en el vault |
| D-22 | 17 dic 2026 | **Dinero en JSON como string con 2 decimales** (`"125.50"`); al recibir se acepta string o número | JavaScript no redondea si nunca lo convierte a float para calcular | Número JSON |
| D-23 | 17 dic 2026 | **Precios de venta con IVA incluido**; el costo se guarda sin IVA. `tasa_iva` por producto (0.16 por defecto) | Así se ven y se cobran en mostrador; el CFDI desglosa a partir de la tasa | Precios sin IVA |
| D-24 | 17 dic 2026 | **Cada `producto` es una unidad vendible** (= variante de Shopify). Agrupar variantes en un producto padre será una columna nullable después | El POS vende SKUs; agrupar no cambia ventas ni inventario | Tabla `producto_variante` desde S1 |
| D-25 | 17 dic 2026 | **Búsqueda**: columna `texto_busqueda` normalizada en Java (minúsculas, sin acentos, fonética del español: z/ce/ci→s, v→b, ll→y, h muda) + `pg_trgm` `strict_word_similarity` ≥ 0.45. SKU o código exacto devuelve solo ese producto; palabras con números se comparan completas | "pinsa electrisista" → "Pinza de electricista", sin ruido de códigos | `unaccent` en BD (no es inmutable, no se puede indexar), búsqueda externa (Elastic/Meili) |
| D-26 | 17 dic 2026 | **Errores del API como ProblemDetail** (`application/problem+json`, mensaje en `detail`) | Estándar de Spring; el frontend muestra `detail` tal cual | Formato propio |
| D-27 | 17 dic 2026 | **Por ahora se permite lo específico de Arabes** (nombre en pantalla, prefijo `FER`, datos demo) | Prioridad: demo funcional para Arabes. Se generaliza después, de preferencia vía configuración | Generalizar desde ya |
| D-28 | 18 dic 2026 | **Modelo de productos, presentaciones, precios e inventario** ([ADR-028](decisiones/ADR-028-modelo-productos-inventario-precios.md)): códigos con tipo, presentaciones, mayoreo por producto con cantidad mínima, "FACTURADO" como etiqueta con +% | Corrige los parches de Odoo (duplicados por proveedor y por "FACTURADO") | Copiar Odoo o Shopify; listas de precios completas |
| D-29 | 18 dic 2026 | **Documentación como bóveda de Obsidian** en `docs/`: enlaces Markdown (no `[[wikilinks]]`), inbox, ADRs en archivo y tablero Kanban. `ProyectoArabes` queda solo para el negocio de Cobalion | Visualizar sin romper GitHub ni mezclar lo comercial | `docs/` dentro del vault de negocio |
| D-30 | 18 dic 2026 | **Antonio lidera**: sus aprobaciones bastan para aceptar ADRs y avanzar; la revisión de Jesús no es requisito | Velocidad con un equipo part-time | Aprobación de ambos socios |
| D-31 | 18 dic 2026 | **Códigos (V5)**: de una referencia solo la completa es única; sus partes se buscan exactas y pueden repetirse. El código de una presentación no puede ser el de barras de ningún producto. "Servicio/hora" son dos unidades: `HORA` (`HUR`) y `SERV` (`E48`) | Una parte como `46050` puede estar en varios productos; el escáner nunca debe ser ambiguo | Guardar cada parte como código único |
| D-32 | 18 dic 2026 | **Precios (V6)**: mayoreo exige precio y cantidad mínima. Con varias etiquetas con regla se usa el **porcentaje más alto**. El sobreprecio al facturar también aplica a las presentaciones. **Propuesta, por confirmar con el cliente:** también aplica sobre el precio de mayoreo; las excepciones serían por cliente (casilla "No aplicar sobreprecio al facturar"), y el convenio completo sigue en Fase 2 | Un precio de mayoreo sin mínimo nunca se aplicaría; sumar porcentajes encarece sin que nadie lo note | Sumar porcentajes; sobreprecio solo a la unidad suelta |
| D-33 | 18 dic 2026 | **Proveedores (V7)**: el código del proveedor vive en `producto_proveedor` y solo es único dentro de ese proveedor; desaparece el tipo de código `PROVEEDOR` (ajusta el punto 2 de la ADR-028). Se guarda cuántas unidades base trae la unidad de compra. `proveedor` vive en el módulo `catalogo` | Dos proveedores pueden usar la misma clave y el XML (S5) necesita saber de quién es. El costo "por caja" no sirve sin saber cuánto trae. `compras` dependerá de `catalogo`: al revés habría un ciclo | Código suelto, único entre todos los proveedores; `proveedor` en `compras` |
| D-34 | 18 dic 2026 | **Importador de Odoo en el backend**, por línea de comandos y en una sola transacción, con simulación y decisiones en CSV. La bitácora de cambios del catálogo se guarda en la **misma transacción** que el cambio (`registrarCambio`); accesos e intentos siguen aparte | Reutiliza validaciones, SKU y bitácora. Antes, un cambio revertido dejaba un registro de algo que nunca pasó | Scripts en `migracion/` con tablas `migr_*`; importar desde la pantalla |

## Propuestas (en revisión)

Ninguna por ahora.

## Pendientes

### Técnicas (bloquean algo del código)
| Pendiente | Bloquea | Recomendación |
|---|---|---|
| ¿Experiencia con AWS o arrancar con **Lightsail**? | Infra de staging/producción | Lightsail si nadie tiene experiencia con AWS |
| ¿Las **compras simples** (OC + recepción) van en la Fase 1? | S5 | Sí: si no, el inventario vive en dos sistemas |
| ¿Mover a Docker de WSL en lugar de Docker Desktop? | Nada (comodidad) | Solo si Docker Desktop estorba |
| ¿Renombrar el código interno de `pos` a otro nombre? | Nada | S1 ya empezó: cada sprint cuesta más. Recomendación: dejar `pos` |

### De negocio (se deciden en el vault, impactan el alcance)
- Opción de precio de la Fase 1 y si la Fase 1.1 se cobra aparte.
- Horas reales por semana de cada socio entre enero y abril (afecta el calendario).

### Preguntas para el kick off / Fase 0 que afectan el código
- [ ] ¿Quién hace hoy la **factura global** y cada cuánto?
- [ ] ¿Truper factura con el **código de producto** en el XML? Pedir un XML de ejemplo.
- [x] ¿Cuántos productos tienen **clave SAT** en Odoo? → 2,572 de 2,727 ([08](08-migracion-odoo.md))
- [ ] ¿Usan el **CRM** de Odoo? ¿Para qué?
- [ ] ¿Hacen **cotizaciones** a contratistas? ¿Cómo hoy?
- [ ] ¿Los choferes **cobran contra entrega**?
- [ ] ¿Qué tan seguido se cae el internet? ¿Hay buena señal 4G/5G?
- [ ] Hardware por puesto: PC, ¿segundo monitor?, escáner, impresora de tickets (modelo), cajón.
- [ ] ¿Permiten vender con **existencia negativa**?
- [ ] ¿Venden por **unidades distintas**? Lista de casos.
- [ ] ¿Cuántos tickets por día y ticket promedio? (SKUs: 2,727 en Odoo)
- [ ] ¿Las compras a Truper llegan con orden de compra?
- [ ] ¿Cómo timbran hoy y con qué PAC?
