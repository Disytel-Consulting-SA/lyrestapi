# Plan: registrar ventas ya emitidas en otro sistema (`POST /v1.0/sales`)

> Estado al 2026-12-15: **implementado** en la rama `ventas` (`a093d5a`, `e3d9a78` y los cambios de §8). Probado con
> tests contra una base local y en una instalación con core público (§8). Guía de uso:
> [`ventas-api.md`](../referencia/ventas-api.md). Este documento explica por qué está hecho así y qué evidencia del
> core lo sostiene, para quien tenga que mantenerlo. No hace falta leerlo para usar el endpoint.

## 1. Para qué

Un sistema externo (un punto de venta, una tienda online) ya facturó la venta: la factura tiene número y CAE, y la
mercadería se entregó. Libertya tiene que quedar con lo mismo que deja una venta de su propio TPV, sin los cobros:

- un pedido completado;
- la factura completada, con **el número y el CAE recibidos** y con **los importes autorizados al centavo**;
- el remito completado, que baja el stock.

Todo lo contable sale de Libertya (libro IVA, cuenta corriente, stock), así que la factura tiene que dar exactamente
lo que autorizó AFIP.

**Por qué no alcanza con `POST /orders` + `/invoices` + `/inouts`:** recalculan el IVA y las percepciones con las
reglas de Libertya, y los centavos pueden no coincidir. Además, cada `POST` es su propia transacción y ninguno recibe
una clave externa, así que un reintento duplica.

## 2. Decisiones

| # | Decisión | Por qué |
|---|---|---|
| D1 | **Pedido + factura + remito, sin cobros ni imputación.** La factura queda con saldo en la cuenta del cliente | Es lo mínimo para que Libertya tenga la factura y el stock. Los cobros son otra etapa: obligan a decidir quién abre y cierra la caja diaria |
| D2 | **Importes sin recalcular: modo TPV del core.** El request trae el IVA por alícuota y las percepciones (`taxes`), que se escriben en `C_InvoiceTax` | Libertya redondea por alícuota y por documento; el sistema emisor puede redondear distinto. Es lo que hace el TPV de escritorio |
| D3 | **El request se controla al centavo antes de crear nada**, y la factura completada se vuelve a controlar (`verifyInvoice`) | En modo TPV Libertya copia sin recalcular: un error del emisor quedaría contabilizado tal cual |
| D4 | **Solo tipos de factura Fiscal (`SF`) sin controlador fiscal**, y además `setIgnoreCAEGeneration` y `setIgnoreFiscalPrint` | Con un tipo electrónico Libertya pediría otro CAE; con uno de impresora fiscal, imprimiría. Es la protección contra facturar dos veces |
| D5 | **Idempotencia por tipo de factura + número**, con lock sobre la fila de `C_DocType`. La marca `externalsource:externalid` va en `Description` | Es la clave que Libertya ya trata como única. No hay índice único sobre el número, y `POReference` (20 caracteres) no alcanza para un UUID |
| D6 | **Un reintento con otros datos responde `409`**, no `created: false` (2026-12-15) | Si el emisor manda otros importes para el mismo comprobante, algo está mal de su lado y tiene que verlo |
| D7 | **Caja diaria: una caja fija en borrador por TPV, que nunca se abre.** La factura la conserva con `setIgnorePOSJournalAssigned` | No requiere cambios en el core. La alternativa, un flag en `MInvoice` para ignorar la caja, es desarrollo en el core y obligaría a exigir esa versión |
| D8 | **Un `C_POS` para las ventas de la API**, del que salen la lista de precios, el tipo de pedido y el vendedor. El almacén viene en el request | La configuración fiscal (tipos de documento) la hace una persona, una vez. El endpoint la controla y frena la venta con `409 Configuracion: …` |
| D9 | **Provincia del cliente controlada antes de crear nada** (2026-12-15) | El remito la exige; sin el control, la venta falla recién al final con un mensaje que no dice de qué cliente |
| D10 | **Respuesta siempre `200`**, con `created` | La API nunca responde `201` (`AbstractController`) |

## 3. Por qué no sigue el patrón de los otros documentos

El manual para desarrolladores describe el patrón repository + service + controller para hacer CRUD sobre una tabla.
`/sales` es un caso de uso, no una entidad, y se aparta del patrón a propósito:

