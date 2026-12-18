# 03 · Arquitectura

## Stack

### Backend
| Pieza | Elección | Versión actual | Para qué |
|---|---|---|---|
| Lenguaje | Java LTS | **25** (Temurin) | Records, virtual threads (activados), pattern matching |
| Framework | Spring Boot | **4.2.0** | Web, seguridad, datos, tareas programadas |
| Build | Maven (wrapper `./mvnw`) | — | |
| Módulos | **Spring Modulith** | **2.2.0** | Hace cumplir los límites entre módulos y publica eventos con *outbox* (JDBC) |
| Persistencia | Spring Data JPA (Hibernate) para CRUD; **SQL nativo o vistas** para reportes | — | |
| Migraciones | **Flyway** | — | El esquema solo cambia por migración; Hibernate solo **valida** |
| API | REST + **springdoc-openapi** | 3.2.1 | El contrato OpenAPI genera el cliente TypeScript (pendiente) |
| Tiempo real | **Server-Sent Events (SSE)** | — | Campanita y cola de caja (a partir de S4/S5) |
| PDFs | HTML → PDF (OpenHTMLtoPDF) | — | Estados de cuenta, OC, contratos de renta (futuro) |
| Pruebas | JUnit 5 + **Testcontainers** (Postgres real) | Testcontainers 2 | Probar contra la misma BD que producción |

> **¿Por qué no Node?** Es un sistema transaccional con dinero, inventario y facturación: tipado fuerte,
> transacciones de Spring y la experiencia del equipo pesan más. El tipado de punta a punta se logra generando
> el cliente TypeScript desde el OpenAPI.

### Frontend
| Pieza | Elección | Estado |
|---|---|---|
| Base | React 19 + TypeScript + Vite 8 | ✅ |
| Estilos | Tailwind CSS 4 | ✅ |
| Componentes | **shadcn/ui** (copiados al repo) | ⬜ Pendiente |
| Rutas | React Router 8 | ✅ |
| Datos del servidor | TanStack Query 5 | ✅ |
| Estado local del POS (carrito) | Zustand | ⬜ S3 |
| Tablas del backoffice | TanStack Table | ⬜ S1 |
| Formularios | react-hook-form + zod | ⬜ S1 |
| Gráficas | Apache ECharts | ⬜ S6 |
| Calendario (rentas) | FullCalendar | ⬜ Fase 3 |
| Sin internet | Service Worker (vite-plugin-pwa) + IndexedDB con Dexie | ⬜ Fase 1.1 |
| Lint | oxlint | ✅ |

**Una sola app React con varias "caras"** según ruta y permiso:

| Ruta | Quién | Dispositivo |
|---|---|---|
| `/mostrador` | Vendedor | PC del mostrador (táctil opcional) |
| `/pantalla` | Cliente (solo lectura) | Segundo monitor del mismo mostrador |
| `/caja` | Cajero | PC de caja |
| `/admin` | Gerente, almacén, contador, admin | PC o laptop |
| `/chofer` | Chofer (Fase 3) | Celular, como PWA instalada |

### Base de datos
**PostgreSQL 17** (local en Docker; en producción RDS). Ver [04 Modelo de datos](04-modelo-de-datos.md).

## Monolito modular

Un solo despliegue, dividido por dentro en módulos con fronteras claras. Cada módulo es dueño de sus tablas y habla
con los demás por **interfaces públicas o eventos**, nunca leyendo las tablas de otro.

### Regla de paquetes (la verifica `ModularityTests`)
```
com.cobalion.pos
├─ PosBackendApplication.java
├─ compartido/            ← tipos base usados por todos (EntidadBase, UuidV7)
├─ organizacion/          ← API pública del módulo: Sucursales, SucursalResumen
│  └─ internal/           ← privado: entidades, repositorios, servicios, controllers
├─ identidad/             ← API pública: Permiso, UsuarioAutenticado
│  └─ internal/
└─ auditoria/             ← API pública: Bitacora
   └─ internal/
```
- Los tipos del **paquete raíz** de un módulo son su API. Lo de `internal/` solo lo usa el propio módulo.
- No puede haber **ciclos** entre módulos.
- `ModularityTests` también genera diagramas PlantUML en `backend/target/spring-modulith-docs`.

