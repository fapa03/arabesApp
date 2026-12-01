# 06 · Seguridad, roles y permisos

La seguridad es el diferenciador de Cobalion frente al partner de Odoo. Que se note.

## Medidas

| Tema | Medida | Estado |
|---|---|---|
| Autenticación | Spring Security con **sesión en cookie HttpOnly / SameSite=Lax** (no JWT). Timeout 12 h (un turno) | ✅ |
| CSRF | `csrf.spa()`: cookie `XSRF-TOKEN` legible por JS → header `X-XSRF-TOKEN` en cada POST/PUT/DELETE | ✅ |
| Fijación de sesión | Nuevo id de sesión al iniciar sesión | ✅ |
| Contraseñas | `DelegatingPasswordEncoder` (bcrypt por defecto, hash con prefijo `{bcrypt}`) | ✅ |
| Respuestas de error | 401 JSON sin redirección; nada de formularios de login de Spring | ✅ |
| Rutas | `/api/**` requiere sesión; todo lo que no esté listado se **niega** (`denyAll`) | ✅ |
| Swagger | Deshabilitado en perfil `prod` | ✅ |
| Cookie `Secure` | `COOKIE_SECURE=true` detrás de HTTPS (perfil `prod` lo fuerza) | ✅ |
| Bitácora | Tabla `auditoria` inmutable (trigger): usuario, terminal, IP, acción, entidad, detalle JSON | ✅ (logins) |
| **Terminales compartidas** | La PC del mostrador se registra como terminal; los vendedores entran con **usuario + PIN** y se cambia de vendedor sin cerrar el POS | ⬜ |
| **2FA (TOTP)** | Obligatorio para Admin y Gerente | ⬜ |
| **Autorizaciones en sitio** | Descuento sobre el límite, cancelaciones y crédito excedido piden **PIN del gerente** en la misma pantalla y quedan en bitácora | ⬜ |
| Datos personales | TLS en tránsito, cifrado en reposo (RDS/S3), acceso mínimo. Cumple el contrato de encargo de tratamiento | ⬜ (al desplegar) |
| Secretos | AWS Secrets Manager o SSM. **Nada en el repo** | — |
| Pentest | Interno antes de producción, base **OWASP ASVS nivel 2**; resumen para el cliente | ⬜ S7 |

## Endpoints de autenticación

| Método | Ruta | Sesión | Qué hace |
|---|---|---|---|
| GET | `/api/auth/csrf` | No | Fuerza la cookie `XSRF-TOKEN` (llamarla antes del primer POST) |
| POST | `/api/auth/login` | No (requiere CSRF) | `{username, password}` → 200 con la sesión, o 401 |
| GET | `/api/auth/me` | Sí | Usuario actual: id, username, nombre, roles, permisos, sucursales |
| POST | `/api/auth/logout` | Sí | 204, invalida la sesión |

El frontend hace todo esto en `src/api/client.ts` y `src/auth/sesion.ts`.

## Permisos y roles

**El código revisa permisos, nunca roles.** Los roles son grupos de permisos editables desde el admin; así
"agregar el plantel administrativo" es crear un rol, no programar.

- Enum: `backend/src/main/java/com/cobalion/pos/identidad/Permiso.java`
- Semilla: `V2__identidad.sql`
- Uso en endpoints: `@PreAuthorize("hasAuthority('CAJA_COBRAR')")`
- Uso en frontend: `tienePermiso(sesion, 'CAJA_COBRAR')` y `<RequiereSesion permiso="..."/>`

### Matriz (plan 7.5)

