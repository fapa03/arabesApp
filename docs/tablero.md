---
kanban-plugin: board
---

## Por hacer

- [ ] **S1** V7: proveedores por producto
- [ ] **S1** Importador de Odoo (`migracion/`): corrida de prueba con reporte, luego carga local
- [ ] **S1** Imágenes de producto
- [ ] **S1** TanStack Table en el catálogo
- [ ] **S0** Login con PIN en terminales compartidas
- [ ] **S0** 2FA (TOTP) para Admin y Gerente
- [ ] **S0** Sesiones persistentes (Spring Session JDBC)
- [ ] **S0** Cliente TypeScript generado desde OpenAPI
- [ ] **S0** shadcn/ui como base de componentes

## Esperando a alguien

- [ ] **Antonio** Proteger `main` en GitHub (PR obligatorio + CI verde) y activar borrado automático de ramas
- [ ] **Antonio** Invitar a Jesús como colaborador; activar Dependabot y Secret scanning
- [ ] **Antonio** Prototipo en Figma (mostrador, pantalla del cliente, caja) validado con vendedores (bloquea S3)
- [ ] **Cliente** Confirmar con su contador la política de precio al facturar
- [ ] **Cliente** Validar con su contador las claves SAT de unidad antes de timbrar
- [ ] **Cliente** Si una venta es de mayoreo y con factura, ¿el sobreprecio también aplica? (bloquea S3)
- [ ] **Cliente** ¿Cómo deciden hoy el mayoreo? (se dejó configurable por producto)
- [ ] **Antonio** Volver a exportar productos de Odoo (mismos campos) a una carpeta fuera del repo, para el importador
- [ ] **Cobalion** Cuenta en Facturapi (sandbox) y cuenta AWS + AWS Activate

## Hecho

- [x] S0 base: backend modular, login, permisos, auditoría, CI
- [x] S1 catálogo básico: productos, búsqueda difusa, admin y consulta de precios (PR #3)
- [x] Primer export de productos de Odoo analizado
- [x] `docs/` como bóveda de Obsidian, inbox y ADRs en archivo
- [x] ADR-028 aceptada (Facturado = etiqueta +%, mayoreo por producto)
- [x] **S1** V5: códigos con tipo, unidades Par/Bolsa/Hora/Servicio, presentaciones
- [x] **S1** V6: mayoreo por producto (cantidad mínima) + etiquetas con regla +% al facturar

%% kanban:settings
```
{"kanban-plugin":"board","list-collapse":[false,false,false]}
```
%%
