# CLAUDE.md — arabesApp

POS/ERP de Cobalion para Arabes Ferretería (Los Mochis). Reemplaza Odoo. Equipo: 2 socios (Antonio y Jesús),
part-time. Escribe todo (código de dominio, docs, commits, respuestas) **en español**.

## Al empezar cada sesión
1. Lee `docs/01-estado-actual.md`, la entrada más reciente de `docs/bitacora.md` y `docs/tablero.md`.
   Si hay notas sin procesar en `docs/00-inbox/`, avísalo.
2. `git fetch --all --prune`, `git status` y `gh pr list` para ver ramas y PRs abiertos.
3. El índice completo de la documentación está en `docs/README.md`.

## Al cerrar cada sesión
Actualiza `docs/01-estado-actual.md` y `docs/tablero.md`, y agrega una entrada en `docs/bitacora.md` (más reciente
arriba), en el mismo PR.

## Git (Claude tiene el control del día a día)
- Trabaja en ramas `feat/`, `fix/`, `docs/`, `chore/`. **Nunca commit directo a `main`.**
- Conventional Commits en español: `feat(catalogo): agregar búsqueda difusa`.
- Push de la rama y abre el PR con `gh pr create`. Revisa el CI con `gh run list` / `gh run view --log-failed`.
- **Nunca hagas merge de PRs**, ni `push --force`, ni reescribas historia ya subida.
- Remoto: `https://github.com/fapa03/arabesApp` (privado).

## Stack y comandos
- Backend: Spring Boot 4.2, **Java 25**, Maven wrapper, Spring Modulith 2.2, Flyway, Postgres 17, Testcontainers.
- Frontend: React 19, TypeScript, Vite 8, Tailwind 4, TanStack Query, React Router 8, oxlint.

```bash
docker compose -f infra/docker-compose.yml up -d                          # Postgres local
cd backend && ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev        # :8080, crea admin/admin
cd frontend && npm install && npm run dev                                  # :5173 (proxy /api → 8080)
cd backend && ./mvnw verify                                                # pruebas (requiere Docker)
cd frontend && npm run lint && npm run build
```

## Trampas del entorno (Windows)
- `./mvnw` usa `JAVA_HOME`, no el `java` del PATH: aunque `java -version` diga 25, si falla con
  `Unsupported major.minor version`, exporta `JAVA_HOME` al JDK 25
  (Git Bash: `export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot"`; ajusta la carpeta).
- Docker Desktop puede no estar corriendo: sin él fallan las pruebas y el compose. El usuario prefiere **lazydocker** como interfaz.
- Si `gh` no está en el `PATH` de la sesión: `"/c/Program Files/GitHub CLI/gh.exe"`.
- Archivos de texto con fin de línea LF (`.gitattributes`); `mvnw` debe conservar el bit ejecutable.

## Reglas de arquitectura (no negociables)
- Monolito modular: cada paquete directo de `com.cobalion.pos` es un módulo. Otros módulos solo usan su paquete raíz;
  lo de `internal/` es privado. `ModularityTests` lo verifica.
- Entidades extienden `EntidadBase` (UUIDv7 generado en la app, `version`, `creado_en/por`, `actualizado_en/por`).
- Esquema **solo** por Flyway (`V{n}__tema.sql`); Hibernate en `validate`. Nunca editar una migración ya en `main`.
- Dinero `NUMERIC(14,2)` / `BigDecimal`, nunca float/double. `sucursal_id` en toda tabla operativa.
- Endpoints protegidos por **permiso** (`hasAuthority('CAJA_COBRAR')`), nunca por rol.
- Nada específico de Arabes en el código: el producto se revende a otras ferreterías (configuración en BD).
- Nada de secretos en el repo. Nada comercial (precios, contratos) en el repo: vive en el vault privado `ProyectoArabes`.

## Documentación (`docs/`, también bóveda de Obsidian)
- El **código** dice cómo funciona hoy; `docs/` dice **por qué** y **qué reglas de negocio** cumplir. No documentes lo
  que el código ya dice ni micro-cambios.
- `docs/` incluye las reglas de negocio de la app de Arabes. Lo comercial de Cobalion (precios, contratos, estrategia)
  vive en el vault `ProyectoArabes`: no lo leas ni lo copies salvo que te lo pidan.
- **Inbox** (`docs/00-inbox/`): material crudo del cliente. Al procesarlo: reglas → `05-modulos-funcionales.md` (o el
  doc del tema), decisiones → ADR, pendientes → `tablero.md`; marca la nota como procesada.
- **Decisiones:** una línea en `12-decisiones.md`; las grandes además `docs/decisiones/ADR-0XX-*.md` con la plantilla.
  Nunca reescribas una decisión: crea otra que la reemplace y marca la vieja como obsoleta.
- **Formato:** enlaces Markdown `[texto](ruta.md)` (nunca `[[wikilinks]]`), diagramas `mermaid`, frontmatter solo en
  ADRs y documentos de módulo.
- Datos exportados del cliente (CSV de Odoo, etc.) **nunca** se suben al repo.
