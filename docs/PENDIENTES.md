# Pendientes

Bugs conocidos y trabajo diferido que no bloquea nada hoy, pero que conviene no perder de vista.
Cada entrada dice qué pasa, cómo se verificó, qué impacto tiene y cuál sería el arreglo.

Cuando una entrada se resuelve, se borra (el historial queda en git). Los números **no se reutilizan**, porque
el código y la descripción de la API citan entradas por número ("P1").

---

## P1 — `AbstractRepository.processEntity` no puede ejecutar `RC`, `RA` ni `RE`

**Detectado:** 2026-08-07, durante el diseño de los endpoints de asientos manuales
(`docs/planes/plan-asientos-manuales.md` §3.4).
**Alcance:** el genérico de procesado de documentos → **afecta a todos los documentos**, no solo a los
asientos: facturas, pedidos, pagos, remitos, inventarios.
**Impacto hoy:** ninguno en producción — nadie ejercita esas acciones vía API. Es un bug latente.

### Qué pasa

`AbstractRepository.processEntity` (`src/main/java/org/libertya/api/repository/AbstractRepository.java`)
valida, después de procesar, que la acción pedida coincida con el `DocStatus` resultante, y hace **rollback**
si no coinciden:

```java
if (!action.equalsIgnoreCase(((DocAction)aPO).getDocStatus())) {
    throw new ModelException(String.format(
        "Imposible procesar.  La accion %s no puede aplicarse al estado actual %s", ...));
}
```

La premisa "la acción y el estado resultante se llaman igual" vale para tres acciones y falla para las otras
tres, porque el `DocumentEngine` deja un `DocStatus` distinto:

| `action` | `DocStatus` resultante | Dónde | Resultado |
|---|---|---|---|
| `CO` Complete | `CO` | — | ✅ |
| `VO` Void | `VO` | — | ✅ |
| `CL` Close | `CL` | — | ✅ |
| `RC` Reverse-Correct | `RE` (Reversed) | `DocumentEngine.java:626` | ❌ 409 + rollback de la reversión |
| `RA` Reverse-Accrual | `RE` (Reversed) | `DocumentEngine.java:654` | ❌ 409 + rollback |
| `RE` ReActivate | `IP` (InProgress) | `DocumentEngine.java:682` | ❌ 409 + rollback |

Para `RE` hay además un segundo problema: el pre-check del principio de `processEntity` rechaza reactivar un documento
reversado (`docstatus='RE'`) con *"la accion ya coincide con el estado actual"*, porque compara la acción
`RE` contra el estado `RE` que significa otra cosa.

El efecto neto es el peor posible: el documento **sí** se procesa en memoria, y después se tira todo por
rollback. El cliente recibe un 409 que dice que la acción no se puede aplicar, cuando en realidad se aplicó
bien y el genérico la deshizo.

### Por qué importa

Para documentos contables, `RC` (contra-asiento) es la forma correcta de corregir algo ya contabilizado:
deja los dos documentos visibles y auditables. La alternativa disponible, `VO`, **no es equivalente** — en
asientos, `MJournal.voidIt` (`MJournal.java:675-711`) borra los `Fact_Acct` y pone todas las líneas en cero,
o sea que destruye el rastro contable.

No se notó antes porque en facturas y pedidos la operación habitual es anular o emitir una nota de crédito,
no revertir.

### Arreglo propuesto

Reemplazar la comparación `action == docStatus` por un mapa explícito de acción → estado(s) esperado(s):

```
CO → CO
VO → VO
CL → CL
RC → RE
RA → RE
RE → DR, IP
PR → IP
```

Es acotado, pero toca el camino de procesado de **todos** los documentos, así que necesita su propia tanda de
verificación sobre facturas / pedidos / pagos antes de darlo por bueno. Por eso no entró en la
implementación de asientos manuales.

### Mientras tanto

Los endpoints de documentos exponen `CO`, `VO` y `CL`. En asientos manuales y en el endpoint genérico quedó
documentado en la descripción del endpoint, para que nadie asuma que `VO` es una reversión contable.

---

## P2 — `genClasses.sh` pisa los `model/*.yaml` con archivos vacíos si la base no existe

**Detectado:** 2026-08-10. **Revisado:** 2026-09-30.
**Alcance:** el circuito de codegen (`utils/genClasses.sh` → `utils/genSchema.sh`).
**Impacto hoy:** ninguno en runtime. Es una trampa para el próximo que regenere en otra máquina.

### Qué pasa

`genClasses.sh` arranca corriendo `genSchema.sh`, que genera cada schema con
`psql ... -d $DB_NAME ... > $TARGET_DIR/model/<archivo>.yaml`. Si la base `DB_NAME` no existe en la máquina
(hoy apunta a `ly_core_rel_2605ar`), `psql` falla pero el redirect `>` **igual crea el archivo vacío**. El
script sigue de largo y deja todos los `model/*.yaml` vacíos, y después el codegen pisa `stub/` con eso.

