# 09 · Entorno de desarrollo

Guía para dejar **cualquier máquina Windows** (laptop personal o equipo del trabajo) lista para trabajar en arabesApp.
Tiempo estimado: 20–30 minutos.

## 1. Herramientas

| Herramienta | Versión | Instalación (PowerShell) | Verificar |
|---|---|---|---|
| Git for Windows | 2.5x+ | `winget install --id Git.Git -e` | `git --version` |
| **JDK 25 (Temurin)** | 25 | `winget install --id EclipseAdoptium.Temurin.25.JDK -e` | `java -version` (ver nota abajo) |
| Node.js | 26 (LTS) | `winget install --id OpenJS.NodeJS.LTS -e` | `node -v` |
| Docker Desktop | reciente | `winget install --id Docker.DockerDesktop -e` | `docker info` |
| GitHub CLI | 2.x | `winget install --id GitHub.cli -e` | `gh --version` |
| lazydocker (opcional) | — | `scoop install lazydocker` | `lazydocker --version` |
| IDE | — | IntelliJ IDEA (backend) y/o VS Code (frontend) | — |
| Claude Code (opcional) | — | Ver docs de Anthropic | `claude --version` |

> **Cierra y vuelve a abrir la terminal** después de instalar, para que se actualice el `PATH`.
> Una sesión de Claude Code que ya estaba abierta tampoco ve lo recién instalado: usa la ruta completa
> (ej. `"C:\Program Files\GitHub CLI\gh.exe"`) o reinicia la sesión.

### Nota sobre Java (importante)
Si la máquina tiene JDKs viejos (en la laptop de trabajo el `java` por defecto es 1.8), Maven usará el equivocado.
Define `JAVA_HOME` apuntando al JDK 25:

```powershell
# Ver la carpeta exacta instalada
Get-ChildItem "C:\Program Files\Eclipse Adoptium"

# Para el usuario (permanente). Ajusta la carpeta a la que veas arriba
[Environment]::SetEnvironmentVariable("JAVA_HOME", "C:\Program Files\Eclipse Adoptium\jdk-25.0.5.10002-hotspot", "User")
```
En Git Bash, solo para la sesión:
```bash
export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot"
```
`./mvnw` usa `JAVA_HOME`; no importa qué `java` esté primero en el `PATH`.

### Nota sobre `spring-boot:run`
- Al detener `./mvnw spring-boot:run` matando solo el proceso de Maven, el `java` hijo puede quedar vivo con el
  puerto 8080 ocupado ("Port 8080 was already in use"). Búscalo con
  `Get-NetTCPConnection -LocalPort 8080 -State Listen` (PowerShell) y detén ese PID.
- En el perfil `dev` se carga un **catálogo de ejemplo** (44 productos) si la tabla `producto` está vacía.

### Nota sobre Docker
- Docker Desktop **no arranca solo** en la laptop de trabajo: ábrelo antes de correr pruebas o el compose.
  Si se instaló por usuario está en `%LOCALAPPDATA%\Programs\DockerDesktop\Docker Desktop.exe`.
- **lazydocker** es solo una interfaz (ver contenedores, logs, reiniciar); necesita que Docker Desktop (o el motor de
  Docker de WSL) esté corriendo.
- La laptop de trabajo también tiene un motor de Docker propio dentro de WSL (Ubuntu-24.04). Hoy el proyecto usa el de
  Docker Desktop.

## 2. Cuenta de GitHub y credenciales

El repo es **privado**: https://github.com/fapa03/arabesApp. Si la máquina tiene otras cuentas de GitHub/GitLab
(ej. la del trabajo), configura las credenciales **solo dentro del repo**.

```bash
# Login de la CLI (abre el navegador con un código de un solo uso)
gh auth login --hostname github.com --git-protocol https --web
gh auth setup-git        # git usa la sesión de gh para push/pull
gh auth status           # debe decir: Logged in to github.com account fapa03
```

Alternativa con Git Credential Manager (si `gh` no está):
```bash
git credential-manager github login --device   # te da una URL y un código; ábrela en el navegador que quieras
```