- **No usa `AbstractRepository`.** Crea los documentos con las clases del core (`MOrder`, `MInvoice`, `MInOut`),
  porque necesita activar opciones de instancia que no son columnas: modo TPV, `setSkipManualGeneralDiscount`,
  `setIgnoreCAEGeneration`, `setIgnoreFiscalPrint` y `setIgnorePOSJournalAssigned`. El mapeo genérico de JSON a
  columnas no puede activarlas.
- **`SaleService` no extiende `AbstractService`.** `create()` devuelve un solo id, y acá hacen falta tres más
  `created`. El lock y la búsqueda de la venta existente tienen que correr en la misma transacción, antes de crear. Y
  `AbstractService` solo atrapa `Exception`: ante un `Error` (`NoSuchMethodError`, `NoClassDefFoundError`),
  `Trx.close()` commitea lo que haya, como pasó con un remito que quedó a medias con el stock movido. `SaleService`
  hace rollback ante cualquier `Throwable` y cierra con `close(false)`.
- **Solo hay `POST`.** Los documentos creados se consultan y procesan con `/orders`, `/invoices` y `/inouts`.

Sí sigue el manual en todo lo demás: yaml de paths y schema a mano (el "caso especial" del manual, como
`allocation_new.yaml`), stubs generados por swagger-codegen, controller que extiende `AbstractController`, y tests
que extienden `CommonIntegrationTests`.

**Consecuencia:** lo que se agregue a `AbstractRepository` o `AbstractService` no le llega solo. La pertenencia de
cada id a la compañía y la organización del token se controla a mano, con `ClientOrgAuth`.

## 4. El flujo

Todo dentro de una `Trx` (`SaleService.register`):

1. **`validateKey`:** lo mínimo para el lock. Marca, tipo de factura de la compañía y `documentno` con el formato
   letra + punto de venta (4) + número (8).
2. **`lockDocType`** (`SELECT … FOR UPDATE` sobre `C_DocType`, con la conexión de la transacción) y
   **`findExisting`**. Si la factura existe con la misma marca, **`checkSameSale`** compara cliente, totales, cada
   impuesto y CAE: si coinciden devuelve los ids con `created: false`; si no, `409`. No corre `validate`: la
   configuración puede haber cambiado desde la venta original sin que eso invalide un reintento.
3. **`validate`**, sin escribir nada: almacén (define la organización), TPV, fecha, cliente, dirección y provincia
   (`validateRegion`), tipo de factura (`validateInvoice`), líneas y precio unitario (`unitPrice`), descuentos,
   impuestos, montos (`validateAmounts`), reparto del descuento de cabecera (`allocateDocumentDiscount`), cargo de
   descuento y caja diaria (`resolvePOSJournal`).
4. **`createOrder`, `createInvoice`** (con `createDocumentDiscounts` y `verifyInvoice`) y **`createShipment`**.
5. Commit. Ante cualquier `Throwable`, rollback.

## 5. Evidencia del core público

Lo que sostiene cada pieza. Se cita por método y no por línea, porque las líneas cambian con cada versión.

| Qué | Dónde | Qué hace el endpoint |
|---|---|---|
| Modo TPV en la factura | `MInvoice.calculateTaxTotal` y `MInvoiceLine.updateHeaderTax` no calculan nada | Escribe `C_InvoiceTax` desde `taxes` y saca los totales con `MInvoice.calculateTotalAmounts` |
| Modo TPV en el pedido | En el core público, `MOrder.calculateTaxTotal` recalcula aunque esté en modo TPV, salvo con `setSkipManualGeneralDiscount` | Activa los dos flags en el pedido y en sus líneas |
| Neto de línea | `MInvoiceLine.setLineNetAmt` lo recalcula como `PriceActual` (4 decimales) × cantidad, con `HALF_DOWN` | `unitPrice` rechaza un neto que ningún precio de 4 decimales reproduce |
| Número manual | Con `NumeroComprobante` en 0, `beforeSave` toma el número de la secuencia del tipo y pisa el recibido | Carga letra, punto de venta y número explícitos. Al completar, el core lleva la secuencia al número + 1 |
| Números repetidos | `isRepeatInvoice` es un `SELECT` en `prepareIt`, y no hay índice único sobre el número | Lock sobre `C_DocType` antes de buscar |
| Remito sin stock | El completado compara disponible contra reservado, y el propio pedido reservó | `DeliveryRule='F'` en el pedido |
| Caja diaria | `MPOSJournal.isActivated()` y `getCurrent()` leen `Env.getCtx()`, el contexto global, y no el del request | Lee `AD_ClientInfo` por SQL y asigna la caja en borrador con `setIgnorePOSJournalAssigned` |
| Sin cobros | Con `PaymentRule=B` y `CreateCashLine=N` no exige libro de caja ni crea la línea de caja. En modo TPV no fija `InitialCurrentAccountAmt` | Fija `InitialCurrentAccountAmt` = total |
| Provincia | `MInOut.beforeSave` exige `C_Region_ID` si el país tiene provincias (`50b5d124`, desde `v26.09`) | `validateRegion`, con la misma condición |
| Rollback completo | Los números de documento (`MSequence.getDocumentNo`) y la secuencia de la factura (`setFiscalDocTypeNextNroComprobante`) se escriben con la transacción del documento | Si algo falla no queda nada, ni números salteados. Solo se consumen los ids internos |