### Módulos (actuales y planeados)
| Módulo | Responsabilidad | Fase | Estado |
|---|---|---|---|
| `compartido` | Base de entidades, utilidades | 1 | ✅ |
| `identidad` | Usuarios, roles, permisos, sesiones, terminales registradas | 1 | 🟡 (faltan PIN, 2FA, terminales) |
| `organizacion` | Empresa, sucursales, almacenes, cajas, series de folios | 1 | 🟡 (solo sucursales) |
| `auditoria` | Bitácora inmutable | 1 | ✅ |
| `catalogo` | Productos, categorías, unidades, códigos, precios, proveedores (D-33), imágenes | 1 | 🟡 S1 (faltan imágenes) |
| `inventario` | Ubicaciones, existencias, movimientos, ajustes, conteos, mínimos y máximos | 1 | ⬜ S2 |
| `compras` | Órdenes de compra, recepciones, importación de XML | 1 | ⬜ S5 |
| `ventas` | Notas, carrito, cola de caja, cobros, cancelaciones, devoluciones, cortes | 1 | ⬜ S3–S4 |
| `facturacion` | CFDI (ingreso, global, egreso, complemento de pago) vía PAC | 1 básica / 2 | ⬜ S6 |
| `clientes` | Registro, datos fiscales, convenios, personas autorizadas | 1 básico / 2 | ⬜ |
| `notificaciones` | Reglas, campanita, envío por SSE (luego WhatsApp o correo) | 1 | ⬜ S5 |
| `reportes` | Dashboards y exportaciones | 1 básico / 3 | ⬜ S6 |
| `credito` | Cuentas por cobrar, abonos, estados de cuenta, antigüedad de saldos | 2 | ⬜ |
| `rentas` | Equipos rentables, calendario, contratos, devoluciones | 3 | ⬜ |
| `entregas` | Despacho, rutas, choferes, evidencia | 3 | ⬜ |

## Patrones

| Patrón | Uso | Ejemplo |
|---|---|---|
| **Monolito modular** | ✅ Base de todo | Ver arriba |
| **Eventos de dominio + outbox** | ✅ Entre módulos | `NotaCobrada` → inventario descuenta, notificaciones evalúa mínimos, reportes actualiza. Un conector futuro (Shopify, WhatsApp) escucha los mismos eventos sin tocar el POS |
| **Libro mayor de inventario** | ✅ Inventario | Las existencias nunca se editan directo: movimientos inmutables + saldo calculado (como `stock_move`/`stock_quant` de Odoo) |
| **Máquina de estados** | ✅ Documentos | Nota: `BORRADOR → EN_CAJA → COBRADA → CANCELADA` |
| **Idempotencia** | ✅ API de ventas | Cada nota llega con su UUID; si la red reintenta, no se duplica |
| **Auditoría** | ✅ Todo | Quién, qué, cuándo, desde qué terminal |
| Hexagonal estricta | ⚠️ Ligera | Solo en integraciones externas (PAC, Shopify, WhatsApp): interfaz + adaptador |
| Microservicios, Kubernetes, CQRS completo, event sourcing | ❌ | Costo operativo enorme para 2 personas |

## Multi-sucursal y multi-cliente

- **Sucursales de Arabes:** una sola BD, `sucursal_id` en ventas, inventario, cajas y folios. Usuarios asignados
  a una o varias sucursales. **La 2ª sucursal es configuración, no desarrollo.**
- **Otros clientes (a futuro):** **una instancia y una BD por cliente**, mismo código e imagen Docker. Aísla datos y
  encaja con escrow y exportación. Con más de 5–6 clientes se evalúa compartir servidor con BDs separadas.
- **Configuración por cliente** en tabla (`config`): nombre, logo, IVA, reglas, módulos activos.
  **Nada específico de Arabes va escrito en el código.**

