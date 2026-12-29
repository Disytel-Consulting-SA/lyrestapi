# PoC de los modelos de órdenes de pago y recibos de cliente

## Alcance

Primer paso de Libertya Dynamic UI para formularios especiales. Se prueba la
reutilización headless de `VOrdenPagoModel` y `VOrdenCobroModel` desde LY REST API.
No se modifica CORE, no se modifica el frontend y no se agregan endpoints ni
se modifica el contrato existente de `/v1.0/allocations`.

Se utiliza el OXP.jar instalado en `$OXP_HOME/lib`, al igual que el resto de la API.
El análisis de código se realizó contra CORE dev `722b14de483a1731e77cf33360d33e2361e27cc1`.
La PoC todavía requiere compilación y validación contra esa versión o una compatible;
no se eleva el requisito de CORE para los endpoints productivos.

## Cómo ejecutar

Usar una base **de pruebas**, inicializada y compatible con CORE, y configurar
la conexión y `TOKEN_SECRET` del backend de la manera habitual. Se requieren:

- Un JWT contextual vigente (obtenido mediante el flujo existente de /token y
  /token/context), firmado con la misma clave que utiliza el backend del test,
  con compañía, organización concreta (>0) y perfil autorizado.
- Una entidad comercial proveedora y una cliente con comprobantes pendientes
  en esa organización, en moneda de la compañía y condición de pago por defecto
  del modelo (cuenta corriente). El perfil debe poder leer la entidad y los
  comprobantes.
- Las dependencias de CORE normales del backend en `OXP_HOME`.

Desde el repositorio de la API (bash):

```bash
export OPRC_POC=true
export OPRC_POC_SUPPLIER_ID=ID_PROVEEDOR
export OPRC_POC_CUSTOMER_ID=ID_CLIENTE
read -rs -p 'JWT contextual: ' OPRC_POC_TOKEN; echo
export OPRC_POC_TOKEN

./gradlew test --tests 'org.libertya.api.OprcModelIntegrationTests'

unset OPRC_POC_TOKEN OPRC_POC
```

Sustituir los identificadores simbólicos por los reales. El token puede incluir
o no el prefijo Bearer. No guardarlo en el repositorio ni compartirlo en logs.
Para ejecutar sólo una variante, indicar el método en `--tests`:
`ordenPagoRecuperaYSeleccionaComprobantePendiente` o
`reciboClienteRecuperaYSeleccionaComprobantePendiente`.
La clase se omite en ejecuciones habituales mientras OPRC_POC no sea true.

## Qué valida

- JWT real mediante JWTUtils, rol seleccionado y contexto CORE por request
  mediante ScopedCoreContext, restaurado al terminar.
- Instanciación de ambos modelos y moneda propia de la compañía.
- Recuperación de facturas/cuotas mediante actualizarFacturas, con organización,
  fecha actual y condición de pago del modelo. El test valida compañía,
  organización, entidad comercial y controles de lectura de ClientOrgAuth
  antes de presentar los resultados de cada fila.
- Selección y deselección de una fila en moneda de la compañía mediante
  updatePayInvoice. Se comprueba el total calculado por el modelo y se registra
  el saldo restante para comparar con Swing.
- Ausencia de transacción de emisión y de un ID de asignación creado por el modelo.

Los detalles se encuentran en el informe de Gradle
`build/reports/tests/test/index.html` (salida estándar de cada test).
Comparar con Swing, con la misma entidad, organización, fecha, condición
de pago y fila seleccionada: documentos, cuotas, moneda, saldo e importe
seleccionado. Si CORE devuelve una grilla vacía, revisar también su log:
actualizarFacturas captura internamente errores de consulta.

## Exclusiones

No se llama a doPreProcesar, doPostProcesar, getDocumentNo, generateLines o
mostrarInforme. No hay creación de comprobantes ni reserva de numeración
en el código de esta prueba. No se prueba todavía la segunda pestaña ni la
emisión definitiva. La prueba se limita a datos existentes y no constituye
una garantía transaccional de la futura emisión ni de equivalencia con Swing.

El futuro adaptador deberá aplicar permisos de AD_Form, restricciones de
registro y controles específicos de cada vista, además de tratar las
retenciones, descuentos, secuencias y transacciones. Se definirá su contrato
después de validar esta prueba.

## Primera entrega funcional (frontend)

