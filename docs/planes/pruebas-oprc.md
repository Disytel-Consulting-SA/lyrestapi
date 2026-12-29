# OP/RC — revisión de cobertura y matriz de validación

## Estado y alcance

Revisión estática de VOrdenPago/VOrdenPagoModel y VOrdenCobro/VOrdenCobroModel
(CORE dev), WOrdenPago y WOrdenCobro (ZK), servicios/controladores OP/RC, contrato
OpenAPI y componentes de los formularios Dynamic UI (main). Bases revisadas:
CORE dev `d67c7e274f1baae6e03a7138341f86d3b3984b26`, REST main `abc8ec7407a64133459a021f204f3bf6d52e2b13`,
frontend main `67dc1efb2a0c3dd02935630a7b276beeb28b9361`, más el incremento de POS de esta entrega.
Se toma CORE como
fuente de verdad; no se exige identidad visual entre los clientes. El alcance
es el circuito normal y adelantado, selección, medios, emisión e impresión.

La compilación de los incrementos anteriores fue confirmada por el desarrollador.
El incremento de punto de venta y esta matriz requieren nueva compilación.
**Ningún escenario de esta matriz se considera aprobado hasta ejecutarlo**.
No equivale a certificación fiscal, contable ni de seguridad de producción.

### Equivalencia funcional revisada

| Familia | Referencia de CORE / vista | Implementación web y diferencia residual |
|---|---|---|
| Cabecera y deuda | actualizarFacturas, updateBPartner, updateOrg, updatePayInvoice, updatePayAllInvoices | Preview contextual, identificadores de factura/cuota, tipos y reglas CORE, selección total/parcial; no se reserva numeración en consulta. |
| RC agrupado | getDefaultGroupingValue, updateGroupingAmtInvoices, control GroupingAmt Swing/ZK | Agrupación opcional, importe global en moneda compañía, filas bloqueadas. Desmarcar Cobrar todo vuelve a propuesta inicial. |
| Cambio y cargos | getTasaDelDia, actualizarPagar*, calculateExchangeDifference*, updateOverdueInvoicesCharge | Tasas de documento y medio por separado, decisiones explícitas de diferencia, totales del modelo; verificar históricos y tolerancias. |
| Punto de venta RC | updateOrg/getPOSNumber, setPOS en Swing/ZK, setDocType | Auto de CORE o manual cuando falta, ligado a la confirmación; resolución y validación fiscal definitiva queda en CORE. |
| Medios OP/RC | addMedioPago, addCheck, addChequeTercero, addCreditCard, addPagoAdelantado | Catálogo por contexto/moneda, editores específicos, alta/edición/baja y cálculo de saldo en backend. |
| Retenciones/descuentos | GeneratorRetenciones, addRetencion, getToPayAmount, updateGeneralDiscount | Automáticas OP, sufridas RC, descuentos de medio/plan/cliente y cargos; verificar certificados, prioridades y documentos derivados. |
| Resumen de medios | getMediosPagoTreeModel, cmdEditMedioPago, cmdDeleteMedioPago | Tabla con importes, medios y retenciones, edición y eliminación; árbol y atajos de teclado no son requisitos de negocio. |
| Preprocesamiento y emisión | doPreProcesar, nonBlockingValidations, doPostProcesar, validateDebitNote | Confirmación explícita, revalidación, autorización adicional, transacción CORE; advertencia de parcial se confirma al emitir, no al cambiar de pestaña. |
| PDF | mostrarInforme, printCustomDocuments | PDF OP/RC y notas por descuento/recargo vinculadas al recibo; no repite issue, no controla impresora fiscal. |
| Zoom y catálogo | lookup y mantenimientos de Swing/ZK | Zoom contextual y actualización explícita de listas sin perder el borrador. |

### Diferencias y límites a aceptar o revisar

