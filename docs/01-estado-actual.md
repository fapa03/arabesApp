# 01 · Estado actual

*Última actualización: 17 dic 2026.* Actualiza este archivo al cerrar cada sesión.

## Resumen en una línea

**S1 (catálogo) adelantado y en PR** (`feat/catalogo`): alta/edición de productos, búsqueda tolerante a errores y
consulta de precios en el mostrador, ya demostrables. S0 sigue con pendientes (PIN, 2FA, protección de `main`…).

## Dónde está cada cosa

| Qué | Dónde |
|---|---|
| Código | https://github.com/fapa03/arabesApp (privado) |
| Rama principal | `main` (protegida por flujo de PR; ver [10](10-flujo-de-trabajo.md)) |
| CI | GitHub Actions → `.github/workflows/ci.yml` |
| Documentos comerciales y contratos | Vault Obsidian `ProyectoArabes` (no está en este repo) |
| Plan de aplicación original (v1.1) | Vault: `Plan de aplicacion - Cobalion x Arabes.md`. Esta carpeta `docs/` lo reemplaza para todo lo técnico |

## Pull Requests abiertos

| PR | Rama | Estado | Qué falta |
|---|---|---|---|
| #1 | `fix/mvnw-ejecutable` | CI ✅ | Merge. Arregla el CI de `main`: `mvnw` no tenía permiso de ejecución |
| #2 | `docs/documentacion` | CI ✅ | Merge. Documentación + `CLAUDE.md`. Está encima del #1 |
| (nuevo) | `feat/catalogo` | Ver PR | Catálogo S1. Está encima del #2: **hacer merge en orden #1 → #2 → catálogo** |

> **Ojo:** el CI de `main` está en **rojo** hasta que se haga merge del PR #1.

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
- ⬜ Presentaciones con factor (caja → pieza), imágenes, importación desde Odoo, código por proveedor (S5),
  TanStack Table, administrar categorías (renombrar/desactivar), cuándo aplica el precio de mayoreo (S3).

## Demo que se puede hacer hoy

1. `docker compose -f infra/docker-compose.yml up -d`, backend con perfil `dev`, `npm run dev`.
2. Entrar con `admin/admin` → **Admin → Catálogo**: buscar, editar un precio, dar de alta un producto.
3. **Mostrador**: consulta de precios; escribir con errores o pegar un código de barras (`7501206600014`).

## Pendiente del Sprint S0

Según el plan, S0 incluye además:

- [ ] Merge del PR #1 (CI de `main` en verde)
- [ ] Protección de la rama `main` en GitHub (PR obligatorio + CI verde)
- [ ] Invitar a Jesús como colaborador
- [ ] Activar Dependabot y Secret scanning
- [ ] **Prototipo en Figma** de mostrador, pantalla del cliente y caja, **validado con los vendedores** (bloquea S3)
- [ ] Login con **PIN** en terminales compartidas (cambiar de vendedor sin cerrar el POS)
- [ ] **2FA (TOTP)** obligatorio para Admin y Gerente
- [ ] Sesiones persistentes (Spring Session JDBC) para que un despliegue no cierre las sesiones
- [ ] Generar el cliente TypeScript desde el OpenAPI (orval u openapi-typescript)
- [ ] shadcn/ui como base de componentes
- [ ] Cuenta en el PAC (Facturapi) con ambiente de pruebas
- [ ] Cuenta AWS + solicitud de AWS Activate

## Siguiente paso inmediato

1. Antonio revisa y hace merge de #1 → #2 → catálogo.
2. Terminar S1: presentaciones con factor de conversión e **importación desde Odoo** (necesita un export de prueba).
3. O, si se prefiere demo de venta antes: arrancar el carrito del mostrador (S3) sobre la consulta de precios.