La prueba automatizada permanece opcional. Se incorpora el contrato aditivo `/v1.0/forms/options` (descubrimiento general de formularios), `/v1.0/oprc/forms/{formId}/partners` (búsqueda) y `/v1.0/oprc/forms/{formId}/preview` (consulta y selección). El endpoint de descubrimiento no filtra por clase de formulario; el frontend selecciona los componentes implementados según `classname` y notifica al usuario cuando no existe implementación. Los endpoints OP/RC reutilizan la misma autorización y rechazan las clases ajenas a OP/RC. No se modifica `/v1.0/menu/options` ni `/v1.0/allocations`. Se verifica el árbol de menú y AD_Form_Access; cada preview usa el contexto del token y un modelo efímero, sin emitir documentos ni reservar numeración. Se requiere una organización concreta. En esta etapa se utiliza la condición de pago predeterminada de CORE y pago normal; anticipos, otras condiciones, cambio de organización, tasa propia, medios de pago y retenciones quedan pendientes. Verificar OP/RC con Swing, selección completa y parcial, deselección, vencimientos y cierre/cambio de perfil. Si CORE devuelve identificadores de comprobante/cuota repetidos, la operación falla explícitamente para no aplicar importes a una fila ambigua.

## Ampliación de la primera pestaña

`GET /v1.0/oprc/forms/{formId}/options` descubre las organizaciones autorizadas, los tipos de documento según `getDocumentTypeSqlValidation()` y condiciones de pago según `getPaymentRulesList()`. El preview acepta opcionalmente organización, tipo, descripción, condición, fecha de corte, anticipos y edición de importes en moneda compañía. La organización se aplica en un alcance local de CORE, sin modificar el token. Los callers anteriores conservan los valores por defecto. No se solicita numeración. La fecha de corte independiente está disponible en OP; RC conserva el comportamiento de CORE (fecha de operación). Los descuentos, importes a fecha de factura y totales proceden de las filas del modelo; casuísticas de agrupación en RC y tasa propia quedan para validación específica. Emisión y medios de pago siguen pendientes.

La búsqueda de entidades comerciales admite `page` (por defecto 1; 50 filas ordenadas por nombre e ID). Las opciones de tipo de documento exponen `next_document_no` como vista previa de la secuencia, a partir de sus valores persistidos, sin reserva ni incremento; el número definitivo se asignará al emitir a través de CORE. No se utiliza `nextDocumentNo()` ni `MSequence.getDocumentNo()` en GET.


## Segunda pestaña: efectivo y transferencia (simulación)

El mismo POST preview acepta opcionalmente `payment_media` (lista completa, no incremental).
Sin dicha propiedad, no cambia el comportamiento ni la estructura de respuesta anterior.
Una lista vacía recupera las cajas abiertas a fecha de operación y cuentas bancarias disponibles;
se acota a moneda de compañía, organización seleccionada (o registros compartidos autorizados),
permisos de tabla y registro. Para RC se reutiliza además `getPaymentMediums` y el esquema de
descuento actual. Cada solicitud reconstruye la selección y aplica los medios mediante
`addMedioPago`; los importes, descuentos y saldo se obtienen de CORE. No se crea ninguna
asignación ni se ejecuta el procesamiento/emisión de documentos. Retenciones, árbol de
imputación, otros medios, monedas extranjeras y validación definitiva quedan pendientes.
Validación funcional: OP y RC, agregar efectivo parcial, transferencia por saldo restante,
quitar un medio, exceder el importe y volver a la selección; modificar deuda o cabecera
reinicia la simulación. Verificar opciones de caja a fecha, cuenta y medio de cobro con Swing.


## Ampliación: configuración de medios, créditos y anticipos

`payment_options.available_types` enumera los tipos implementados permitidos para el
contexto. Para RC se intersectan con los medios configurados por CORE en
C_POSPaymentMedium (excluye TPV exclusivo, vigencia a fecha actual, moneda, organización,
perfil y compañía); para OP se considera la restricción de tipo del perfil cuando existe.
En ambas operaciones se excluyen crédito y anticipo al generar un nuevo adelanto.
Se mantienen las claves originales de efectivo y transferencia y se agregan las opciones
de fuentes y medios de cobro para credit y advance. En estos tipos se usa source_id;
advance exige source_kind (payment para C_Payment, cash para C_CashLine).
La consulta se limita a la entidad, organización seleccionada, moneda compañía y
permisos de lectura, y aplica las validaciones SQL del modelo de CORE. Se utilizan
MedioPagoCredito.validate y addPagoAdelantado, que devuelven medios en memoria; la
simulación no reserva saldos ni emite documentos. El frontend resuelve editores
registrados por tipo y permite modificar un medio sin quitarlo hasta que el nuevo
preview sea aceptado. La validación de descuentos específicos y retenciones, límites
de emisión, monedas extranjeras y concurrencia definitiva pertenece a etapas posteriores.

Pruebas: RC con configuración exclusivamente TPV/exclusivamente RC/Ambos, tipos sin
configuración, OP sin dependencia de la tabla, aplicar NC y pago/caja anticipados por
importe parcial, exceso y duplicados, descartar edición, edición aceptada, eliminar,
cambio de entidad/organización/condición, adelanto nuevo sin crédito ni anticipo.


## Cheques

