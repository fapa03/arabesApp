# Bitácora de sesiones

Una entrada por sesión de trabajo, **la más reciente arriba**. Formato:

```
## AAAA-MM-DD · <máquina> · <quién>
**Hecho:** ...
**Quedó pendiente:** ...
**Siguiente sesión:** ...
```

---

## 2026-12-17 · laptop de trabajo · Antonio + Claude Code

**Hecho:**
- Se aclaró el estado: solo había cimientos (login, permisos, auditoría) y pantallas de esqueleto; no se podía hacer demo.
- Antonio autorizó **por ahora** dejar cosas específicas de Arabes (D-27).
- **S1 catálogo adelantado** en `feat/catalogo` (encima de `docs/documentacion`):
  - V4: unidades con clave SAT, categorías, productos (SKU `FER-`, precios con IVA, costo, clave SAT), códigos de barras.
  - API de productos/categorías/unidades con permisos; costo solo con `COSTO_VER`; alta y cambio de precio en bitácora.
  - Búsqueda difusa con normalización fonética del español; exacto por escáner. Probada contra el backend real.
  - Frontend: `/admin` con tarjetas, `/admin/catalogo` (tabla + panel de alta/edición), `/mostrador` consulta de precios.
  - 44 productos de ejemplo en perfil `dev`. 15 pruebas en verde; lint y build del frontend en verde.
- Decisiones D-22 a D-27 (dinero como string, precios con IVA, producto = variante, búsqueda, ProblemDetail, Arabes).
- Trampas nuevas documentadas: `JAVA_HOME` apuntaba a Java 8 aunque `java -version` dijera 25; `spring-boot:run`
  deja el `java` vivo en el 8080 si se mata solo Maven.

**Quedó pendiente:**
- Merge de #1, #2 y el PR del catálogo (en ese orden).
- Revisar visualmente las pantallas nuevas en el navegador (se probaron por API y build, no con capturas).
- Resto de S1: presentaciones con factor, imágenes, importación Odoo. Resto de S0 sin cambios.

**Siguiente sesión:** importación desde Odoo (pedir un export de productos) o carrito del mostrador (S3).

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
