# 07 · Continuidad sin internet

## El problema

El flujo es **vendedor → caja** en máquinas distintas y todo vive en la nube. Si la tienda pierde internet, el
mostrador no le puede pasar la nota a la caja.

| Nivel | Qué es | Costo | Cubre | Cuándo |
|---|---|---|---|---|
| **1. Internet redundante** | Router *dual WAN* con falla automática a módem 4G/5G (ej. TP-Link ER605 + módem) | 2–4 mil MXN + plan de datos (lo paga el cliente) | La gran mayoría de las caídas, sin que nadie note nada | **Fase 1** (go-live) |
| **2. Modo contingencia** | El POS sigue vendiendo con el catálogo guardado localmente | ~45 h de desarrollo | Caídas totales (sin fibra y sin señal) | **Fase 1.1** (mayo 2027) |
| 3. Servidor local | Mini PC con réplica sincronizada | 6–10 mil MXN + mucha complejidad | Caídas largas y frecuentes | No por ahora |

## Cómo funciona el modo contingencia (Fase 1.1)

- **Siempre listo:** cada terminal guarda en IndexedDB (Dexie) el catálogo, precios, clientes con convenio y
  miniaturas; se refresca cada pocos minutos.
- **Mostrador sin red:** arma la nota normal; en lugar de "Enviar a caja" **muestra o imprime un QR** con
  SKU + cantidad.
- **Caja sin red:** escanea el QR, **recalcula precios con su propio catálogo** (nunca confía en el precio del QR),
  cobra e imprime con **folio de contingencia** (`M1-K1-000031`).
- **Pantalla del cliente:** sigue funcionando (BroadcastChannel dentro de la misma PC).
- **Al volver la red:** las ventas se suben en orden (idempotentes por UUID) y se descuenta inventario. Lo que no se
  pueda validar (ej. existencia negativa) se marca para revisión del gerente.
- **Fuera de contingencia:** crédito, facturación y cambios de precio.

**Requisitos de diseño que ya se cumplen desde hoy:** IDs UUIDv7 generables en el cliente, series de folio por
caja, ventas idempotentes.

## Plan manual (abril–mayo, solo con router 4G)

Si se caen la fibra **y** el 4G:
1. Avisar al WhatsApp de soporte (Cobalion confirma si es la tienda o el sistema).
2. Vender con **notas de papel con folio preimpreso** (serie `CONT-`): SKU, cantidad, precio y forma de pago.
   Solo efectivo y terminal bancaria (tiene su propio chip).
3. Al volver la red, la caja **captura las notas** con el folio de papel como referencia.
4. No se factura ni se vende a crédito durante la caída.

Se ensaya en la capacitación de salida a producción.

## Hoja para la caja (desde la Fase 1.1)

> *"Si aparece la barra roja de SIN CONEXIÓN: 1) sigan vendiendo, 2) los vendedores entregan el QR a la caja,
> 3) no apaguen las computadoras, 4) avisen al WhatsApp de soporte."*

Más un **simulacro** en la capacitación.

## Monitoreo relacionado

**Latido de terminales:** si la caja deja de reportar más de 10 minutos en horario de tienda, se genera una alerta
(casi siempre es el internet).