## Infraestructura (objetivo, aún no creada)

```mermaid
flowchart LR
  subgraph Tienda["Sucursal (LAN)"]
    M1["Mostrador 1<br/>+ pantalla cliente"]
    M2["Mostrador 2<br/>+ pantalla cliente"]
    C["Caja<br/>impresora de tickets"]
    R["Router dual WAN<br/>fibra + 4G/5G"]
  end
  subgraph AWS["AWS us-west-2"]
    CF["CloudFront + S3<br/>app React"]
    API["EC2: Spring Boot<br/>(Docker Compose + Caddy)"]
    DB[("RDS PostgreSQL")]
    S3[("S3: imágenes,<br/>XML, respaldos")]
  end
  PAC["PAC (CFDI)"]
  M1 & M2 & C --> R --> CF
  R --> API
  API --> DB
  API --> S3
  API --> PAC
```

| Componente | Detalle |
|---|---|
| Región | **`us-west-2` (Oregón)** — más barata que `mx-central-1`; latencia ~40–60 ms desde Los Mochis. Declarado en el contrato de encargo de datos |
| Producción | 1 EC2 `t4g.small` (ARM, 2 GB) con Docker Compose: backend + Caddy (HTTPS automático) |
| Base de datos | RDS PostgreSQL `db.t4g.micro`, 20 GB, PITR 7–14 días |
| Frontend | S3 + CloudFront (mismo dominio que la API para que la cookie sea *same-origin*) |
| Archivos | S3 con versionado (imágenes, XML de CFDI, constancias fiscales, evidencias) |
| Staging | 1 EC2 `t4g.micro` con Postgres en Docker, compartido entre clientes futuros |
| Alternativa simple | AWS Lightsail (~US$30) si se prefiere arrancar sin experiencia en AWS (pendiente de decidir) |

### Costo mensual estimado
| Concepto | US$/mes |
|---|---|
| EC2 t4g.small + 30 GB | ~15 |
| RDS db.t4g.micro + 20 GB + respaldos | ~15 |
| IPv4 pública | ~4 |
| S3 + CloudFront + transferencia | ~3 |
| Route 53 + SES | ~1 |
| Staging (compartido) | ~8 |
| Imprevistos | ~4 |
| **Total** | **~US$40–50** |

Solicitar **AWS Activate** (créditos para startups). Aparte: timbres del PAC y plan de datos 4G (lo paga el cliente).

### Respaldos
| Medida | Detalle |
|---|---|
| RDS automático | PITR 14 días |
| Respaldo lógico diario | `pg_dump` cifrado a S3 en **otra región**: 30 diarios y 12 mensuales |
| Prueba de restauración | Mensual, automatizada en staging |
| Objetivos | RPO ≤ 5 min · RTO ≤ 4 h |
| Exportación para el cliente | CSV/Excel desde el admin, en cualquier momento |

### Monitoreo
- Actuator + Micrometer → **Grafana Cloud** (capa gratuita).
- **Sentry** para errores de backend y frontend.
- Monitor de disponibilidad externo (Better Stack o UptimeRobot).
- **Latido de terminales:** alerta si la caja deja de reportar más de 10 min en horario de tienda.

## Pipeline de CI/CD

```mermaid
flowchart LR
  PR["Pull Request"] --> T["Pruebas backend<br/>(JUnit + Testcontainers)"]
  PR --> F["Lint y build<br/>del frontend"]
  PR --> S["Seguridad<br/>(Dependabot, CodeQL,<br/>secretos)"]
  T & F & S --> M["merge a main"]
  M --> I["Imagen Docker → GHCR"]
  I --> STG["Despliegue automático<br/>a staging"]
  STG --> AP{"Aprobación manual<br/>(tag v1.x.x)"}
  AP --> PROD["Producción<br/>después de las 21:00"]
```
Hoy solo existe la parte de **PR → pruebas backend + lint/build frontend**. El resto se arma cuando exista AWS.
