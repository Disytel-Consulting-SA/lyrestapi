# Documentación de lyrestapi

| Documento | Para qué |
|---|---|
| [`compatibilidad-core.md`](compatibilidad-core.md) | Qué versión del core de Libertya necesita cada versión de lyrestapi, y la bitácora de incompatibilidades. **Leer antes de armar un jar para desplegar.** |
| [`PENDIENTES.md`](PENDIENTES.md) | Bugs conocidos y trabajo diferido |

## `referencia/` — cómo usar y extender la API

| Documento | Para quién |
|---|---|
| [`autenticacion-api.md`](referencia/autenticacion-api.md) | Integradores y Dynamic UI: autenticación tradicional, compañías, organizaciones y perfiles |
| [`Libertya REST API - Manual para desarrolladores.md`](referencia/Libertya%20REST%20API%20-%20Manual%20para%20desarrolladores.md) | Quien agrega endpoints: estructura del proyecto, codegen, build, releases por versión de core, Docker |
| [`asientos-manuales-api.md`](referencia/asientos-manuales-api.md) | Integradores que cargan asientos contables (`/v1.0/journals`) |
| [`endpoint-generico-api.md`](referencia/endpoint-generico-api.md) | Integradores que operan tablas sin endpoint propio (`/v1.0/generic/{table}`) |
| [`productpos-api.md`](referencia/productpos-api.md) | Integradores que relacionan artículos con proveedores (`/v1.0/productpos`), requisito de los remitos de compra |
| [`liquidaciones-tarjetas-api.md`](referencia/liquidaciones-tarjetas-api.md) | Integradores que materializan conciliaciones de cobros con tarjeta: liquidaciones, cupones, lotes y conceptos (`/v1.0/creditcardsettlements` y relacionados) |
| [`estado-de-cuenta-api.md`](referencia/estado-de-cuenta-api.md) | Integradores que necesitan la cuenta corriente de una entidad comercial con el saldo de cada comprobante y cuota (`/v1.0/bpartners/{id}/accountstatement`) |
| [`ventas-api.md`](referencia/ventas-api.md) | Integradores que registran ventas ya emitidas en otro sistema, con su número y CAE: pedido, factura y remito en una transacción (`/v1.0/sales`) |
| [`invoice-print.md`](referencia/invoice-print.md) | Impresión de facturas en PDF y cómo regenerar `libs/JasperReports-ngroovy.jar` |

## `planes/` — diseño, decisiones y evidencia

| Documento | Estado |
|---|---|
| [`plan-asientos-manuales.md`](planes/plan-asientos-manuales.md) | Implementado (2026-08). Quedan las fases 3 y 4 |
| [`plan-endpoint-generico.md`](planes/plan-endpoint-generico.md) | Implementado (2026-09). La §2 tiene decisiones tomadas a propósito |
| [`plan-liquidaciones-tarjetas.md`](planes/plan-liquidaciones-tarjetas.md) | Implementado (2026-08/09); pasado a `main` en 2026-11 sin lo propio de la instalación que lo pidió |
| [`plan-estado-de-cuenta.md`](planes/plan-estado-de-cuenta.md) | Implementado (2026-11). §11 registra qué cambió respecto del plan; quedan verificaciones en una base productiva (§8) |
| [`plan-ventas.md`](planes/plan-ventas.md) | Implementado (2026-12, rama `ventas`). Por qué no sigue el patrón de los otros documentos (§3) y la evidencia del core (§5) |
| [`poc-oprc.md`](planes/poc-oprc.md) | PoC optativa de los modelos de órdenes de pago y recibos de cliente; pendiente de validación |

Las guías de `referencia/` están escritas para que las lea un integrador (persona o agente de IA) sin conocer
el código; los `planes/` explican el porqué y no hace falta leerlos para usar la API.