> El otro problema que describía esta entrada (stubs commiteados que no coincidían con los yaml, con
> `Inventory.inventorytype` y `Warehouse` como casos) **quedó resuelto** con la regeneración del 2026-09-21
> contra `ly_core_rel_2605ar`. Verificado el 2026-09-29: regenerar los stubs desde los yaml commiteados da
> exactamente los mismos archivos que hay en `stub/`.

### Mientras tanto

En una máquina sin esa base, no correr `genClasses.sh` entero. Para agregar entidades nuevas:

1. Generar solo los schemas nuevos invocando `genSchema.sql` a mano contra una base que exista.
2. Correr **solo el bloque de swagger-codegen** de `genClasses.sh`, con salida a un directorio temporal.
3. Copiar a `stub/` **únicamente los archivos nuevos**, y verificar con `git status` que no quedó ningún
   archivo preexistente modificado.

### Arreglo propuesto

Que `genSchema.sh` falle en vez de pisar: escribir cada schema a un archivo temporal y moverlo solo si `psql`
terminó bien (o chequear la conexión una vez al principio), y tomar `DB_NAME` de una variable de entorno con el
valor actual como default.

---

## P4 — El fat-jar se arma incompleto si falta una lib de `$OXP_HOME/lib`

**Detectado:** 2026-08-10, al exportar el jar de la versión con asientos manuales.
**Alcance:** el empaquetado (`build.gradle` + el contenido de `$OXP_HOME/lib`).
**Impacto:** alto y silencioso cuando pasa — produce un artefacto que parece correcto y no lo es.

### Qué pasa

`build.gradle` declara las libs de Libertya con `implementation files("$OXPLIBS/lib/OXP.jar")` (ídem
`OXPXLib.jar`), y **`files()` de Gradle ignora en silencio los archivos que no existen**: el build no falla y
el jar sale sin esa librería. Sin `OXPXLib.jar` la aplicación arranca igual y recién falla al conectarse a la
base, en `DB.getConnectionRW` o en `POST /token`.

Hoy las libs están en su lugar; lo que falta es la red de seguridad para la próxima vez. Los chequeos a mano
antes de empaquetar están en `docs/compatibilidad-core.md` (§5).

### Arreglo propuesto

Hacer que el build **falle** si falta una lib declarada:

```gradle
def oxpLib = { name ->
    def f = file("${System.getenv('OXP_HOME')}/lib/${name}")
    if (!f.exists()) throw new GradleException("Falta ${f} — el jar quedaria incompleto")
    files(f)
}
```

Con las libs ya en su lugar, agregarlo no rompe nada.

---

## P5 — Los chequeos estáticos contra el core de una instalación no están en el repo

**Detectado:** 2026-11-02, al preparar el despliegue con el `OXP.jar` de un core customizado en `loader.path`.
**Alcance:** el empaquetado para instalaciones con core propio (`docs/compatibilidad-core.md` §6.6).
**Impacto:** medio. Sin los chequeos, una incompatibilidad aparece recién en runtime, como 500 en el endpoint que
la usa, o como una constante con otro valor que nadie ve.

### Qué pasa

§6.6 pide verificar, antes de desplegar, que las referencias del bytecode de lyrestapi al core existan en el
`OXP.jar` de la instalación, y que las constantes `static final` que javac copió valgan lo mismo. El 2026-11-02 se
verificó con dos scripts de Python armados para la ocasión, que leen `javap` sobre `build/classes` y sobre los dos
jars. Esos scripts no quedaron en el repo.

### Arreglo propuesto

Sumarlos a `utils/` (por ejemplo `utils/check-core-refs.py` y `utils/check-core-consts.py`), con la invocación en
`docs/compatibilidad-core.md` §5. Para confirmar que un script funciona, se lo corre contra el mismo core con el que
se compiló: tiene que dar 0 diferencias.

---

## P6 — Las customizaciones empaquetadas como componente no tienen un `OXP.jar` cargable

**Detectado:** 2026-11-05, al desplegar con el `OXP.jar` de una instalación (`docs/compatibilidad-core.md` §6.7).
**Alcance:** instalaciones cuyas clases propias llegan por un componente que el instalador mezcla en `lib/OXP.jar`
(por ejemplo un `org.libertya.custom.*`), y en particular el endpoint genérico sobre sus tablas
(`docs/planes/plan-endpoint-generico.md` DT-5 y §4).
**Impacto:** alto para esas instalaciones: hoy no hay una forma verificada de cargar sus clases.

### Qué pasa

El `lib/OXP.jar` instalado no se puede poner en `loader.path`, porque viene firmado y con librerías de terceros
(§6.7). El `lib/OXP.jar.default` sí se puede, pero es el core sin los componentes. Una instalación cuyo código propio
está en el build del core (un fork) no tiene el problema; una que lo trae en un componente, sí.