- Numeración normal automática solamente. No se habilita edición arbitraria de número,
  reutilización de documentos anulados ni numeración manual. La secuencia CORE puede
  registrar saltos ante rechazo o concurrencia; no se promete exactly-once global.
- El lector de código de barras de cheques de RC (29 dígitos) y atajos de teclado
  de Swing/ZK no tienen equivalente específico. Los campos de cheque se cargan
  manualmente; probar el mismo resultado de negocio. No se reproduce el árbol gráfico.
- El esquema de descuento de cliente no aparece como un campo de consulta equivalente
  al lookup de sólo lectura de Swing; se aplican las reglas de CORE y se muestra el
  total. Se puede añadir ese detalle informativo si lo requiere el funcional.
- En RC, anticipos de caja extranjeros están restringidos por la semántica de CORE;
  la sugestión de saldo no opera sobre cheques de terceros ni certificados.
- Se excluyen controladores fiscales, reportes no compatibles con los launchers
  Jasper admitidos y la interacción directa con impresoras/localidades. La generación
  fiscal y los servicios de terceros requieren una homologación específica. La lista
  adicional de RC corresponde a printCustomDocuments (descuentos/recargos), no a
  cualquier comprobante generado por mecanismos de diferencia de cambio.
- No se garantiza paginación del catálogo completo de cartera/campañas/proyectos;
  probar con volúmenes representativos. Se mantiene la salvaguarda documentada
  para cambios de prioridad de descuento tras más de cinco certificados en RC.
- El lock de emisión serializa consumidores REST de una misma compañía, no Swing
  u otros sistemas ajenos al lock; la concurrencia cruzada debe validarse.
- No se amplía la cobertura por cambios en CORE. Cualquier diferencia de cálculo,
  autorización o persistencia detectada se registra antes de corregir.

## Preparación

1. Utilizar exclusivamente una base de pruebas, idealmente dos clones idénticos
   (A para Swing/ZK, B para Dynamic UI). Restaurar los datos antes de cada
   comparación que emita documentos. Nunca emitir dos veces sobre una misma
   deuda para comparar clientes.
2. Registrar versión de CORE, commits de backend/frontend, compañía, organización,
   rol, usuario, fecha, moneda, condición, preferencias y configuración fiscal.
3. Preparar dos organizaciones, dos compañías de pruebas si es posible, clientes
   y proveedores normales/bloqueados, uno agrupado, documentos completos con
   saldo, cuotas, notas de crédito y anticipos parciales, moneda extranjera con
   tasa histórica y tasa del día distinta, caja abierta y cerrada, cuentas,
   chequeras, cheques de terceros, medios RC, tarjetas, esquemas de retención,
   descuentos/recargos, campaña/proyecto y perfiles con permisos diferentes.
4. Aislar servicios fiscales/bancarios externos mediante ambientes de homologación
   o configuración de prueba documentada. No enviar documentos reales, no usar
   credenciales reales de terceros y no alterar secuencias de producción.
5. Para cada fila, conservar entrada, resultado de preview, documento final,
   PDF cuando corresponda y evidencia de saldos/imputaciones/efectos contables.
   No guardar JWT ni contraseñas en capturas, logs o casos de prueba.

P0: bloqueante para puesta en uso. P1: cobertura funcional prioritaria.
P2: UX/regresión no bloqueante salvo pérdida de datos o permisos.
Todos los casos arrancan **pendientes**. Cuando una fila diga OP/RC, ejecutar
cada circuito aplicable por separado. En comparaciones Swing/ZK, respetar la
configuración y los valores del mismo escenario.

## A. Contexto, cabecera y selección

