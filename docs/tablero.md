---
kanban-plugin: board
---

## Por hacer

- [ ] **S1** Cargar el catálogo de Odoo en la base local, con el reporte ya revisado
- [ ] **S1** Imágenes de producto
- [ ] **S1** TanStack Table en el catálogo
- [ ] **S3** Registro básico de clientes (datos fiscales y contacto): el roadmap no le asigna sprint; debe estar listo para el POS si se confirma la casilla de exentos
- [ ] **S3** Casilla "No aplicar sobreprecio al facturar" por cliente, auditada (solo si el cliente confirma que hay excepciones)
- [ ] **S0** Login con PIN en terminales compartidas
- [ ] **S0** 2FA (TOTP) para Admin y Gerente
- [ ] **S0** Sesiones persistentes (Spring Session JDBC)
- [ ] **S0** Cliente TypeScript generado desde OpenAPI
- [ ] **S0** shadcn/ui como base de componentes

## Esperando a alguien

- [ ] **Antonio** Proteger `main` en GitHub (PR obligatorio + CI verde) y activar borrado automático de ramas
- [ ] **Antonio** Invitar a Jesús como colaborador; activar Dependabot y Secret scanning
- [ ] **Antonio** Prototipo en Figma (mostrador, pantalla del cliente, caja) validado con vendedores (bloquea S3)
- [ ] **Cliente** Confirmar con su contador la política de precio al facturar: ¿sobreprecio, o precio de lista con descuento sin factura? (antes de S3)
- [ ] **Cliente** Validar con su contador las claves SAT de unidad antes de timbrar
- [ ] **Cliente** Si una venta es de mayoreo y con factura, ¿el sobreprecio también aplica? ¿Hay clientes a los que nunca se les sube? Propuesta (D-32): sí aplica, sobre el precio de mayoreo (bloquea S3)
- [ ] **Cliente** ¿Cómo deciden hoy el mayoreo? (se dejó configurable por producto)
- [ ] **Antonio** Revisar el reporte de la simulación (`productos.csv`): inactivos, duplicados y proveedores repetidos
- [ ] **Cliente** El sobreprecio al facturar medido en Odoo es 16 % (el IVA): ¿es así para todo o solo para los materiales? Revisarlo con su contador
- [ ] **Cobalion** Cuenta en Facturapi (sandbox) y cuenta AWS + AWS Activate

## Hecho

- [x] S0 base: backend modular, login, permisos, auditoría, CI
- [x] S1 catálogo básico: productos, búsqueda difusa, admin y consulta de precios (PR #3)
- [x] Primer export de productos de Odoo analizado
- [x] `docs/` como bóveda de Obsidian, inbox y ADRs en archivo
- [x] ADR-028 aceptada (Facturado = etiqueta +%, mayoreo por producto)
- [x] **S1** V5: códigos con tipo, unidades Par/Bolsa/Hora/Servicio, presentaciones
- [x] **S1** V6: mayoreo por producto (cantidad mínima) + etiquetas con regla +% al facturar (PR #7)
- [x] **S1** V7: proveedores por producto (código, unidad de compra y último costo) (PR #8)
- [x] **S1** Importador de Odoo con simulación y reporte

%% kanban:settings
```
{"kanban-plugin":"board","list-collapse":[false,false,false]}
```
%%