Se agregan los tipos check (OP/RC) y third_party_check (sólo OP).
En OP se recuperan chequeras mediante getChequeChequeraSqlValidation, respetando
asignación de usuario, cuenta, perfil, organización y moneda. Se valida el rango
y los días mínimos de la preferencia OP_MinCheckDays. CurrentNext es sólo una
referencia; la simulación avanza un contador local por chequera, sin guardar ni
reservar números. Los talones manuales alfanuméricos conservan el criterio de CORE.
En RC se recuperan cuentas de cheques en cartera y medios de cobro tipo cheque,
incluyendo banco obligatorio, normalizado o fijo y días máximos; se usa
VOrdenCobroModel.addCheck para incorporar el medio y validar el vencimiento.
Para OP con cheque de tercero se aplica la condición de CORE sobre cartera y
estado del pago, restricciones de registro y moneda, y se exige el importe completo
(como el campo de sólo lectura de Swing). addChequeTercero incorpora el medio una
sola vez; se impide reutilizar el mismo C_Payment como cheque y anticipo.
No se ejecuta actualizarChequera, ni se emite ni se cambia el estado de un cheque.
La cartera se filtra localmente en el frontend; una búsqueda paginada de carteras
muy grandes y validación final transaccional se pueden abordar después.


## Pendiente de refinamiento posterior al circuito completo OP/RC

- [x] Incorporar Zoom (navegación a la ventana de mantenimiento de la referencia)
  en los campos de los formularios especiales, comenzando por Chequera
  (C_BankAccountDoc). Facilitar la consulta/creación de la referencia desde la
  propia OP/RC, evitando abrir manualmente otra ventana y manteniendo el borrador
  de la operación. Revisar la reutilización del mecanismo de Zoom existente del
  frontend dinámico, respetar permisos y contexto y actualizar las opciones al
  regresar. Generalizar a cuentas bancarias, entidades comerciales y demás
  referencias donde corresponda. Se posterga hasta validar la funcionalidad
  general y la emisión definitiva de OP/RC (prueba funcional de cheques OK,
  23/12/2026).


## Tarjetas de crédito (RC)

Se incorpora `card` únicamente en RC, con medio de cobro C_POSPaymentMedium vigente,
entidad financiera y planes devueltos por VOrdenCobroModel.getPlans (vigencia de CORE),
filtrados por compañía, organización y permisos de registro. Banco fijo del medio
si existe o selección de la referencia de bancos de CORE. El número de cuotas
proviene de CuotasPago; el importe por cuota se deriva en el modelo y no se acepta
como entrada. Se invoca addCreditCard una sola vez, con el descuento del plan si
CORE lo admite en el contexto. El editor permite cupón, lote y últimos cuatro
dígitos opcionales; no se procesa la tarjeta ni se captura el número completo.
El importe del cupón se ingresa manualmente si existe un esquema de descuento,
pendiente de incorporar sugerencia de saldo ajustado a cada medio por CORE.
Sin emisión ni persistencia. Validar RC con medio y plan vigentes, banco fijo y
variable, cuotas, agregar/editar/eliminar, descuento/recargo y ausencia de tarjeta en OP.
La emisión futura debe verificar cómo se representa el identificador parcial de tarjeta.


## Campaña y proyecto (OP/RC)

En la etapa de medios se ofrecen las dimensiones activas MC/PJ del esquema contable
principal de la compañía, como en Swing/ZK. Son opcionales y comunes a la operación;
los selectores se bloquean mientras existan medios y se habilitan al quitar el último.
Se reutiliza OptionField, con opciones de la compañía/organización seleccionada y
compartidas según permisos de tabla, organización y registro. Se admiten los campos
opcionales campaign_id y project_id en preview junto con payment_media; el servidor
revalida las opciones y configura las dimensiones del modelo y de los medios nuevos
(efectivo, transferencia, crédito, cheque y tarjeta, como en Swing). No cambia las
dimensiones de los anticipos o cheques de terceros preexistentes. La emisión futura
reutilizará estos valores al reconstruir el modelo; todavía no persiste imputaciones.
Los listados se devuelven junto con las opciones de medios; búsqueda paginada queda
como refinamiento si el volumen de proyectos o campañas lo requiere.
Validación integral pendiente: esquema con ambas, una o ninguna dimensión; permisos,
cambio de organización, valores omitidos, IDs ajenos/inactivos, bloqueo tras agregar
un medio y desbloqueo tras quitar el último, y posterior imputación al emitir.


## Multimoneda, etapa 1: tasa del comprobante y diferencia de cambio