| ID | Pri. | Escenario / acción | Resultado esperado |
|---|---|---|---|
| A01 | P0 | Abrir OP y RC con perfil autorizado; cambiar rol, organización y compañía | Sólo formularios, tipos, entidades y referencias autorizados; contexto nuevo sin datos del anterior. |
| A02 | P0 | Invocar directamente un formId ajeno o no habilitado; token sin rol | Rechazo, sin datos ni escrituras. |
| A03 | P1 | Buscar por código/nombre, varias páginas, entidad activa/inactiva, proveedor/cliente | Mismos candidatos autorizados, sin duplicación ni registros ajenos. |
| A04 | P1 | Cambiar tipo de documento, fecha, regla y descripción; recargar | Lista y numeración provisoria coherentes; no cambia secuencia ni se crean documentos. |
| A05 | P0 | OP/RC normal: elegir factura completa, parcial, deseleccionar, varias facturas | Importes original/compañía y saldo a cobrar/pagar equivalentes a CORE. |
| A06 | P1 | OP: todos/vencidos a fecha; cambiar corte y fecha; RC no agrupado | OP respeta corte independiente; RC usa fecha de operación; fechas y orden coherentes. |
| A07 | P0 | Factura con múltiples cuotas y vencimientos; selección individual | Identidad por factura/cuota; no duplicación; saldo por cuota según CORE. |
| A08 | P0 | Comprobante ajeno al contexto, repetido en request, desactualizado o importe inválido | Rechazo explícito, sin imputaciones. |
| A09 | P0 | OP/RC adelantado: importe positivo, cero, intentar seleccionar deuda | No se imputan facturas en adelantado; sólo se permite importe válido. |
| A10 | P1 | Cambiar cabecera tras añadir medios, volver de medios y editar selección | No quedan medios incompatibles; borrador y totales se reinician cuando corresponde. |

## B. RC agrupado y punto de venta

| ID | Pri. | Escenario / acción | Resultado esperado |
|---|---|---|---|
| B01 | P1 | Cliente agrupado: facturas de meses anteriores, mes actual y futuras | CORE propone importe y distribución; filtros ocultos y filas no editables. |
| B02 | P0 | Ingresar agrupación cero, parcial, exacta y mayor que deuda; cuotas | Distribución CORE por vencimiento, límites y cargo; no origina anticipo implícito. |
| B03 | P1 | Cobrar todo y desmarcar; cambiar cliente/regla/fecha/org | Todo según CORE; desmarcar vuelve a propuesta; nuevo contexto no hereda agrupación. |
| B04 | P0 | Agrupación con mora, descuento de vencimiento, moneda extranjera y tasa manual | Importes/total coinciden con modelo; fallo de tasa no habilita emisión. |
| B05 | P0 | Mezclar grouping y selections, usar grouping en OP/adelantado o cliente no agrupado (modo amount/all) | Rechazo; default inicial de un cliente no agrupado conserva consulta. |
| B06 | P0 | RC fiscal con caja diaria que define POS; intentar reemplazarlo por REST | Campo de sólo lectura; override distinto rechazado. |
| B07 | P1 | RC fiscal con un TPV; luego ninguno o varios | CORE propone POS único; cuando no lo obtiene se puede indicar y limpiar manualmente. |
| B08 | P0 | RC fiscal, POS manual, descuento/recargo que genera NC/ND; cambiar POS tras preview | Tipo/letra/POS resueltos por CORE; huella obsoleta no emite; tipo no autorizado rechazado. |
| B09 | P0 | POS inexistente o inválido; sin locale fiscal; OP | Entero positivo exigido; CORE rechaza configuración faltante si la necesita; sin locale no hay campo ni se acepta override. |
| B10 | P1 | Cambiar org/reiniciar cliente, tasa, recargar catálogos e ingresar medios tras POS manual | POS no se arrastra al nuevo contexto; se conserva entre simulaciones de la misma operación. |

## C. Medios, catálogo y edición

