# Ventas ya emitidas — guía de uso de `POST /v1.0/sales`

**Para quién es este documento:** para alguien —persona o agente de IA— que tiene que **registrar en Libertya ventas
de mostrador que ya se emitieron en otro sistema** (un punto de venta, una tienda online): la factura ya tiene número y
CAE, y la mercadería ya se entregó. No explica cómo está implementado; para eso está el javadoc de `SaleService`.

**Qué resuelve:** en una sola llamada y en una sola transacción, Libertya queda con lo mismo que deja una venta de su
propio TPV, sin los cobros:

- un **pedido** de venta completado;
- la **factura** completada, con **el número y el CAE recibidos**, sin pedir nada a AFIP y sin imprimir, y con los
  importes **autorizados**, sin recalcularlos;
- el **remito** completado, que **baja el stock** del almacén indicado, aunque quede negativo.

Si algo falla, no queda nada creado. Un reintento no duplica: devuelve los mismos documentos.

**Por qué no alcanza con `POST /orders` + `POST /invoices` + `POST /inouts`:**

- **Montos:** esos endpoints recalculan el IVA y las percepciones con las reglas de Libertya, y los centavos pueden no
  coincidir con lo que autorizó AFIP. Este endpoint carga los impuestos tal como vienen.
- **Atomicidad:** cada `POST` es su propia transacción. Si falla el tercero, quedan los dos primeros.
- **Reintentos:** ninguno de esos endpoints recibe una clave externa, así que un reintento duplica.

---

## 1. Lo mínimo para que funcione

```bash
# 1) Token (las credenciales van como HEADERS, no como body). La respuesta ya empieza con "Bearer "
TOKEN=$(curl -s -X POST "$BASE/token" \
  -H "username: <usuario>" -H "password: <clave>" \
  -H "clientid: <id_compañía>" -H "orgid: <id_organización>")

# 2) La venta
curl -s -X POST "$BASE/v1.0/sales" -H "Authorization: $TOKEN" -H "Content-Type: application/json" -d @venta.json
```

`venta.json`: una factura B de 2 artículos con un descuento de cabecera.

```json
{
  "externalsource": "mi-pos",
  "externalid": "3f2a9c4e-0b1d-4e7a-9c55-2f8d1a6b7e10",
  "c_pos_id": 1010296,
  "m_warehouse_id": 1010048,
  "dateinvoiced": "2026-12-11 15:42:10",
  "c_bpartner_id": 1016757,
  "invoice": {
    "c_doctype_id": 1010940,
    "documentno": "B000900000042",
    "cae": "76123456789012",
    "vtocae": "2026-12-21",
    "netamount": 289.99,
    "taxamount": 60.90,
    "perceptionamount": 0,
    "grandtotal": 350.89
  },
  "lines": [
    { "m_product_id": 1015000, "qty": 2, "priceactual": 100.00, "linediscountamt": 0, "linenetamt": 200.00 },
    { "m_product_id": 1015001, "qty": 3, "priceactual": 33.33, "linediscountamt": 0, "linenetamt": 99.99 }
  ],
  "headerdiscounts": [ { "kind": "customer", "amount": 10.00 } ],
  "taxes": [ { "c_tax_id": 1010085, "taxbaseamt": 289.99, "taxamt": 60.90 } ]
}
```

Respuesta (`200`):

```json
{ "created": true, "c_order_id": 1014600, "c_invoice_id": 1032001, "m_inout_id": 1021005 }
```

La respuesta trae además las mismas claves en camelCase (`corderId`, `cinvoiceId`, `minoutId`): es un efecto de los DTO
generados que afecta a toda la API (`docs/PENDIENTES.md` P7). Leer las de guion bajo.

---

## 2. Qué tiene que existir en Libertya

La configuración se hace una vez, a mano. El endpoint la controla y, si falta algo, responde `409` con un mensaje que
empieza con `Configuracion:` y dice qué falta.