Las diferencias con un core de otra rama, y qué hacer al actualizar el core, están en
[`compatibilidad-core.md`](../compatibilidad-core.md) §6.10.

## 6. Mantenimiento

- **El riesgo principal es el core.** El endpoint reproduce lo que hace el TPV con métodos internos del core. Si una
  versión nueva cambia cómo se calculan o completan pedidos y facturas, `verifyInvoice` lo convierte en un `409` con
  rollback: no deja facturas mal, pero la venta deja de funcionar. Por eso, al cambiar el core, hay que correr los
  tests de ventas (`compatibilidad-core.md` §5, paso 1b).
- **Tests:**
  - `SaleServiceAmountsTests`, sin base: el reparto en centavos, el precio unitario, el control de montos y el reparto
    de los descuentos con varias alícuotas, dos descuentos y percepciones. Es la parte más delicada.
  - `SaleIntegrationTests`, contra `libertya_rel_22ar_for_api_25`: elige los datos por SQL, cambia
    `AD_ClientInfo.POSJournalApplication` en un test y lo restaura, y crea y borra una dirección sin provincia.
- **Cache de direcciones:** el remito lee la dirección del cliente con `MLocation.get`, que tiene un cache de 30
  minutos en la JVM de la API. Si se corrige la provincia en el ERP, el remito puede seguir viendo la dirección vieja
  hasta media hora. El control previo lee de la base, así que en ese caso la venta falla en el remito, con el mensaje
  del core, y se deshace. Deducido del código, sin probar.
- **Core de otra rama:** no soportado (`compatibilidad-core.md` §6.10).

## 7. Fuera de alcance

- Cobros e imputación, notas de crédito, anulaciones, otras monedas y entregas parciales.
- Un flag en el core para que la factura ignore la caja diaria (alternativa de D7).
- Una columna de id externo con índice único, en lugar de la marca en `Description`: es un cambio de diccionario en
  el core.
- Correr con un core de otra rama. Qué falla y qué haría falta para adaptarlo: `compatibilidad-core.md` §6.10, "Si se
  encara para un core de otra rama".

## 8. Historial

- **2026-12-14:** implementación (`a093d5a`) y nota en `docs/PENDIENTES.md` P8 (`e3d9a78`). Tests de integración OK.
- **2026-12-14, prueba en una instalación con core público:** venta nueva, reintento, número usado por otra venta y
  tipos electrónicos o de impresora fiscal rechazados, todo como se esperaba. El primer intento falló en el remito
  porque el cliente no tenía provincia, y no quedó nada creado: fue una prueba real del rollback. El 2026-12-15 se
  verificó en el ERP que la factura aparece en el libro IVA con los importes enviados.
- **2026-12-15**, por lo que encontró esa prueba:
  - un reintento con otros datos responde `409` (D6);
  - el control de provincia (D9) y `Configuracion:` en el cliente sin direcciones;
  - los tests sin base y `compatibilidad-core.md` §6.10.

## 9. De dónde salió

Lo pidió la integración de un sistema de punto de venta que factura con AFIP por su cuenta. El análisis original,
con las alternativas descartadas (cobros, caja diaria operada, flag en el core), está en el repo del integrador:
`integrador/docs/analisis/ventas-posweb-lyrestapi.md`.