| ID | Pri. | Escenario / acción | Resultado esperado |
|---|---|---|---|
| C01 | P0 | Efectivo OP/RC parcial y resto por transferencia | Sólo caja abierta válida, cuenta autorizada y medio RC habilitado; saldo CORE correcto. |
| C02 | P0 | Transferencia en cuenta ajena, moneda incorrecta, caja cerrada, referencia inválida | Rechazo, no alta de medio ni documento. |
| C03 | P0 | Nota de crédito parcial/completa; exceder disponible y duplicar origen | Se aplica saldo permitido; no se consume dos veces. |
| C04 | P0 | Anticipo bancario y de caja en moneda compañía; aplicación posterior de adelanto emitido | Disponible, signo, imputaciones y saldo coinciden con CORE. |
| C05 | P0 | Anticipo extranjero bancario con tasa histórica distinta del documento; efectivo extranjero | Tasa histórica CORE; caja extranjera restringida explícitamente. |
| C06 | P0 | Cheque OP emitido automático, manual alfanumérico, empezar/terminar rango | Vista previa no consume talón; emisión usa número válido según CORE. |
| C07 | P0 | Chequera no asignada, duplicado, vencimiento inválido/min. de días; e-cheque | Rechazo o advertencia de confirmación según CORE; chequera no cambia ante preview. |
| C08 | P0 | Cheque de tercero OP: importe completo, estado incorrecto, duplicado como anticipo | Sólo cartera/autorización permitida; sin reutilización, sin importes parciales. |
| C09 | P0 | Cheque RC con banco fijo/normalizado/libre y días máximos | Selector correcto; exige datos de banco cuando corresponde; vencimiento CORE. |
| C10 | P0 | Tarjeta RC con plan vigente, cuotas, cupón, lote, últimos 4; plan ajeno/expirado | Reglas de CORE y descuento del plan; no se captura PAN completo; ausente en OP. |
| C11 | P1 | Medio RC con vigencia, moneda, ámbitos TPV/RC/ambos; restricciones perfil OP | Catálogo coincide con configuración; rechaza forzado por request. |
| C12 | P0 | Agregar, editar, cancelar edición, borrar medio; combinación de tipos | Sólo cambios aceptados sustituyen el medio; no se pierden los demás ni cambia saldo tras cancelar. |
| C13 | P1 | Campaña/proyecto activos, una/ambas/ninguna dimensión; IDs ajenos; cambio con medios | Opciones autorizadas, bloqueo hasta eliminar medios; dimensiones de medios nuevos persisten correctamente al emitir. |
| C14 | P2 | Zoom chequera, EC, cuenta, banco y dimensiones; regresar y actualizar listas | Abre destino autorizado y actualiza catálogo sin perder medios aceptados. |
| C15 | P1 | Volumen grande de cartera, clientes y proyectos | Búsqueda paginada de entidades, tiempos razonables y ausencia de bloqueo del navegador; medir catálogos no paginados. |

## D. Multimoneda, retenciones y descuentos