CORE determina la moneda de la tasa de cabecera (primera factura extranjera de la
grilla) y propone la tasa vigente a la fecha de la operación en actualizarFacturas.
La tasa manual opcional viaja como document_exchange_rate {currency_id, rate}; se
valida que corresponda a la moneda determinada por CORE y sea positiva. Omitirla
restablece la propuesta del día. La selección conserva el importe original ingresado
o el de moneda compañía según company_currency, usando updatePayInvoice y los
métodos actualizarPagar... existentes; no convierte importes el frontend. El campo
se edita en selección, sin medios cargados, y se conserva durante las simulaciones.
Se informa la falta de conversión de CORE mediante getErrorConversionMoneda.
En selecciones relevantes se consulta calculateExchangeDifferencePurchases (OP)
o calculateExchangeDifference (RC), sólo para información; no se suma la diferencia
al total ni se ejecutan procesos de emisión. Se actualizan las filas con los montos
finales del modelo después de simular medios. Los límites, confirmación y generación
de documentos/asientos se tratarán al implementar emisión. La tasa independiente de
los medios de pago, cuentas y fuentes en distintas monedas y la valoración histórica
de anticipos quedan para la próxima etapa; los medios siguen en moneda compañía.
Pruebas integrales: factura extranjera con tasa del día, manual y sin tasa; cancelar
total/parcial en ambas columnas, cambiar tasa y volver al valor del día, documentos
con distintas monedas, diferencia de cambio de compras y ventas, omitir campos nuevos.


## Multimoneda, etapa 2: moneda y tasa de medios de pago

Se conserva payment_options para la moneda del editor (por defecto compañía) y se
agregan payment_currencies, payment_options_by_currency y payment_details. El
request puede indicar payment_currency_id para cambiar de moneda del editor sin
eliminar los medios cargados. Cada medio puede indicar currency_id (por defecto
compañía) y su amount es en esa moneda. Se consultan sólo los catálogos de la moneda
del editor y de los medios usados; los filtros de CORE para cajas, cuentas, cheques,
notas de crédito y anticipos se parametrizan con esa moneda. En RC se usan los
C_POSPaymentMedium autorizados de esa moneda. Las tasas del día proceden de
getTasaDelDia y las monedas de getCurrencySqlValidation.
Efectivo y transferencia (OP/RC) y cheque emitido (OP) admiten exchange_rate manual;
se asigna a MedioPago.exchangeRate antes de agregarlo al modelo. Para cheques
recibidos, tarjetas, NC y cheques de terceros se usa conversión de CORE a la fecha
de operación, sin modificar el medio después de agregarlo. Los anticipos bancarios
usan addPagoAdelantado, que recupera su tasa histórica; se rechaza si no existe.
Los anticipos de caja quedan limitados a la moneda compañía: su validación CORE
utiliza disponible convertido a moneda compañía, no importe original. Los totales
siguen en moneda compañía y los equivalentes de cada medio salen de getImporte().
No se calcula importe sugerido con JavaScript en moneda extranjera; Usar saldo sigue
disponible en moneda compañía; falta adaptar la sugerencia a la tasa del medio y
los descuentos usando CORE. El contrato anterior no requiere parámetros nuevos.
Validaciones integrales: monedas mixtas, tasa del día/manual/ausente, cuenta y medio
RC de moneda incompatible, crédito y cheque en moneda original, anticipos con tasa
histórica distinta a la del comprobante, selección/edición/eliminación intercalada,
regresión de todos los medios en moneda compañía. Todavía sin emisión.


## Retenciones, descuentos y recargos: simulación

En OP normal se utiliza GeneratorRetenciones de CORE con la selección efectiva y
la condición/fecha de pago, incluyendo el neto de NC calculado por el modelo.
El resultado se agrega a m_retenciones para que getSaldoMediosPago determine el
saldo. No se calculan en OP adelantada. Las retenciones automáticas se muestran
como renglones informativos no editables (automatic_withholdings). No se reserva
numeración ni se invoca save del generador. La emisión deberá calcular nuevamente
las retenciones dentro de la transacción definitiva.

En RC se agrega el tipo withholding (C_POSPaymentMedium.TENDERTYPE_Retencion)
con medio configurado por CORE, esquema sufrido autorizado, nro. de certificado,
fecha e importe. Se limita a moneda de compañía, dado que addRetencion no recibe
moneda ni tasa. El adaptador privado ReceiptPreviewModel inicializa la factura
global y el generador en memoria mediante los métodos protegidos que utiliza
CORE en doPreProcesar, evitando la numeración y persistencia. Invoca addRetencion
para ingresar los certificados; no los convierte en MedioPago artificialmente.
Se conserva el orden de payment_details respecto del request; payment_total
excluye retenciones, withholding_total las totaliza por separado y payment_balance
incluye su efecto. Se reevalúan registros y permisos en cada request.

En RC se inicializa el modelo interno de descuentos antes de cargar medios,
se selecciona el esquema aplicable de cada medio o plan de tarjeta con los
métodos de CORE y se informa descuentos/recargos, además del cargo de organización
por mora incluido en total. No se emiten NC/ND relacionadas ni se calcula una
percepción fiscal extra ad hoc; su tratamiento definitivo queda para emisión.
Los endpoints históricos no cambian. El preview sigue siendo sin escritura.