> Si la ventana de login muestra **GitLab** en vez de GitHub: revisa `git config --show-origin --get-regexp credential`;
> en la laptop de trabajo hay reglas para un GitLab interno. Fuerza el proveedor dentro del repo con
> `git config credential.provider github`. Ojo: el navegador por defecto puede ser Brave, no Chrome.

## 3. Clonar y configurar el repo

```bash
cd C:/Users/<tu-usuario>/Documents/antonio_dev/Proyectos
git clone https://github.com/fapa03/arabesApp.git AppArabeFerreteria
cd AppArabeFerreteria

# Autor de commits SOLO para este repo
git config user.name  "Tu Nombre"
git config user.email "tu-correo@ejemplo.com"
git config credential.provider github
```

## 4. Correr la app

```bash
# 1) Base de datos (deja el contenedor corriendo)
docker compose -f infra/docker-compose.yml up -d

# 2) Backend en http://localhost:8080 (perfil dev: crea admin/admin si la BD está vacía)
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev

# 3) Frontend en http://localhost:5173 (en otra terminal)
cd frontend
npm install
npm run dev
```

Entra a **http://localhost:5173** con **admin / admin**. Swagger: http://localhost:8080/swagger-ui.html

**Alternativa sin compose:** correr `TestPosBackendApplication` (en `backend/src/test`) desde IntelliJ: levanta un
Postgres desechable con Testcontainers y el perfil `dev`.

### Puertos
| Puerto | Servicio |
|---|---|
| 5432 | Postgres (compose). Usuario/clave/BD: `pos` / `pos` / `pos` |
| 8080 | Backend |
| 5173 | Frontend (Vite, con proxy a 8080) |

## 5. Pruebas

```bash
cd backend && ./mvnw verify                 # requiere Docker corriendo (Testcontainers)
cd frontend && npm run lint && npm run build
```

## 6. Pasar de una máquina a otra

**Antes de dejar la máquina A:**
1. `git status` → todo commiteado (o en una rama WIP).
2. `git push` de tu rama.
3. Actualiza [01 Estado actual](01-estado-actual.md) y la [Bitácora](bitacora.md) y súbelos.

**Al llegar a la máquina B:**
1. `git fetch --all --prune`
2. `git switch <tu-rama>` y `git pull`
3. Lee [01 Estado actual](01-estado-actual.md) y la última entrada de la [Bitácora](bitacora.md).
4. `docker compose -f infra/docker-compose.yml up -d` y arranca backend/frontend.

> **La base de datos local no viaja entre máquinas.** Cada máquina tiene su Postgres en Docker; Flyway crea el esquema
> y el perfil `dev` crea admin/admin. Los datos de prueba que necesites compartir deben ir como migración o script en
> el repo, nunca a mano.

> **La memoria de Claude Code tampoco viaja** (vive en `~/.claude` de cada máquina). Por eso todo el contexto
> necesario está en `CLAUDE.md` (raíz del repo) y en esta carpeta `docs/`.

## 7. Problemas comunes

| Síntoma | Causa | Solución |
|---|---|---|
| `release version 25 not supported` o errores raros de compilación | Maven usa un JDK viejo | Define `JAVA_HOME` al JDK 25 |
| Pruebas fallan con `Could not find a valid Docker environment` | Docker Desktop apagado | Ábrelo y espera a que `docker info` responda |
| `./mvnw: Permission denied` en CI | `mvnw` sin bit de ejecución (repo creado en Windows) | `git update-index --chmod=+x backend/mvnw` (ya corregido en PR #1) |
| Login devuelve 403 | Falta el token CSRF | El POST debe llevar `X-XSRF-TOKEN`; llama antes a `/api/auth/csrf` |
| `gh: command not found` justo después de instalar | `PATH` viejo en la terminal | Abre una terminal nueva o usa la ruta completa |
| La ventana de login de git abre GitLab | Reglas de credenciales de otra cuenta | `git config credential.provider github` en el repo |
| Puerto 5432 ocupado | Otro Postgres local | Detén el otro o cambia el puerto en el compose y `DB_URL` |