| ID | Pri. | Escenario / acción | Resultado esperado |
|---|---|---|---|
| D01 | P0 | Factura extranjera: tasa de día, manual, volver al día, cancelar parcial por cada columna | Valores originales y compañía CORE; no convierte JS; errores de tasa claros. |
| D02 | P0 | Tasa ausente, inválida o moneda de tasa ajena | Rechazo o aviso sin selección aplicable; no pasar a emisión incompleta. |
| D03 | P0 | Medios mixtos y tasa propia en efectivo/transferencia/cheque OP, tasa histórica anticipo | Equivalentes y saldo de CORE; tasa independiente del documento. |
| D04 | P0 | Diferencia de cambio OP/RC: no emitir, emitir sin incluir, emitir e incluir; elegir tipo RC | Confirmación del importe correcto; documentos/asientos CORE; tratamiento de restricciones de moneda. |
| D05 | P0 | OP con anticipos extranjeros que cambian la diferencia al agregar medios | Nueva confirmación si cambia importe; no reutilizar fingerprint desactualizado. |
| D06 | P0 | OP normal con retención automática, NC parcial como medio, pagos múltiples | Generador CORE recalcula retenciones; neto correcto; certificados no se persisten en preview. |
| D07 | P0 | OP adelantada y OP sin esquema | Sin retenciones indebidas; saldo en CORE. |
| D08 | P0 | RC retención sufrida: esquema, certificado, fecha, importe, edición/baja | Retenciones separadas de medios; saldo correcto; duplicado o esquema ajeno rechazado. |
| D09 | P1 | RC con más de cinco certificados y cambio de prioridad de descuento | Salvaguarda documentada; se solicita ordenar medios; sin pérdida del borrador. |
| D10 | P0 | RC con descuento de cliente, medio de cobro y tarjeta, prioridades y recargo por mora | CORE determina prioridades y montos; NC/ND y cargo correctos, incluso combinación de signos. |
| D11 | P1 | Usar saldo total/parcial y editar medio RC con descuento/recargo; moneda extranjera | Sugerencia del backend, respeta conversión y descuentos, excluye medio editado. |
| D12 | P1 | Usar saldo en NC/anticipo con disponible inferior, tasa histórica, tasa ausente | Limita disponible; comprueba tasa; no escribe, no agrega ni reserva nada. |

## E. Emisión, concurrencia y control de acceso

| ID | Pri. | Escenario / acción | Resultado esperado |
|---|---|---|---|
| E01 | P0 | Emitir OP/RC normal con efectivo, transferencia y combinación | Un encabezado completo/cerrado, líneas y medios correctos; saldos pendientes y número según CORE. |
| E02 | P0 | Emitir OP/RC adelantado y aplicar posteriormente | Adelanto disponible, sin deuda inexistente; aplicación parcial/completa correcta. |
| E03 | P0 | Emitir todas las variantes C06–C10, D03–D10 y B08 | Persistencia y comprobantes/asientos correspondientes, sin duplicación. |
| E04 | P0 | Pago parcial no permitido por cliente/proveedor, cancelar y confirmar | Aviso y confirmación explícita; cancelar no emite. |
| E05 | P0 | EC bloqueada, rol sin escritura, límite máximo inferior y superior, cambio de rol | Rechazo cuando corresponde; ningún documento nuevo; respetar máximo de CORE. |
| E06 | P0 | OP con créditos/anticipos pendientes y autorización adicional usuario/clave o clave única | Requiere autorización CORE; no sustituye usuario; registra auditoría de concesión. |
| E07 | P0 | Autorización incorrecta/vencida, perfil/proceso ajeno, límite de intentos | Rechazo inicial sin reserva de número, sin credenciales en respuesta/log. |
| E08 | P0 | Saldo de medios no cero, tolerancia permitida/no permitida y ajuste automático RC | Sólo confirmación expresa donde CORE admite; ajuste y cuenta autorizados. |
| E09 | P0 | Cambiar documento, saldo, tasa, POS, medio o configuración entre preview e issue | No reusar confirmación anterior; recálculo obligatorio. |
| E10 | P0 | Número ocupado, secuencia manual/no configurada, concurrencia REST misma compañía | Número definitivo coincide con confirmado o se rechaza; no duplicar; comprobar saltos según CORE. |
| E11 | P0 | Doble clic, dos pestañas, petición repetida y pérdida de respuesta | Bloqueo UI, no reintento automático ni nueva emisión ante incertidumbre; verificar número en Libertya. |
| E12 | P0 | Fallo de CORE dentro de transacción (fixture controlado); luego operación válida | Rollback sin saldos/medios huérfanos; liberar lock y contexto; posible salto de secuencia/auditoría de concesión. |
| E13 | P0 | Concurrencia Swing/REST sobre misma deuda/secuencia | Integridad de CORE; documentar cualquier carrera, no asumir protección por lock REST. |
| E14 | P0 | IDs cruzados de compañía/organización, acceso a registro denegado, proceso/formulario ajeno | 403/409 explícito sin datos sensibles ni escrituras. |
| E15 | P0 | Simular medios y sugerencias reiteradas; inspeccionar antes/después | Sin nuevas imputaciones, facturas, pagos, cheques, certificados ni reservas de numeración. |