| Permiso | Admin | Gerente | Vendedor | Cajero | Almacén | Chofer | Contador |
|---|:-:|:-:|:-:|:-:|:-:|:-:|:-:|
| Buscar productos, existencias y ubicaciones | ✅ | ✅ | ✅ | ✅ | ✅ | — | 👁 |
| Crear notas y cotizaciones | ✅ | ✅ | ✅ | ✅ | — | — | — |
| Descuento manual hasta el límite (ej. 5%) | ✅ | ✅ | ✅ | ✅ | — | — | — |
| Descuento sobre el límite | ✅ | ✅ | 🔑 | 🔑 | — | — | — |
| Cobrar, cortes de caja | ✅ | ✅ | — | ✅ | — | — | 👁 |
| Cancelar o devolver notas cobradas | ✅ | ✅ | — | 🔑 | — | — | — |
| Cargar a crédito (dentro del límite) | ✅ | ✅ | — | ✅ | — | — | — |
| Crédito excedido o cliente vencido | ✅ | ✅ | — | 🔑 | — | — | — |
| Alta y edición de clientes y convenios | ✅ | ✅ | Alta básica | Alta básica | — | — | 👁 |
| Precios, costos, productos | ✅ | ✅ | — | — | — | — | 👁 |
| Ver costo y utilidad | ✅ | ✅ | — | — | — | — | ✅ |
| Órdenes de compra | ✅ | ✅ | — | — | Borrador | — | 👁 |
| Recepciones y traspasos | ✅ | ✅ | — | — | ✅ | — | — |
| Ajustes de inventario | ✅ | ✅ | — | — | 🔑 | — | — |
| Reglas de mínimos y máximos | ✅ | ✅ | — | — | — | — | — |
| Recibir notificaciones de stock | ✅ | ✅ | ✅ | — | ✅ | — | — |
| Dashboards | Todo | Su sucursal | — | — | — | — | Financieros |
| Facturar y cancelar CFDI | ✅ | ✅ | — | Facturar | — | — | ✅ |
| Entregas asignadas | ✅ | ✅ | — | — | — | Solo las suyas | — |
| Usuarios, roles y configuración | ✅ | — | — | — | — | — | — |

✅ permitido · 🔑 requiere PIN del gerente (no se asigna al rol) · 👁 solo lectura (pendiente: permisos `*_CONSULTAR`) · — sin acceso

### Mapeo a permisos del código
| Permiso (enum) | Fila de la matriz |
|---|---|
| `PRODUCTO_CONSULTAR` | Buscar productos |
| `NOTA_CREAR` | Crear notas y cotizaciones |
| `DESCUENTO_HASTA_LIMITE` / `DESCUENTO_SOBRE_LIMITE` | Descuentos |
| `CAJA_COBRAR`, `CAJA_CORTE` | Cobrar, cortes |
| `NOTA_CANCELAR` | Cancelar o devolver |
| `CREDITO_CARGAR`, `CREDITO_EXCEDIDO` | Crédito |
| `CLIENTE_ALTA_BASICA`, `CLIENTE_ADMINISTRAR` | Clientes |
| `CATALOGO_ADMINISTRAR`, `COSTO_VER` | Precios, costos, utilidad |
| `COMPRA_BORRADOR`, `COMPRA_ADMINISTRAR` | Órdenes de compra |
| `INVENTARIO_RECEPCION`, `INVENTARIO_AJUSTE` | Recepciones, ajustes |
| `MINMAX_ADMINISTRAR`, `NOTIFICACION_STOCK` | Mínimos y notificaciones |
| `DASHBOARD_TODO`, `DASHBOARD_SUCURSAL`, `DASHBOARD_FINANCIERO` | Dashboards |
| `CFDI_FACTURAR`, `CFDI_CANCELAR` | Facturación |
| `ENTREGA_PROPIAS`, `ENTREGA_ADMINISTRAR` | Entregas |
| `SISTEMA_ADMINISTRAR` | Usuarios, roles, configuración |

### Descripción de roles
- **Vendedor:** vende y asesora. No cobra, no ve costos, no cancela. Descuentos con tope.
- **Cajero:** cobra, corta caja, carga a crédito dentro del límite, factura en caja.
- **Almacén:** recibe mercancía, hace traspasos, borradores de OC.
- **Chofer:** solo sus entregas del día y la evidencia.
- **Gerente:** todo lo operativo de su sucursal, autorizaciones con PIN, reglas, dashboards de su sucursal.
- **Admin:** dueño de Arabes (y Cobalion para soporte, con usuario propio que queda en bitácora).
- **Contador:** solo lectura de lo financiero y exportaciones.

## Bitácora de auditoría

- API: interfaz `com.cobalion.pos.auditoria.Bitacora` → `registrar(accion, usuarioId, entidad, entidadId, detalleJson)`.
- Se guarda en **transacción propia** (`REQUIRES_NEW`): el registro queda aunque la operación auditada falle.
- La terminal se toma del header `X-Terminal` (lo mandará cada PC registrada).
- Acciones registradas hoy: `LOGIN`, `LOGIN_FALLIDO`. Próximas: cancelaciones, autorizaciones con PIN, cambios de
  precio, ajustes de inventario, cambios de permisos.