Pruebas integrales pendientes: OP sin/con esquema, retención por línea, NC parcial,
OP adelantada; RC configuración de retención habilitada/ausente, certificado
repetido, esquema ajeno/inactivo, alta/edición/baja, combinación con otros medios,
medio con descuento de EC/medio de pago/plan de tarjeta, recargos, vencimiento,
moneda extranjera, regresión de medios ya existentes y ausencia de escrituras.

Salvaguarda transitoria: si cambia la prioridad de un descuento general después
de más de cinco certificados ingresados, el preview solicita registrar primero los
medios con descuento. CORE recorre recursivamente updateDiscounts/removeRetencion
al cambiar esa prioridad; se evita una carga desproporcionada sin tocar CORE. No
limita el número de certificados cuando no se cambia dicha prioridad.


## Emisión inicial de OP y RC

POST /v1.0/oprc/forms/{formId}/issue utiliza el mismo cuerpo de preview más
expected_document_no, expected_fingerprint y confirm_partial. El preview devuelve
issuance con elegibilidad, causa de bloqueo y, cuando corresponde, número no
reservado y huella de los importes/selecciones/medios y contexto. Se revalida con un
modelo nuevo antes de reservar numeración. El servidor no confía en los importes
calculados por la interfaz; compara una huella de los datos reconstruidos.

Un lock transaccional consultivo de PostgreSQL serializa las emisiones de la misma
compañía por REST incluso entre nodos; no mantiene bloqueadas filas de negocio en
una conexión diferente de la transacción de CORE. No coordina las operaciones
realizadas por Swing u otros sistemas que no participen de ese lock. CORE conserva
sus controles de secuencia, disponibilidad e integridad. Se exige una secuencia
positiva, automática, sin reutilización; no se emite con un número diferente al
confirmado. CORE reserva el número separadamente de la transacción de emisión,
por lo cual pueden existir saltos ante concurrencia o falla, igual que Swing.
Esto actúa como barrera de reintentos del mismo número, no como registro durable
independiente de solicitudes idempotentes ni garantía global de exactly-once.

La segunda reconstrucción usa doPreProcesar para inicializar el generador privado
original de CORE y cargar la selección. El adaptador RC no lo sustituye en esta
fase. Luego se reproducen los medios y se comparan nuevamente los importes. Se
aplica validación de pago bloqueado, autorización adicional de OP, perfil y monto
máximo, confirmación de parcial, permisos de escritura de imputaciones y tablas
de medios nuevos. doPostProcesar mantiene la transacción de CORE: genera y completa
los documentos, procesa retenciones y descuentos y confirma/revierte. En caso
excepcional se revierte cualquier transacción que quede abierta antes de dispose.
Se confirma el ID y estado de la imputación una vez completada. No se invoca
mostrarInforme ni se agrega impresión Swing desde REST.

Alcance inicial: operaciones normales con comprobantes y medios en moneda de
compañía, efectivo y transferencia, retenciones automáticas OP o sufridas RC,
descuentos/recargos RC. Se exige saldo cero; tolerancias/ajuste automático, cheques,
tarjetas, aplicación y emisión de anticipos, NC como medio y decisiones de diferencia
de cambio quedan limitados a preview hasta implementar sus validaciones específicas.
No se elude una autorización adicional de OP: se informa que se use el cliente
Libertya. La emisión fiscal y otros componentes externos requieren validación de
integración específica. No se modifican CORE ni endpoints anteriores.

UI: diálogo de confirmación, bloqueo durante la solicitud, resultado con número e
ID de imputación, nueva operación sólo después de éxito; ante una respuesta
incierta se indica verificar el número en Libertya y no se ofrece reintentar. Un
rechazo explícito exige recalcular el preview. Pruebas pendientes: OP/RC normal y
parcial, efectivo/transferencia/combinación, retenciones/descuentos, número ocupado,
perfil sin escritura o con límite, socio bloqueado, autorización por créditos,
comprobante pagado durante la simulación, rollback y recuperación de respuesta,
doble clic y dos instancias, regresión de preview y endpoints históricos.


## Ampliación de emisión

Se elimina la restricción inicial a operaciones normales en moneda de compañía y
a efectivo/transferencia. Se habilita la emisión normal y adelantada utilizando
los medios implementados en preview (incluidos cheques, tarjeta, aplicación de
crédito y anticipos según el circuito). Se mantienen las validaciones de CORE,
del catálogo y del perfil. La autorización adicional OP continúa requiriendo el
cliente Libertya; no se aprueba implícitamente. La numeración requiere secuencia
automática. La aplicación de anticipos en efectivo conserva las restricciones de
moneda del adaptador existente.