## F. Impresión y regresiones

| ID | Pri. | Escenario / acción | Resultado esperado |
|---|---|---|---|
| F01 | P0 | PDF de OP/RC normal y adelantado; incluir certificados OP | PDF válido con configuración Jasper de CORE, importes y numeración correspondientes. |
| F02 | P0 | RC con NC, ND o ambas por descuento/recargo | Identificados los documentos generados y vinculados; PDF de cada uno y del recibo. |
| F03 | P0 | Tipo de documento con/ sin proceso propio; proceso ajeno/usuario sin permiso | Usa proceso propio válido o Value estándar; rechaza proceso incompatible/permiso denegado. |
| F04 | P1 | Comprobante fiscal que requiere controlador; diferencia de cambio separada | No se ofrece PDF fiscal en este mecanismo; validar proceso fiscal en homologación. |
| F05 | P0 | Error Jasper, reintentar, abrir/descargar varios PDF | Éxito de emisión permanece; cada PDF corresponde a la selección; no se vuelve a emitir. |
| F06 | P0 | Impresión de documento no vinculado, ajeno al formulario, compañía u organización | Rechazo; no se ejecuta proceso ajeno. |
| F07 | P0 | Consumidor anterior de /preview sin grouping/receipt_pos/payment_media, /allocations e impresión factura/base64 | Contratos y comportamiento anteriores preservados; confirmar integración y parseo de claves aditivas. |
| F08 | P1 | Ventanas dinámicas CRUD, procesos, reportes, token tradicional/contextual, zoom y menú | Sin regresiones de acceso, navegación ni impresión de otros circuitos. |
| F09 | P2 | Navegador estrecho, tema claro/oscuro, mensajes y estado de carga | Campos y botones accesibles, error claro y borrador no perdido. |

## Evidencias y criterio de cierre

En cada caso registrar: fecha, ID, prioridad, escenario/fixture, versión, perfil,
cliente usado como referencia (Swing/ZK), resultado esperado/observado, evidencia,
estado (Pendiente/Aprobado/Fallido/No aplica) y número de incidencia si falla.
Un caso no aplicable requiere justificación; no equivale a aprobado.

Para pruebas con emisión, cotejar por ID de imputación y número, en modo
sólo lectura: C_AllocationHdr/C_AllocationLine (débitos y créditos),
C_Invoice (saldo, estado, notas derivadas), C_Payment/C_CashLine según medio,
retenciones y Fact_Acct cuando se contabilice. Revisar secuencias, estados
de cheques y auditoría en los casos de concurrencia/autorización. No comparar
IDs físicos entre clones: comparar identidad de negocio, importes, moneda,
fechas, cuenta, organización y signos.

Cierre de esta etapa: compilar ambos repos, ejecutar P0 y P1 aplicables en
base de pruebas, documentar resultados y resolver defectos bloqueantes.
P2 y componentes externos no homologados deben quedar explícitamente acordados.
No pasar a producción por una compilación satisfactoria únicamente.

### Pruebas automatizadas existentes

- OprcModelIntegrationTests, habilitado con OPRC_POC=true y JWT contextual en
  ambiente de pruebas. Ver poc-oprc.md para fixture y comandos. Incluye casos
  opcionales agrupación y POS; el POS requiere OPRC_POC_RECEIPT_FORM_ID y
  OPRC_POC_CUSTOMER_ID.
- OprcPrintControllerTest: contrato de PDF, rechazo y error de generación
  sin invocar nuevamente issue; no valida el motor Jasper real.
- Ejecutar también las suites REST/frontend habituales del proyecto. Los
  resultados automatizados complementan, no reemplazan la matriz funcional.
