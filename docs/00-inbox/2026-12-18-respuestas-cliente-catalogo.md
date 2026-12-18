# Respuestas del cliente · catálogo (18 dic 2026)

> Procesada 2026-12-18 → [ADR-028](../decisiones/ADR-028-modelo-productos-inventario-precios.md),
> [05 Módulos · Catálogo](../05-modulos-funcionales.md), [08 Migración](../08-migracion-odoo.md),
> [Tablero](../tablero.md).

**¿Qué es la referencia interna `P727 / 46050 / CAB-8N`?**
> Es una manera de referenciar al producto. Algunos artículos traen eso en la etiqueta y en base a esa clave lo buscan
> en el sistema. O si pones el nombre te aparece la referencia interna.

**¿Los productos "FACTURADO" se siguen vendiendo así?**
> Primero se le pregunta al cliente si va a facturar, porque hay algunos productos que se les sube el precio; entonces
> seleccionan el producto que trae la etiqueta "FACTURADO" y ese ya está configurado con el precio. Si es una venta
> normal (que no ocupa facturar) seleccionan el que no trae etiqueta.
>
> Antonio: aquí podemos aplicar una feature para que esto sea más sistemático.

**Campo "Grupo familia" de Odoo**
> Se exportó y viene vacío en todos los productos: no está configurado. No sirve para agrupar variantes.

**Sobre la estructura de productos**
> Antonio está de acuerdo con la propuesta de importación (precio × 1.16, no importar productos basura, SKU nuevos,
> categoría del tercer nivel, inactivos los no vendibles, reporte de duplicados, unidades nuevas) y con un modelo
> estándar adaptado, no una copia de Odoo ni de Shopify.