La decisión de diferencia de cambio se devuelve en exchange_options y viaja
como exchange_resolution (importe, emitir, incluir, tipo de documento RC). Si
cambia el importe se exige reconfirmar. Se conserva el cálculo y generación
de CORE. La advertencia de cheques electrónicos y la diferencia de saldo
admitida requieren confirmación en issue. El ajuste automático RC sólo se admite
si el perfil puede escribir pagos y acceder a la cuenta configurada. No se alteran
los endpoints anteriores ni CORE.

Validación funcional pendiente en base de pruebas: todas las combinaciones
de medios, OP/RC adelantados y su aplicación posterior, monedas y tipos de cambio,
diferencias con/sin emisión/inclusión, retenciones y descuentos, tolerancias,
ajustes automáticos, secuencias y concurrencia, rollback, permisos y efectos
contables. Verificar especialmente documentos fiscales generados por CORE e
integraciones externas. El zoom de campos queda para después de la funcionalidad general.


## Impresión posterior a la emisión

GET /v1.0/oprc/forms/{formId}/documents/{allocationId}/print devuelve un PDF
binario, independientemente de la emisión. Utiliza el Value del proceso que
resuelve Swing (Orden de Pago / CustomerReceipt) y el launcher configurado en
AD_Process, con los parámetros C_AllocationHdr_ID y PrintRetentions.
El proceso determina los reportes/subreportes Jasper, preferencias y datos
del comprobante; la REST API no redefine sus plantillas ni sus importes.
Se verifica acceso al formulario, la imputación completa/cerrada, su tipo
(OP/OPA o RC/RCA), compañía, organización, restricciones de registro y proceso.
El contexto efectivo corresponde a la organización de la imputación.
Un informe ajeno o ambiguo no se ejecuta. Se requiere configuración Jasper
compatible con los launchers estándar (o sus subclases); los procesos nativos
o alternativos no se reinterpretan automáticamente.

El frontend conserva la confirmación de emisión aun si falla la impresión.
Permite visualizar, abrir e imprimir desde el visor PDF o descargar, incluyendo
certificados de retención opcionales en OP. Reintentar PDF nunca repite issue.
No se invoca printCustomDocuments: la impresión de comprobantes fiscales
adicionales generados durante RC se tratará por separado.

Pruebas funcionales pendientes: OP/RC normales y anticipados, retención en OP,
organización distinta de la activa, perfil sin acceso a registro/proceso,
ID de otra compañía/circuito, configuración Jasper ausente, reintento de PDF sin
nuevas imputaciones y contraste visual con Swing.


## Autorización adicional de órdenes de pago

Se reproduce VOrdenPago.validateDebitNote: OP normal, organización con
autorizaciones activas y cantidad de anticipos/créditos pendientes superior
a la cantidad aplicada, según buscarPagos y getAmountAdvancedPayment de CORE.
El preview devuelve issuance.authorization (modo, motivo y cantidades); no
valida credenciales ni escribe auditorías. El requerimiento forma parte de
la huella confirmada. RC y OP adelantada no requieren esta autorización.

El contrato issue admite authorization.username/password (write-only). La
compañía determina usuario/clave o clave única según MClientInfo. El
autorizante no sustituye al usuario ni al perfil que emite: se mantiene
el contexto y todas las validaciones de la operación. Se usa el UID de
UserAuthConstants.ADVANCED_OP_RC_UID, UserAuthorizationOperation y
AUserAuthModel de CORE, sin ejecutar el proceso de autorización como
proceso genérico. No se aplica el permiso de supervisor TPV.

Debido a que MUser.get(nombre, clave) concatena SQL, se resuelve la identidad
con PreparedStatement, restringida a la compañía, activa y no ambigua;
sólo el servidor entrega ese ID verificado a UserAuthData. Adicionalmente
se exige proceso activo y acceso en un perfil activo de la compañía y
organización, porque PO.hasAccessToComponent no falla cerrado ante errores
SQL. CORE aplica el vencimiento de contraseña y construye la auditoría.
No se incluyen credenciales en logs, huella, respuesta, almacenamiento
del frontend ni tokens. El endpoint debe utilizarse por HTTPS.

La primera reconstrucción comprueba la autorización antes de reservar
numeración; la segunda verifica nuevamente y registra la concesión en
C_User_Authorization con el importe y número previsto antes de emitir.
Esta auditoría registra una autorización concedida, no certifica que la
emisión terminó; puede quedar si CORE rechaza después de concederla.
Por seguridad no se reutiliza un token o autorización general. Límite
local de cinco fallos por operador/compañía por minuto; en despliegues
multinodo complementar con limitación compartida en el proxy.

Validación funcional pendiente: ambas modalidades de credencial, proceso
ausente/inactivo, clave incorrecta/vencida, perfil sin permiso, usuario de
otra compañía/organización, cambios de pendientes entre confirmaciones,
auditoría, ausencia de consumo de secuencia ante rechazo inicial,
emisión normal sin solicitud, y regresión OP/RC.