| Qué | Cómo tiene que estar |
|---|---|
| **Un TPV (`C_POS`)** para las ventas registradas por la API (`c_pos_id`). No lo usa ningún cajero | Lista de precios **sin impuesto incluido**. Tipo de pedido de venta **estándar** (subtipo `SO`) y ese tipo con su **tipo de remito**. Vendedor. Del TPV no se usa el almacén |
| **Un tipo de factura Fiscal (`SF`) por letra y punto de venta** del sistema que emite (`invoice.c_doctype_id`) | Factura de venta (clave `CI…` o, si es MiPyME, `CIMP…`), subtipo Fiscal, **ni electrónico ni de impresora fiscal**, sin controlador fiscal. Su secuencia tiene la letra y el punto de venta (ej. prefijo `B0009`), y el endpoint los compara con el `documentno` |
| **Nadie más factura con esos tipos** | Ni el TPV de escritorio ni a mano. Si Libertya emite un número, choca con el siguiente que llegue (`409`) |
| **El almacén** de cada caja del sistema emisor (`m_warehouse_id`) | Activo y con organización. Los tres documentos van en la organización del almacén |
| **El cliente** (`c_bpartner_id`) | Activo y con una dirección activa: la de `c_bpartner_location_id` o, si no viene, la primera de facturación. Si el país de esa dirección tiene provincias (Argentina las tiene), la dirección tiene que tener la **provincia elegida** (`C_Region_ID`): el texto libre `RegionName` no alcanza, porque el remito la exige |
| **El cargo de descuento de documento** (`M_DiscountConfig.DocumentDiscountCharge_ID`) | Solo si llegan ventas con descuentos de cabecera |
| **Una caja diaria en borrador del TPV** | Solo si la compañía usa caja diaria para ventas (`AD_ClientInfo.IsPOSJournalActive='Y'` y aplicación "Ventas" o "Ambos"). **Exactamente una**, guardada en borrador. **Nunca se abre ni se cierra**: es donde quedan las facturas de la API. Puede ser de otra organización que la de las facturas |

Con la caja diaria activa y sin esa caja, toda venta responde `409`. Sin caja diaria activa, las facturas no llevan
caja.

---

## 3. Los campos

Todos son obligatorios salvo los que dicen *opcional*. Un faltante responde `409` con el nombre del campo.

| Campo | Qué es |
|---|---|
| `externalsource`, `externalid` | Sistema de origen e id de la venta allí. Juntos (`externalsource:externalid`, hasta 255 caracteres) son la **marca** de la venta: va en la descripción de los tres documentos |
| `c_pos_id` | TPV del que salen la lista de precios, el tipo de pedido (y con él, el de remito) y el vendedor |
| `m_warehouse_id` | Almacén del que sale la mercadería |
| `dateinvoiced` | Fecha y hora de la venta, sin zona: `yyyy-MM-dd HH:mm:ss` (o `yyyy-MM-dd`). Es la fecha de los tres documentos y su fecha contable |
| `c_bpartner_id` | Cliente |
| `c_bpartner_location_id` | *Opcional.* Dirección; si no viene, la primera de facturación activa del cliente |
| `invoice.c_doctype_id` | Tipo de la factura (sección 2) |
| `invoice.documentno` | Letra + punto de venta (4 dígitos) + número (8 dígitos): `B000900000042`. Queda tal cual en la factura |
| `invoice.cae`, `invoice.vtocae` | *Opcionales.* CAE y su vencimiento (`yyyy-MM-dd`). Se guardan; no se pide nada a AFIP |
| `invoice.netamount`, `taxamount`, `perceptionamount`, `grandtotal` | Neto (después de los descuentos de cabecera), IVA, percepciones (`0` si no hay; opcional) y total **autorizados**. Hasta 2 decimales |
| `lines[].m_product_id` | Artículo. Activo y de venta. **El IVA de la línea sale del artículo** en Libertya, no del request |
| `lines[].qty` | Cantidad facturada y entregada |
| `lines[].priceactual` | Precio unitario neto de impuestos, antes del descuento de línea |
| `lines[].linediscountamt` | *Opcional.* Descuento de la línea |
| `lines[].linenetamt` | Neto de la línea: `qty × priceactual − linediscountamt` (al centavo) |
| `lines[].taxamt` | *Opcional e informativo.* No se usa: el IVA que vale es el de `taxes` |
| `headerdiscounts[].kind`, `amount` | *Opcional.* Descuentos de cabecera, netos. `kind`: `customer` (del cliente), `payment` (del medio de pago) u otro texto |
| `taxes[].c_tax_id`, `taxbaseamt`, `taxamt` | **IVA por alícuota y percepciones, tal como se autorizaron**. Un `c_tax_id` por fila |

---

## 4. Los montos: qué se controla antes de crear nada

Libertya **no recalcula** los impuestos de la factura: quedan los de `taxes`. Por eso el request tiene que cerrar, y
se controla **al centavo** antes de escribir nada:

1. Suma de `linenetamt` − suma de `headerdiscounts` = `netamount`.
2. Suma de las bases de IVA de `taxes` = `netamount`.
3. Suma del IVA de `taxes` = `taxamount`, y suma de las percepciones de `taxes` = `perceptionamount`.
4. `netamount + taxamount + perceptionamount = grandtotal`.
5. El IVA de cada artículo (el de Libertya) está en `taxes`, y cada IVA de `taxes` tiene al menos una línea.

Si no cierra, `409` con el detalle: `Los montos no cierran: … da 350.89 y invoice.grandtotal es 350.90`.

Detalles que conviene saber:

- **Percepciones:** se distinguen del IVA por el impuesto de Libertya (`C_Tax.IsPercepcion`). La categoría de cada
  percepción tiene que ser manual, y la del IVA, no.
