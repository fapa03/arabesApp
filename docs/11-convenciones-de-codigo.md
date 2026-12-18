# 11 · Convenciones de código

## Idioma

- **Dominio en español:** clases, métodos, tablas, columnas y mensajes al usuario (`Sucursal`, `asignarRol`,
  `nombre_completo`, "Usuario o contraseña incorrectos").
- Palabras técnicas del framework se quedan en inglés (`Repository`, `Controller`, `Service`, `Config`).
- Comentarios y documentación en español.

## Nombres actuales del código

El repo se llama `arabesApp`, pero **por dentro el código usa `pos`** (se decidió no renombrar por ahora):

| Elemento | Valor |
|---|---|
| Paquete Java raíz | `com.cobalion.pos` |
| Artefacto Maven | `com.cobalion:pos-backend` |
| Paquete npm | `pos-frontend` |
| BD local | `pos` (usuario `pos`) |
| Proyecto de compose | `arabes-pos` |

Nada específico del cliente va en el código: el producto es reutilizable para otras ferreterías (ver [03](03-arquitectura.md#multi-sucursal-y-multi-cliente)).

## Backend

### Estructura de un módulo
```
com.cobalion.pos.<modulo>/
├─ <ApiPublica>.java          interfaces y records que otros módulos pueden usar
└─ internal/
   ├─ <Entidad>.java          entidades JPA (extienden EntidadBase)
   ├─ <Entidad>Repository.java   package-private
   ├─ <Algo>Service.java      implementa la API pública
   └─ <Algo>Controller.java   REST, package-private
```
- Otros módulos **solo** usan lo del paquete raíz. `ModularityTests` lo verifica.
- Comunicación entre módulos: llamada a la interfaz pública o **evento de dominio** (`ApplicationEventPublisher` +
  `@ApplicationModuleListener`) cuando el emisor no debe conocer al receptor.

### Entidades
- Extienden `EntidadBase` (id UUIDv7, version, auditoría).
- Constructor protegido sin argumentos para JPA + constructor de negocio.
- Sin setters públicos genéricos: métodos con intención (`asignarRol`, `cancelar(motivo)`).
- Colecciones expuestas como copias inmutables.

### Persistencia
- `spring.jpa.open-in-view=false`: cargar lo necesario en el servicio (`@EntityGraph` o consultas con `join fetch`).
- `@Transactional(readOnly = true)` en lecturas.
- Reportes con SQL nativo o vistas, no con JPA.

### API REST
- Rutas bajo `/api/<recurso>` en plural (`/api/sucursales`).
- DTOs como `record` (nunca exponer entidades).
- Validación con `jakarta.validation` (`@Valid`, `@NotBlank`).
- Seguridad por permiso: `@PreAuthorize("hasAuthority('PERMISO')")`.
- Dinero como `BigDecimal` serializado como **string con 2 decimales** (`@JsonFormat(shape = STRING)`), ver D-22.
  En el frontend se trata como string y solo se convierte a número para mostrarlo (`lib/formato.ts`).
- Errores con `ResponseStatusException(status, "mensaje para el usuario")`: salen como ProblemDetail con el
  mensaje en `detail`, y `api()` del frontend lo pone en `error.message`.

### Pruebas
- Integración con `@SpringBootTest` + `@Import(TestcontainersConfiguration.class)` (Postgres 17 real).
- `@ActiveProfiles("dev")` cuando se necesite el admin inicial.
- Nombres de prueba descriptivos en español (`passwordIncorrectoDa401YQuedaEnBitacora`).

### Configuración
- `application.yml` (base), `application-dev.yml`, `application-prod.yml`.
- Todo lo sensible por variable de entorno (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `COOKIE_SECURE`,
  `ADMIN_USERNAME`, `ADMIN_PASSWORD`). **Nunca secretos en el repo.**

## Frontend

```
frontend/src/
├─ api/client.ts           fetch + CSRF; luego cliente generado desde OpenAPI
├─ auth/sesion.ts          hooks de sesión (useSesion, useLogin, useLogout), permisos
├─ components/             componentes compartidos (Encabezado, RequiereSesion)
├─ pages/                  una carpeta/archivo por pantalla
├─ App.tsx                 rutas
└─ main.tsx                providers (QueryClient, Router)
```
- Componentes funcionales en TypeScript estricto, `PascalCase.tsx`.
- Datos del servidor **solo** con TanStack Query (nada de `useEffect` + `fetch`).
- Permisos con `tienePermiso(sesion, 'X')`; rutas protegidas con `<RequiereSesion permiso="X" />`.
- Estilos con clases de Tailwind; color de marca provisional: naranja (`orange-600`).
- Lint: `npm run lint` (oxlint) debe pasar.

## Migraciones SQL

- `V{n}__{tema}.sql`, una por cambio lógico, nunca editar una ya en `main`.
- Palabras clave en MAYÚSCULAS, nombres en minúsculas `snake_case`.
- Datos semilla con IDs fijos cuando el código o las pruebas dependan de ellos.
- Ver reglas completas en [04 Modelo de datos](04-modelo-de-datos.md).