### Zoom en referencias de formularios especiales

- GET /v1.0/tables/{tableName}/zoom resuelve el destino mediante AD_Table y AD_Tab, aplicando el perfil contextual. Si no tiene ventana configurada, solo se utiliza un destino alternativo si es inequívoco y accesible.
- Con un identificador positivo reutiliza la validación contextual de Zoom; con cero abre la raíz de mantenimiento en modo navegación. El parámetro opcional browse del Zoom de ventanas permite revalidar ese destino sin alterar el antiguo contrato de alta.
- OP/RC permite abrir las referencias y actualizar los catálogos de medios de pago mediante la misma simulación, conservando los medios ya incorporados. Los IDs de ventanas no se configuran en el frontend.
- Validaciones funcionales pendientes: chequera vacía y seleccionada, regreso y actualización de catálogo, permisos de perfil, Zoom de ventanas dinámicas y conservación de borrador.


## Sugerencia de importe pendiente (Usar saldo)

Se amplía el POST preview con el objeto opcional suggest_payment. Se reconstruye
la operación con los medios ya aceptados (en edición se excluye el medio que se
está editando), y se devuelve payment_suggestion en la moneda del medio, sin
agregarlo y sin confirmación de emisión. Issue rechaza el parámetro. No se cambia
el preview habitual ni se consume numeración.

Para RC se reutilizan las prioridades y el cálculo de CORE de descuentos/recargos
según el medio configurado o el plan de tarjeta (getToPayAmount, updateGeneralDiscount
y setAssumeGeneralDiscountAdded). En los demás casos se utiliza getSaldoMediosPago.
La conversión usa la tasa de compañía por unidad de moneda del medio, manual
cuando corresponda, del día o histórica del anticipo (getTasaAnticipo); el redondeo
usa la precisión de la moneda. Se limita al saldo disponible de NC o anticipo.
La propuesta no garantiza saldo cero ante redondeos, cambios de configuración o
diferencias de cambio; el preview normal valida el importe al agregar o guardar.
Retenciones sufridas y cheques de terceros mantienen su importe de certificado
o documento, no se sugieren a partir del saldo.

Validaciones funcionales: saldo completo y parcial en moneda compañía; moneda
extranjera con tasa manual, del día y faltante; anticipo con tasa histórica y
disponible inferior; NC parcial; RC con medio y plan con descuento, recargo o sin
esquema y distintas prioridades de descuento; edición de medio ya aplicado
(incluido uno con descuento), retenciones y diferencia de cambio; solicitud de
sugerencia sin modificar los medios, sin emitir, sin crear asignaciones ni
consumir número; rechazo al usar suggest_payment en issue y regresión del contrato.


## Impresión de comprobantes adicionales de RC

El adaptador RC registra las facturas de descuento/recargo creadas por el método
protegido createCreditDebitInvoice de CORE. Tras confirmar la imputación vuelve
a leer las facturas emitidas y verifica acceso y vínculo en C_AllocationLine
(C_Invoice_ID o C_Invoice_Credit_ID). Issue devuelve adicionalmente
additional_documents (invoice_id, document_no, kind, printable) para RC; un error de
lectura se informa mediante additional_documents_warning sin negar el éxito de
la emisión. No se buscan documentos por fechas o numeración ni se modifica CORE.

GET /v1.0/oprc/forms/{formId}/documents/{allocationId}/invoices/{invoiceId}/print
permite imprimir una factura de venta vinculada a un RC autorizado (el frontend
sólo ofrece las generadas por el circuito de descuento/recargo). Se revalidan el
perfil, compañía, organizaciones, estado, acceso a ambos registros y proceso.
Como en Swing se prefiere AD_Process_ID del tipo de documento; cuando no está
configurado se resuelve el Value Factura (Impresion). Se admite LaunchInvoice y
sus subclases Jasper; los procesos alternativos no compatibles no se ejecutan.
La impresión fiscal por controlador se excluye, como en printCustomDocuments;
los comprobantes correspondientes se identifican sin ofrecer PDF. No se cambia
el endpoint histórico de facturas/base64 ni el contrato de impresión OP/RC.
El PDF se genera bajo la organización de la factura, sin repetir issue.
La diferencia de cambio por otros mecanismos de CORE no forma parte de la lista
de descuentos/recargos de printCustomDocuments.

Pruebas pendientes: RC sin descuentos, con NC, con ND, ambos, parcial, adelanto;
tipo con proceso propio y fallback, tipo fiscal, configuración Jasper incompatible,
perfil sin acceso a factura/proceso, factura de otra imputación/compañía, OP,
fallo de PDF y reintento sin nuevas imputaciones; comparar PDF y documentos con
Swing. Los tests de controlador cubren respuesta PDF, 403 y 409 sin emitir.