- **Descuento de cabecera:** se reparte en las líneas, por alícuota. En cada alícuota, el descuento es la diferencia
  entre el neto de sus líneas y su base en `taxes`. Así la base de cada impuesto queda exactamente la autorizada. La
  factura lleva además el cargo de descuento con el total negativo, como las del TPV.
- **Precio unitario:** Libertya guarda los precios con 4 decimales y recalcula el neto de la línea como precio ×
  cantidad. El endpoint guarda `linenetamt / qty`. Si ese precio no reproduce el neto exacto (pasa con cantidades
  grandes y netos "raros"), responde `409` antes de crear nada.
- **Montos negativos** no se aceptan.

---

## 5. Qué crea

| Documento | Cómo queda |
|---|---|
| Pedido | Tipo del TPV, en el almacén y la organización del request, lista y vendedor del TPV. Entrega forzada (`DeliveryRule=F`), contado (`PaymentRule=B`). `POReference` = número de la factura. Completado, sin reservas pendientes |
| Factura | El número recibido con número manual, el CAE, contado sin línea de caja automática, y `InitialCurrentAccountAmt` = total. Líneas vinculadas a las del pedido. Completada. **Queda con saldo en la cuenta del cliente**: los cobros no son parte de este endpoint |
| Remito | Tipo de remito del tipo de pedido, del pedido completo, en el almacén del request y la ubicación que elige Libertya. Completado: baja el stock |

Además, la secuencia del tipo de factura pasa al número recibido + 1, como cuando se carga una factura con número manual.

---

## 6. Reintentos y números repetidos

La venta se identifica por **tipo de factura + número**, que Libertya ya trata como únicos:

| Situación | Respuesta |
|---|---|
| No existe una factura completada con ese tipo y número | Crea todo: `200`, `created: true` |
| Existe, su descripción tiene la misma marca `externalsource:externalid` y el request trae los mismos datos | Es un reintento: `200`, `created: false` y los mismos ids. No crea nada |
| Existe con la misma marca, pero el request trae otros datos | `409`: `Factura: el numero … ya esta registrado para la venta … (C_Invoice_ID=…) con otros datos: invoice.grandtotal 350.89 en Libertya y 350.90 en el request`. No crea ni modifica nada |
| Existe con otra marca | `409`: `Factura: el numero … ya lo usa otra venta (C_Invoice_ID=…)`. No crea nada |

**Qué se compara en un reintento:** el cliente, `netamount`, `taxamount`, `perceptionamount`, `grandtotal`, cada
fila de `taxes` (base e importe) y el CAE, si viene en el request y en la factura. Es lo que muestra el libro IVA. Si
el sistema emisor manda otros importes para un comprobante ya registrado, algo está mal de su lado, y el `409` es
para que lo vea: no se resuelve reintentando. Las líneas y la fecha no se comparan, porque los totales ya las
reflejan.

Un reintento **no** vuelve a controlar la configuración de la sección 2: si el TPV o la caja diaria cambiaron desde la
venta original, igual responde `created: false`.

Dos llamadas simultáneas con el mismo tipo de factura se ejecutan una detrás de otra (lock sobre el tipo de
documento), así que un reintento que llega mientras la primera todavía corre recibe `created: false`.

---

## 7. Errores

| Código | Cuándo |
|---|---|
| `200` | Venta creada o ya existente (`created`) |
| `409` | Request incompleto o que no cierra, configuración incompleta (`Configuracion: …`), número usado por otra venta, venta ya registrada que llega con otros datos (sección 6), o un error de Libertya al crear o completar un documento. El mensaje dice qué documento falló (`Pedido: …`, `Factura: …`, `Remito: …`). **No queda nada creado** |
| `401` | El token no tiene acceso a alguno de los registros (TPV, almacén, cliente, tipo de documento) |
| `500` | Error interno (por ejemplo, un core incompatible). También deshace todo |

Errores de Libertya frecuentes:

- `La letra de comprobante seleccionada no es correcta para la Entidad Comercial elegida`: la categoría de IVA del
  cliente no admite la letra del tipo de factura.
- Un error de CUIT: la categoría de IVA del cliente exige CUIT y el que tiene no es válido.
- Período cerrado para la fecha de la venta.

---

## 8. Cuidados

- **Tipo de documento:** solo se acepta Fiscal (`SF`). Con un tipo electrónico Libertya volvería a pedir CAE, y con
  uno de impresora fiscal imprimiría: es la protección contra facturar dos veces. No cambiar esos tipos a electrónicos
  después.
- **Stock negativo:** se permite. Excepción: los artículos con conjunto de atributos obligatorio fallan sin stock.
- **Fechas pasadas:** el período contable tiene que estar abierto (o dentro del control automático de períodos). Si
  la compañía controla cierres de almacén, Libertya mueve la fecha del remito al día de hoy.
- **Lo que no hace:** cobros e imputación, notas de crédito, anulaciones, otras monedas, entregas parciales.
