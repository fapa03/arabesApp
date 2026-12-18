# Arabes POS — Cobalion

POS/ERP para Arabes Ferretería. Monolito modular (Spring Boot) + React PWA + PostgreSQL.

**Documentación completa en [`docs/`](docs/README.md)** — empieza por [Estado actual](docs/01-estado-actual.md)
y, en una máquina nueva, por [Entorno de desarrollo](docs/09-entorno-de-desarrollo.md).

## Estructura

```
backend/    Spring Boot 4.2 · Java 25 · Spring Modulith · Flyway · Testcontainers
frontend/   React 19 · TypeScript · Vite · Tailwind · TanStack Query · React Router
infra/      docker-compose (Postgres local); después Caddyfile, scripts, Terraform
.github/    CI: pruebas backend + lint/build frontend en cada PR
```

## Requisitos

- JDK 25 (Temurin) — `JAVA_HOME` apuntando a él
- Node 26
- Docker Desktop (Postgres local y Testcontainers)

## Correr en local

```bash
# 1. Base de datos
docker compose -f infra/docker-compose.yml up -d

# 2. Backend (http://localhost:8080) — perfil dev crea el usuario admin/admin
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev

# 3. Frontend (http://localhost:5173) — hace proxy de /api al backend
cd frontend
npm install
npm run dev
```

Entra con **admin / admin**. API documentada en http://localhost:8080/swagger-ui.html (solo fuera de prod).

Alternativa sin docker-compose: correr `TestPosBackendApplication` (en `src/test`) desde el IDE;
levanta un Postgres desechable con Testcontainers.

## Pruebas

```bash
cd backend && ./mvnw verify      # unitarias + integración (Postgres real) + límites entre módulos
cd frontend && npm run lint && npm run build
```

## Módulos del backend

Cada paquete directo de `com.cobalion.pos` es un módulo. Otros módulos solo pueden usar los tipos
del paquete raíz (su API pública); lo que está en `internal/` es privado. `ModularityTests` rompe
el build si alguien se salta esa regla.

| Módulo | Estado |
|---|---|
| `compartido` | `EntidadBase` (UUIDv7, versión, auditoría de columnas), `UuidV7` |
| `organizacion` | Sucursales (`MATRIZ` sembrada) |
| `identidad` | Usuarios, roles, permisos finos, login con sesión en cookie + CSRF |
| `auditoria` | Bitácora inmutable (trigger que impide UPDATE/DELETE); registra logins |

## Convenciones

- **IDs:** UUIDv7 generados en la app (`UuidV7.nuevo()`), nunca secuencias.
- **Dinero:** `NUMERIC(14,2)` / `BigDecimal`. Nunca `float`/`double`.
- **Esquema:** solo Flyway (`db/migration/V{n}__{modulo}.sql`); Hibernate solo valida.
  Migraciones compatibles hacia atrás.
- **Permisos, no roles:** los endpoints revisan `hasAuthority('CAJA_COBRAR')`, nunca el rol.
- **Commits:** Conventional Commits (`feat:`, `fix:`, `chore:`…).

## Seguridad

- Sesión en cookie HttpOnly/SameSite=Lax (12 h). `COOKIE_SECURE=true` detrás de HTTPS.
- CSRF: cookie `XSRF-TOKEN` → header `X-XSRF-TOKEN` (lo hace `src/api/client.ts`).
- Admin inicial en producción: variables `ADMIN_USERNAME` / `ADMIN_PASSWORD` (solo si la tabla
  de usuarios está vacía).

## Variables de entorno (backend)

| Variable | Default (dev) |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/pos` |
| `DB_USERNAME` / `DB_PASSWORD` | `pos` / `pos` |
| `COOKIE_SECURE` | `false` |
| `ADMIN_USERNAME` / `ADMIN_PASSWORD` | vacío (perfil `dev`: admin/admin) |
