# Bitácora de sesiones

Una entrada por sesión de trabajo, **la más reciente arriba**. Formato:

```
## AAAA-MM-DD · <máquina> · <quién>
**Hecho:** ...
**Quedó pendiente:** ...
**Siguiente sesión:** ...
```

---

## 2026-11-30 · laptop de trabajo · Antonio + Claude Code

**Hecho:**
- Se decidió arrancar el código sin esperar las decisiones comerciales (precio, compras en Fase 1): no bloquean S0.
- Instalado **JDK 25 (Temurin)** con winget. El `java` por defecto de esa máquina sigue siendo 1.8 → usar `JAVA_HOME`.
- **Backend** generado con Spring Initializr (Spring Boot 4.2, Java 25, Modulith 2.2) y construido:
  módulos `compartido`, `organizacion`, `identidad`, `auditoria`; login por sesión + CSRF; 7 roles con permisos;
  admin inicial; bitácora inmutable; Flyway V1–V3; 7 pruebas en verde (Testcontainers).
- **Frontend** React 19 + Vite 8 + Tailwind 4 + TanStack Query + React Router 8: login, rutas protegidas por permiso,
  esqueletos de `/mostrador`, `/caja`, `/admin`, `/pantalla`.
- `infra/docker-compose.yml` (Postgres 17), CI en GitHub Actions, README.
- Prueba manual de punta a punta: login por el proxy de Vite, sucursales, bitácora con IP.
- Repo creado y subido: **github.com/fapa03/arabesApp** (commit inicial `77aba57`).
- Instalado `gh` y autenticado como `fapa03`. Claude toma el control de git del día a día (sin merge).
- El CI de `main` falló: `mvnw` sin permiso de ejecución → **PR #1** (`fix/mvnw-ejecutable`) con CI en verde.
- Se preguntó por **lazydocker**: se usa como interfaz; el motor sigue siendo Docker Desktop.
- Se creó esta carpeta `docs/` + `CLAUDE.md` para retomar en cualquier máquina.

**Quedó pendiente:**
- Merge del PR #1 y del PR de documentación.
- Protección de `main`, invitar a Jesús, Dependabot y Secret scanning.
- Resto de S0: PIN en terminales, 2FA, Spring Session JDBC, cliente TS desde OpenAPI, shadcn/ui, Figma, PAC, AWS.

**Siguiente sesión:** Sprint S1 — catálogo en `feat/catalogo`.
