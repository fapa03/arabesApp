# 01 · Estado actual

*Última actualización: 30 nov 2026.* Actualiza este archivo al cerrar cada sesión.

## Resumen en una línea

**Sprint S0 (base técnica) casi terminado.** Backend, frontend, login con roles, bitácora de auditoría y CI
funcionando. Siguiente: **Sprint S1, catálogo**.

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
| #1 | `fix/mvnw-ejecutable` | CI ✅ | Merge (revisión de Antonio). Arregla el CI de `main`: `mvnw` no tenía permiso de ejecución |
| — | `docs/documentacion` | En curso | Esta documentación. Se creó encima de `fix/mvnw-ejecutable` para que su CI pase |

> **Ojo:** el CI de `main` está en **rojo** hasta que se haga merge del PR #1.

## Qué está construido (Sprint S0)

### Backend (`backend/`)
| Pieza | Estado | Detalle |
|---|---|---|
| Proyecto Spring Boot 4.2 + Java 25 + Maven | ✅ | Generado con Spring Initializr |
| Monolito modular (Spring Modulith 2.2) | ✅ | Módulos `compartido`, `organizacion`, `identidad`, `auditoria`. `ModularityTests` rompe el build si se violan los límites |
| Base de entidades | ✅ | `EntidadBase`: id UUIDv7, `version` (bloqueo optimista), `creado_en/por`, `actualizado_en/por` |
| Migraciones Flyway | ✅ | V1 sucursal (+ `pg_trgm`), V2 usuarios/roles/permisos (7 roles sembrados), V3 auditoría inmutable |
| Login con sesión en cookie | ✅ | `POST /api/auth/login`, `GET /api/auth/me`, `POST /api/auth/logout`, `GET /api/auth/csrf` |
| CSRF para SPA | ✅ | Cookie `XSRF-TOKEN` → header `X-XSRF-TOKEN` |
| Permisos finos | ✅ | Enum `Permiso`; authorities `ROLE_X` + nombre de permiso. `@EnableMethodSecurity` activo |
| Admin inicial | ✅ | Se crea si la tabla de usuarios está vacía y hay `ADMIN_USERNAME`/`ADMIN_PASSWORD` (perfil `dev`: admin/admin) |
| Bitácora de auditoría | ✅ | Registra `LOGIN` y `LOGIN_FALLIDO` con IP y terminal (`X-Terminal`). Trigger impide UPDATE/DELETE |
| Endpoint de sucursales | ✅ | `GET /api/sucursales` |
| OpenAPI / Swagger UI | ✅ | `/swagger-ui.html` (deshabilitado en perfil `prod`) |
| Outbox de eventos (Modulith JDBC) | ✅ | Tabla `event_publication` creada al arrancar. Aún no se publica ningún evento |
| Pruebas | ✅ | 7 pruebas: contexto, modularidad, 4 de autenticación con Postgres real (Testcontainers) |

### Frontend (`frontend/`)
| Pieza | Estado | Detalle |
|---|---|---|
| React 19 + TypeScript + Vite 8 | ✅ | |
| Tailwind CSS 4 | ✅ | Vía `@tailwindcss/vite` |
| TanStack Query + React Router 8 | ✅ | |
| Cliente HTTP con CSRF | ✅ | `src/api/client.ts` |
| Login | ✅ | `src/pages/Login.tsx` |
| Rutas protegidas por permiso | ✅ | `/mostrador` (NOTA_CREAR), `/caja` (CAJA_COBRAR), `/admin`, `/pantalla` |
| Pantallas | 🟡 Esqueleto | Cada una dice en qué sprint se construye |
| Proxy de desarrollo | ✅ | `/api` y `/actuator` → `localhost:8080` |

### Infraestructura y herramientas
| Pieza | Estado |
|---|---|
| `infra/docker-compose.yml` con Postgres 17 | ✅ |
| CI: pruebas backend + lint/build frontend | ✅ (pasa en el PR #1) |
| AWS (staging / producción) | ⬜ No iniciado |
| Despliegue automático | ⬜ No iniciado |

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

**Sprint S1 — Catálogo** (rama `feat/catalogo`). Ver detalle en [02 Roadmap](02-roadmap.md#s1--catálogo).