## Agrupación de comprobantes en RC

El request opcional grouping ({mode: default|amount|all, amount}) habilita la
selección global únicamente para RC normal de una entidad con IsGroupInvoices.
No se mezcla con una selección individual no vacía. La carga inicial (default)
de un cliente no agrupado conserva la consulta normal. Omitir grouping mantiene
el comportamiento y la huella de los consumidores anteriores. Al habilitarlo no
se filtra por fecha de corte: CORE requiere todos los comprobantes pendientes.
Se validan todas las filas, incluso las no seleccionadas, antes de distribuir.

Se reutilizan getDefaultGroupingValue, updateGroupingAmtInvoices y
updatePayAllInvoices(true,false) de VOrdenCobroModel/VOrdenPagoModel. CORE decide
el orden por vencimiento, el mes de corte del valor sugerido, los descuentos de
vencimientos, el cargo organizacional y las conversiones. No se prorratea en
JavaScript. El empate de fechas sigue el orden devuelto por CORE; la huella
comprueba las filas efectivas antes de emitir. El importe solicitado no se
transforma en anticipo si excede la deuda: el total efectivo lo determina CORE.
Default con error de conversión en la carga inicial devuelve la tasa y un aviso
con selección vacía, para permitir corregir la tasa antes de avanzar; en medios
o emisión cualquier error de conversión rechaza la operación.

En UI se propone Monto de agrupación al seleccionar el cliente, se bloquea la
edición de filas y se ocultan los filtros de vencimiento. El importe sugerido se
conserva como importe explícito para medios, sugerencias y emisión; al desmarcar
Cobrar todo se vuelve a la propuesta de CORE (en vez de mantener el último
importe completo). El importe global es en moneda de compañía y el cargo
organizacional se informa por separado. Si se modifica la cabecera o se
actualizan comprobantes se vuelve a la propuesta inicial.

Validación funcional pendiente: cliente agrupado/no agrupado, vencimientos
anteriores al mes actual, del mes actual y futuros, cuotas, monto cero, parcial,
mayor a deuda, cobrar todo, desmarcar, con/sin cargo organizacional, descuento
de vencimientos, monedas y tasa manual/ausente, cambio de cliente/fecha/regla/
organización, medios y emisión mediante la huella confirmada; verificar que OP
y los clientes RC no agrupados mantienen su comportamiento anterior.

Prueba opcional de integración sin emisión: configurar además
OPRC_POC_GROUPED_CUSTOMER_ID y OPRC_POC_RECEIPT_FORM_ID (cliente agrupado,
formulario RC autorizado), y opcionalmente OPRC_POC_GROUPING_AMOUNT (100 por
defecto). Ejecutar el método reciboAgrupadoReutilizaSeleccionDeCore de
OprcModelIntegrationTests, con los parámetros JWT y OPRC_POC de la PoC.
Contrasta los tres modos y verifica el rechazo de selección individual mixta.
Usar datos estables, sin vencimientos empatados en el límite del importe parcial.


## Cierre de cobertura: punto de venta de RC

Swing y ZK utilizan getPOS/setPOS de VOrdenCobroModel al cambiar organización.
Se devuelve receipt_pos (number, automatic) sólo si LOCALE_AR_ACTIVE. El valor
automático proviene de updateOrg/getPOSNumber de CORE (caja diaria o configuración
de TPV). Si falta, el operador puede ingresar un entero positivo mediante el
campo opcional receipt_pos del request. Se rechaza la sustitución del valor
automático y el uso en OP o sin locale fiscal. El valor efectivo se incorpora
a la huella en RC fiscal, por lo que un preview anterior al despliegue debe
recalcularse antes de emitir.

La UI conserva el valor manual en previews de selección, medios, sugerencia y
emisión, y lo vuelve a solicitar al reiniciar la consulta de cabecera. En la
primera pestaña puede modificarse (al recalcular se reinician los medios).
No se asigna POS a mano a una factura ni se consume numeración en preview.
CORE sigue resolviendo el tipo de documento, letra y punto de venta de las
NC/ND. Para selección manual, se valida adicionalmente el tipo de documento
que CORE resuelve durante la emisión contra la compañía, vigencia y permisos
del perfil. Una configuración inexistente puede fallar en esa etapa, como en
CORE; el preview no genera facturas ficticias ni presupone qué tipo de documento
usarán descuentos/recargos. No se incorpora soporte para controladores fiscales
en navegador.

## Revisión final y plan de validación

Ver [matriz de pruebas OP/RC](pruebas-oprc.md) para familias revisadas, criterios
de equivalencia, diferencias intencionales y casos funcionales/de regresión.
La revisión estática y las compilaciones confirmadas no sustituyen la ejecución
en una base de pruebas ni certifican integraciones fiscales/externas.
