# Bitácora de sesiones

Una entrada por sesión de trabajo, **la más reciente arriba**. Formato:

```
## AAAA-MM-DD · <máquina> · <quién>
**Hecho:** ...
**Quedó pendiente:** ...
**Siguiente sesión:** ...
```

---

## 2026-12-18 (noche, 3) · laptop de trabajo · Antonio + Claude Code

**Hecho:**
- Merge del PR #8 (V7). Antonio volvió a exportar los productos de Odoo (fuera del repo).
- **Importador de Odoo** en `feat/importador-odoo`: simula, deja un reporte editable y carga todo o nada. Reglas en
  [08](08-migracion-odoo.md#importador-del-catálogo) y D-34.
- Simulación y carga completa probadas con el export real en un Postgres desechable: unos 2,500 productos en 30 s.
- Hallazgos: el sobreprecio "FACTURADO" es 16 % (el IVA); un código de barras capturado como precio; 5 duplicados con el mismo
  código de barras, con y sin el cero inicial.
- Corregido: la bitácora del catálogo se guardaba aunque el cambio se revirtiera.

**Quedó pendiente:** merge del PR. Antonio revisa el reporte; la base local todavía tiene solo los productos de ejemplo.

**Siguiente sesión:** cargar el catálogo real en la base local y revisarlo en el mostrador.

---

## 2026-12-18 (noche, 2) · laptop de trabajo · Antonio + Claude Code

**Hecho:**
- Merge del PR #7 (V6). CI de `main` en verde; la corrida anterior (merge del #6) había fallado por red al bajar el repo.
- **V7 de la ADR-028** en `feat/catalogo-v7`: proveedores (`/api/proveedores`, `/admin/proveedores`) y, en cada producto, su
  código, unidad de compra, contenido y último costo. Reglas en D-33.
- El API cambió: los códigos ya no tienen tipo `PROVEEDOR`; hay `proveedores` en el producto.
- Altas, cambios y bajas de proveedores quedan en la bitácora de auditoría.
- Probado en Edge contra el backend en `dev`. En la base local quedaron "Proveedor de prueba A" y "Proveedor de prueba B"; el
  A está puesto al "Cable THW calibre 10 negro".

**Quedó pendiente:** merge del PR de V7.

**Siguiente sesión:** importador de Odoo. Necesita que Antonio vuelva a exportar los productos.

---

## 2026-12-18 (noche) · laptop de trabajo · Antonio + Claude Code

**Hecho:**
- Merge del PR #6 (V5).
- **V6 de la ADR-028** en `feat/catalogo-v6`: mayoreo con cantidad mínima, etiquetas con sobreprecio al facturar
  (`/api/etiquetas`, `/admin/etiquetas`) y ambos precios en el mostrador. Reglas en D-32.
- Los cambios de mayoreo, de etiquetas y de su porcentaje quedan en la bitácora de auditoría.
- Probado en Edge contra el backend en `dev`. En la base local quedó la etiqueta "Sobreprecio al facturar" con 7.5 %
  (inventado para probar), puesta al producto de prueba "Cable THW calibre 10 negro".

**Quedó pendiente:** merge del PR de V6. Los productos de ejemplo ya cargados tienen precio de mayoreo sin mínimo: no aplica
hasta capturarlo. Confirmar con el cliente la propuesta aceptada por Antonio: el sobreprecio también aplica al mayoreo y,
si hay excepciones, se marcan por cliente (lo necesita S3). El registro básico de clientes no tiene sprint en el roadmap.

**Siguiente sesión:** V7 (proveedores por producto).

---

## 2026-12-18 (tarde) · laptop de trabajo · Antonio + Claude Code

**Hecho:**
- **V5 de la ADR-028** en `feat/catalogo-v5`: códigos con tipo, unidades Par/Bolsa/Hora/Servicio y presentaciones (migración,
  API, búsqueda, `/admin/catalogo` y `/mostrador`). D-31 con las reglas de unicidad.
- El API cambió: `codigosBarras` ahora es `codigos: [{tipo, codigo}]`, y hay `presentaciones`.
- Claves SAT verificadas en `phpcfdi/resources-sat-catalogs` (copia comunitaria de `c_ClaveUnidad` 4.0): `PR`, `XBG`, `HUR`,
  `E48`. Falta que el contador las valide.
- Corregido un fallo de S1: al editar un producto se guardaba, pero el panel no se cerraba.
- Probado en Edge contra el backend en `dev`. Quedó el producto de prueba "Cable THW calibre 10 negro" en la base local.

**Quedó pendiente:** merge del PR de V5. Los códigos `PROVEEDOR` son únicos entre todos los proveedores; revisarlo en V7.

**Siguiente sesión:** V6 (mayoreo por producto + etiquetas con +% al facturar).

---

## 2026-12-18 · laptop de trabajo · Antonio + Claude Code

**Hecho:**
- Merge de #1, #2 y #3 (en ese orden, con merge commit); CI de `main` en verde; ramas borradas.
- Antonio exportó los productos de Odoo (2,727). Análisis en [08](08-migracion-odoo.md#primer-export-de-productos-dic-2026):
  precios sin IVA, 216 productos basura, referencias con 3 códigos, proveedor dentro de la categoría, duplicados por
  proveedor, pares "FACTURADO". El CSV **no** se sube (excluido en `.git/info/exclude`).
- Respuestas del cliente (referencia de etiqueta, FACTURADO, Grupo familia vacío) → inbox y procesadas.
- Propuesta de modelo estándar de productos, presentaciones, listas de precios e inventario: **ADR-028** (Antonio de
  acuerdo; falta Jesús).
- Documentación: `docs/` como bóveda de Obsidian (enlaces Markdown, `.obsidian/app.json` compartido), `00-inbox/`,
  `decisiones/` con plantilla y ADR completas, `tablero.md` (Kanban) en lugar del checklist de S0, frontmatter solo en
  ADRs y módulos, reglas nuevas en `CLAUDE.md`.
- Vault `ProyectoArabes` depurado: queda solo el negocio de Cobalion (`Inicio.md`); lo técnico y obsoleto a `_Archivo/`;
  se borró `build/` (salida de Maven que había caído ahí).
- El sistema cerró el `npm run dev` por poca memoria (no fue el proyecto).

- Después del PR #4: Antonio lidera (D-30); **ADR-028 aceptada** con dos ajustes: "FACTURADO" = etiqueta con regla +%
  al facturar y mayoreo configurable por producto (cantidad mínima). El CSV del export se borró: hay que reexportar
  para el importador.

**Quedó pendiente:** V5–V7 e importador. La sesión continúa en la extensión de VS Code.

**Siguiente sesión:** V5 (códigos con tipo, unidades nuevas, presentaciones).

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
