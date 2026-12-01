# 10 · Flujo de trabajo

## Repositorio

- **GitHub:** https://github.com/fapa03/arabesApp (privado). A futuro puede moverse a una organización de Cobalion
  (GitHub redirige la URL vieja).
- **Monorepo:**
  ```
  arabesApp/
  ├─ backend/     Spring Boot
  ├─ frontend/    React + Vite
  ├─ infra/       docker-compose; después Caddyfile, scripts, Terraform
  ├─ migracion/   (por crear) ETL desde Odoo
  ├─ docs/        esta documentación
  └─ .github/     CI
  ```

## Ramas (trunk-based)

| Rama | Para qué |
|---|---|
| `main` | Siempre desplegable. **Nadie hace commit directo** |
| `feat/<tema>` | Funcionalidad nueva (`feat/catalogo`) |
| `fix/<tema>` | Corrección (`fix/mvnw-ejecutable`) |
| `docs/<tema>` | Solo documentación |
| `chore/<tema>` | Dependencias, configuración, herramientas |

- Ramas **cortas** (días, no semanas). Lo que no esté listo para el usuario va **oculto tras una bandera de configuración**.
- Cada rama → **Pull Request** → **revisión cruzada** entre los dos socios → merge a `main`.

## Commits: Conventional Commits, en español

```
<tipo>(<alcance opcional>): <descripción en imperativo>

feat(catalogo): agregar búsqueda difusa por nombre y SKU
fix(ci): marcar mvnw como ejecutable para el runner de Linux
docs: documentación del proyecto para retomar en otra máquina
chore(deps): actualizar Spring Boot a 4.2.1
```
Tipos: `feat`, `fix`, `docs`, `refactor`, `test`, `chore`, `perf`, `ci`. Permite generar notas de versión
automáticas para el cliente.

## Pull Requests

- Título = mensaje de commit principal.
- Descripción: **problema, cambio y cómo se verificó**.
- El **CI debe estar en verde** antes del merge.
- Merge preferido: *squash* (un commit por PR en `main`).

## CI (GitHub Actions)

Archivo: `.github/workflows/ci.yml`. Corre en cada PR y en cada push a `main`.

| Job | Qué hace |
|---|---|
| `backend` | JDK 25 + `./mvnw -B verify`: compila, pruebas (Testcontainers usa el Docker del runner) y `ModularityTests` |
| `frontend` | Node 26 + `npm ci`, `npm run lint`, `npm run build` |

Ver resultados: pestaña **Actions** del repo, o `gh run list` / `gh run view <id> --log-failed`.

**Pendiente:** Dependabot, CodeQL, escaneo de secretos, imagen Docker a GHCR, despliegue a staging y producción.

## Configuración pendiente en GitHub

- [ ] **Branch protection** en `main`: PR obligatorio, CI verde obligatorio, sin force-push.
- [ ] Invitar a **Jesús** como colaborador.
- [ ] Activar **Dependabot alerts** y **Secret scanning**.

## Cómo trabaja Claude Code en este repo

Acordado el 30 nov 2026 (Claude tiene el control de git del día a día):

| Claude sí | Claude no |
|---|---|
| Crea ramas `feat/`, `fix/`, `docs/`, `chore/` | Commit directo a `main` |
| Hace commits (Conventional Commits, en español) | `push --force` ni reescribir historia ya subida |
| Hace push de las ramas y **abre los PRs con `gh`** | **Merge de PRs** (eso lo revisa y aprueba Antonio o Jesús) |
| Revisa el CI (`gh run`) y corrige si falla | Publicar secretos o datos del cliente |

Al empezar una sesión nueva, Claude debe leer `CLAUDE.md`, [01 Estado actual](01-estado-actual.md) y la última
entrada de la [Bitácora](bitacora.md).

## Rutina de cada sesión

1. `git fetch --all --prune` y ver PRs abiertos (`gh pr list`).
2. Leer [01 Estado actual](01-estado-actual.md).
3. Trabajar en una rama.
4. Al terminar: commit, push, PR, y **actualizar 01 + Bitácora** en el mismo PR.

## Releases (cuando exista producción)

- Tag `v1.x.x` en `main` → aprobación manual → despliegue a producción **después de las 21:00**.
- Plan de reversa: volver a la imagen anterior con un comando.
- Migraciones siempre compatibles hacia atrás.
