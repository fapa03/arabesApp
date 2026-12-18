# 01 · Estado actual

*Última actualización: 18 dic 2026.* Actualiza este archivo al cerrar cada sesión.

## Resumen en una línea

**S1 (catálogo) básico ya está en `main`** y se puede demostrar. Se analizó el primer export de Odoo y se propuso el
modelo completo de productos y precios ([ADR-028](decisiones/ADR-028-modelo-productos-inventario-precios.md)); sigue
implementarlo (V5–V7) y el importador. Pendientes en el [Tablero](tablero.md).

## Dónde está cada cosa

| Qué | Dónde |
|---|---|
| Código | https://github.com/fapa03/arabesApp (privado) |
| Rama principal | `main` (protegida por flujo de PR; ver [10](10-flujo-de-trabajo.md)) |
| CI | GitHub Actions → `.github/workflows/ci.yml` |
| Negocio de Cobalion (estrategia, precios, contratos) | Vault Obsidian `ProyectoArabes` (no está en este repo) |
| Plan de aplicación original (v1.1) | Archivado en el vault (`_Archivo/`). `docs/` lo reemplaza |
| Pendientes | [Tablero](tablero.md) |

## Pull Requests abiertos

| PR | Rama | Qué trae |
|---|---|---|
| (nuevo) | `docs/obsidian-boveda` | `docs/` como bóveda de Obsidian, inbox, ADR-028, tablero, hallazgos del export de Odoo |

Integrados: #1 (CI), #2 (documentación), #3 (catálogo S1), el 18 dic 2026. CI de `main` en verde.

## Qué está construido (Sprint S0)

### Backend (`backend/`)
| Pieza | Estado | Detalle |
|---|---|---|
| Proyecto Spring Boot 4.2 + Java 25 + Maven | ✅ | Generado con Spring Initializr |
| Monolito modular (Spring Modulith 2.2) | ✅ | Módulos `compartido`, `organizacion`, `identidad`, `auditoria`. `ModularityTests` rompe el build si se violan los límites |
| Base de entidades | ✅ | `EntidadBase`: id UUIDv7, `version` (bloqueo optimista), `creado_en/por`, `actualizado_en/por` |
| Migraciones Flyway | ✅ | V1 sucursal (+ `pg_trgm`), V2 usuarios/roles/permisos (7 roles sembrados), V3 auditoría inmutable, V4 catálogo |
| Login con sesión en cookie | ✅ | `POST /api/auth/login`, `GET /api/auth/me`, `POST /api/auth/logout`, `GET /api/auth/csrf` |
| CSRF para SPA | ✅ | Cookie `XSRF-TOKEN` → header `X-XSRF-TOKEN` |
| Permisos finos | ✅ | Enum `Permiso`; authorities `ROLE_X` + nombre de permiso. `@EnableMethodSecurity` activo |
| Admin inicial | ✅ | Se crea si la tabla de usuarios está vacía y hay `ADMIN_USERNAME`/`ADMIN_PASSWORD` (perfil `dev`: admin/admin) |
| Bitácora de auditoría | ✅ | Registra `LOGIN` y `LOGIN_FALLIDO` con IP y terminal (`X-Terminal`). Trigger impide UPDATE/DELETE |
| Endpoint de sucursales | ✅ | `GET /api/sucursales` |
| **Catálogo (S1)** | ✅ parcial | `/api/productos` (búsqueda, detalle, alta, edición con versión), `/api/categorias`, `/api/unidades`. Ver detalle abajo |
| OpenAPI / Swagger UI | ✅ | `/swagger-ui.html` (deshabilitado en perfil `prod`) |
| Outbox de eventos (Modulith JDBC) | ✅ | Tabla `event_publication` creada al arrancar. Aún no se publica ningún evento |
| Pruebas | ✅ | 15 pruebas: contexto, modularidad, 4 de autenticación, 8 de catálogo (Postgres real con Testcontainers) |

### Frontend (`frontend/`)
| Pieza | Estado | Detalle |
|---|---|---|
| React 19 + TypeScript + Vite 8 | ✅ | |
| Tailwind CSS 4 | ✅ | Vía `@tailwindcss/vite` |
| TanStack Query + React Router 8 | ✅ | |
| Cliente HTTP con CSRF | ✅ | `src/api/client.ts` |
| Login | ✅ | `src/pages/Login.tsx` |
| Rutas protegidas por permiso | ✅ | `/mostrador` (NOTA_CREAR), `/caja` (CAJA_COBRAR), `/admin`, `/pantalla` |
| Admin → Catálogo | ✅ | `/admin/catalogo`: búsqueda, tabla paginada, panel de alta/edición (S1) |
| Mostrador | 🟡 | Consulta de precios (buscar o escanear). Carrito y envío a caja en S3 |
| Caja, pantalla del cliente | 🟡 Esqueleto | Dicen en qué sprint se construyen |
| Proxy de desarrollo | ✅ | `/api` y `/actuator` → `localhost:8080` |

### Infraestructura y herramientas
| Pieza | Estado |
|---|---|
| `infra/docker-compose.yml` con Postgres 17 | ✅ |
| CI: pruebas backend + lint/build frontend | ✅ (pasa en el PR #1) |
| AWS (staging / producción) | ⬜ No iniciado |
| Despliegue automático | ⬜ No iniciado |

## Catálogo (S1) — qué hay y qué falta

- ✅ Productos con SKU `FER-000123`, nombre, marca, categoría, unidad (11 con clave SAT), clave SAT de producto,
  precio menudeo/mayoreo **con IVA**, costo (solo con `COSTO_VER`), varios códigos de barras, activo/inactivo.
- ✅ Búsqueda: tolera acentos y errores ("rotomartio", "pinsa electrisista", "cemnto"); el código de barras o SKU
  exacto devuelve solo ese producto. Ver D-25.
- ✅ Alta y cambios de precio quedan en la bitácora. Edición con bloqueo optimista (409 si alguien más guardó antes).
- ✅ Perfil `dev`: 44 productos de ejemplo para demos.
- ⬜ Lo que falta está en [ADR-028](decisiones/ADR-028-modelo-productos-inventario-precios.md) y en el [Tablero](tablero.md).

## Demo que se puede hacer hoy

1. `docker compose -f infra/docker-compose.yml up -d`, backend con perfil `dev`, `npm run dev`.
2. Entrar con `admin/admin` → **Admin → Catálogo**: buscar, editar un precio, dar de alta un producto.
3. **Mostrador**: consulta de precios; escribir con errores o pegar un código de barras (`7501206600014`).

## Pendientes

Viven en el [Tablero](tablero.md) (por hacer / esperando a alguien / hecho) para no duplicarlos aquí.

## Siguiente paso inmediato

1. Jesús revisa [ADR-028](decisiones/ADR-028-modelo-productos-inventario-precios.md).
2. V5: códigos con tipo, unidades nuevas y presentaciones; luego V6 (listas de precios) y V7 (proveedores).
3. Importador de Odoo (`migracion/`): corrida de prueba con reporte y carga en la base local.