### Arreglo propuesto (sin verificar)

- Poner en `loader.path`, junto al `.default`, el jar del componente, si su paquete de instalación lo trae por
  separado y sin librerías de terceros.
- Si no, armar una copia del `lib/OXP.jar` instalado sin firmas y sin los paquetes de terceros, como se hizo con
  `libs/JasperReports-ngroovy.jar`. Es un binario armado a mano, que habría que regenerar cada vez que se instala un
  componente.

---

## P7 — Los DTO generados serializan cada `c_xxx_id` dos veces, y el orden de las claves cambia en cada arranque

**Detectado:** 2026-11-13, al validar `GET /v1.0/bpartners/{id}/accountstatement` (`docs/planes/plan-estado-de-cuenta.md`
§11.1).
**Alcance:** todas las respuestas JSON armadas con los DTO de `stub/model/`. El estado de cuenta ya está corregido.
**Impacto:** bajo para un consumidor que parsea el JSON y lee las claves con guion bajo. Alto para uno que compara
respuestas byte a byte o calcula un hash sobre ellas: después de cada reinicio de la API, todo parece cambiado.

### Qué pasa

swagger-codegen genera, para `c_bpartner_id`, el campo `cBpartnerId` con `@JsonProperty("c_bpartner_id")` y el getter
`getCBpartnerId()`. Jackson deriva del getter el nombre `cbpartnerId`, que no coincide con el del campo, y lo
serializa como otra propiedad. `GET /v1.0/invoices/{id}` trae, por ejemplo, `"cbpartnerId":…` además de `"c_bpartner_id":…`,
y 21 claves así en toda la respuesta. El orden de esas claves sale de la reflexión sobre los métodos y **cambia de un arranque de la JVM a
otro** (verificado con tres arranques seguidos: el cuerpo de `/invoices/1022263` dio tres hashes distintos).

### Arreglo propuesto

Una configuración global de Jackson que ignore los getters de los DTO de `stub/model` (con un mixin por paquete o un
`AnnotationIntrospector` que solo acepte los campos con `@JsonProperty`). Cambia la salida de todos los endpoints
(desaparecen las claves camelCase), así que hay que avisar a los consumidores antes. `AccountStatementJsonConfig`
hace lo mismo para un solo DTO y sirve de punto de partida.

---

## P8 — `POST /v1.0/posjournals` crea la caja diaria y responde 409

**Detectado:** 2026-12-14, al preparar la caja diaria en borrador que usa `POST /v1.0/sales`.
**Alcance:** el alta de cajas diarias (`POSJournalController.addPOSJournal` → `AbstractRepository.insertEntity`).
**Impacto:** medio. El consumidor recibe un error, reintenta y termina con cajas duplicadas. Para `/sales` es peor:
con la compañía usando caja diaria, el TPV tiene que tener **exactamente una** caja en borrador, y con dos toda venta
responde 409.

### Qué pasa

Contra `libertya_rel_22ar_for_api_25`, con el core `dev` `Versión 26.09 20261210-1405`:

```
POST /v1.0/posjournals
{"c_pos_id":1010225,"ad_org_id":1010300,"ad_user_id":1010717,"datetrx":"2023-06-01 00:00:00","docstatus":"DR","docaction":"PR"}
→ 409  Error: Imposible realizar la operación solicitada.
```

Pero la caja quedó creada: `C_POSJournal_ID` 1010243, en borrador, con `created` del mismo instante que el request.
El mensaje es el que arma `AbstractRepository.parseErrorMsg` cuando `PO.save()` devuelve `false` **sin** dejar error
en `CLogger`. Como el alta va sin transacción, el `INSERT` ya quedó confirmado cuando `save()` devuelve `false`.

Sin `docstatus` el mismo request falla antes y sin crear nada: `MPOSJournal.beforeSave` controla la caja destino
cuando el estado no es borrador, y con las dos cajas en 0 responde "El libro de caja destino de efectivo no puede ser
el mismo que el libro de esta caja diaria". Por eso el request de arriba manda `docstatus: "DR"`.

**Causa sin identificar.** Ya se descartaron:
- `MPOSJournal.beforeSave`, que pasa;
- `MPOSJournal`, que no tiene `afterSave`;
- `PO.saveFinish`, que devuelve el resultado del `INSERT` tal cual;
- triggers y reglas sobre `C_POSJournal` en esa base, que no hay.

Falta reproducirlo con el log del core en nivel fino para ver qué paso de `PO.saveNew` devuelve `false`.

### Mientras tanto

Crear la caja diaria en borrador desde la ventana del ERP, no por la API. Si se creó por la API, verificar en la base
antes de reintentar.

### Arreglo propuesto

Primero encontrar qué devuelve `false`. Aparte de eso, `insertEntity` debería hacer el alta en una transacción y
hacer rollback cuando `save()` falla, para que un error nunca deje el registro creado.
