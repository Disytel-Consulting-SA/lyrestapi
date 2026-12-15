# Compatibilidad lyrestapi ↔ Libertya core

**Para qué sirve:** saber con qué versión del core de Libertya se puede compilar y desplegar cada versión de
lyrestapi, y por qué. La tabla (§4) es para consultar rápido; la bitácora (§6) explica cada incompatibilidad:
qué cambió, cómo se manifiesta y qué hay que hacer.

**Por qué hace falta:** lyrestapi no habla con el servidor de Libertya. **Embebe el core** (`OXP.jar` y
`OXPXLib.jar` de `$OXP_HOME/lib`, dentro del fat jar) y lo ejecuta directamente contra la base de la instancia.
O sea que en cada despliegue conviven tres cosas que pueden ser de versiones distintas: el core con el que se
compiló lyrestapi, la base de la instancia y, si se usa `loader.path`, el `OXP.jar` propio de la instancia.

---

## 1. Cuándo agregar una entrada

- **Un cambio de lyrestapi empieza a usar algo del core que no existía antes** (un método, una clase, una
  columna). Es el caso más común y el más fácil de no ver: compila en la máquina de quien lo escribió, que tiene
  el core al día, y rompe en la de al lado.
- **Se arma un jar para desplegar** contra un core o una base de otra versión.
- **Aparece una incompatibilidad en un despliegue.**

En todos los casos: una fila o un ajuste en la tabla (§4), una nota en la bitácora (§6, con la plantilla de §7)
y, si agrega un requisito, su chequeo en §5.

---

## 2. Cómo identificar cada versión

| Qué | Dónde se ve | Ejemplo |
|---|---|---|
| **lyrestapi** | El commit de git. La `version` de `build.gradle` es siempre `1.0.0` y no sirve para esto | `f11f167` |
| **Core, en el repo** | El tag de release (`v25.0`, `v26.05`, `v26.09`, en `master`) o el commit de `dev`. `git tag --contains <commit>` dice en qué release entró un commit; si no devuelve nada, todavía no hay release que lo incluya | `v26.09`, `dev@b9213a78` |
| **Core, en un jar** | `unzip -p OXP.jar META-INF/MANIFEST.MF \| grep Implementation-Version`. Ojo: un build de `dev` posterior a un release también dice `Versión 26.09`; lo que lo distingue es la fecha | `Versión 26.09 20260929-2359` |
| **Core, en ejecución** | La primera línea que loguea lyrestapi al arrancar: de qué jar se cargó el core y su versión | `Core de Libertya cargado desde: ...OXP.jar!/ (version: Versión 26.09 20260929-2359)` |
| **Esquema de la base** | `SELECT version FROM AD_System`. Es el `DB_VERSION` de `OpenXpertya.java` del core que la instaló o actualizó | `28-08-2026` |

**Nombre del jar:** como la `version` de `build.gradle` no cambia, conviene nombrar el jar con el core que embebe,
como el precedente `lyrestapi-1.0.0_for_LY22.0ar.jar`. Para un core de `dev`, agregar la fecha del build:
`lyrestapi-1.0.0_for_LY26.09-dev-20260929.jar`.

Equivalencias de `DB_VERSION` por release: `v25.0` = `12-11-2025`, `v26.05` = `08-05-2026`,
`v26.09` = `28-08-2026`. Los cambios de esquema entre versiones están en el repo del core, en
`data/core/upgrade_from_<version>/preinstall_from_<version>.sql`.

---

## 3. Qué se puede romper, y cuándo

| # | Combinación | Síntoma | Cuándo aparece |
|---|---|---|---|
| 1 | lyrestapi usa algo del core que el core de `$OXP_HOME` no tiene | `cannot find symbol` al compilar | **Al compilar.** Es el caso seguro: no sale ningún jar |
| 2 | El core embebido espera un esquema que la base de la instancia no tiene (la base es más vieja) | Validaciones del modelo que fallan porque la columna nueva siempre llega en null (§6.2), o `column/relation ... does not exist` en SQL explícito | **En runtime**, solo en las operaciones que tocan lo nuevo |
| 3 | El `OXP.jar` de la instancia va en `loader.path` (customizaciones) y es más viejo que lo que lyrestapi necesita | `NoSuchMethodError` / `NoClassDefFoundError` → **500** | **En runtime**, recién al usar ese camino. La app arranca normal y no avisa |

Y una cuarta que no rompe nada pero conviene tener presente: **la lógica de negocio de la API es la del core
embebido**, no la del servidor de la instancia. Si la instancia tiene reglas propias en su `OXP.jar` (una
customización) y lyrestapi embebe el core público sin `loader.path`, los documentos creados por la API **no**
pasan por esas reglas. Para una instancia customizada, el core que ejecute lyrestapi tiene que ser el de la
instancia: compilando con sus jars, o poniendo su `OXP.jar` en `loader.path` (ver
`docs/planes/plan-endpoint-generico.md` §4).

**Regla práctica:** el core embebido tiene que ser **de la misma versión de esquema que la base** (mismo
`DB_VERSION`, o sin cambios en los `preinstall` entre ambas), y **igual o más nuevo que lo que pide la tabla
de §4**.

---

## 4. Tabla de compatibilidad

La más nueva arriba.

| lyrestapi | Core necesario para compilar | Esquema de base | Verificado | Nota |
|---|---|---|---|---|
| desde `bae6c00` (2026-11-10) | Un core que incluya `e1259b8a`, `69d66fde`, `f3439a62` y `0062d41b` (este último, del 2026-11-10). **Hoy solo `dev`**: ningún release los incluye | 26.09 (`28-08-2026`). Ojo: un core `dev` del 2026-11-03 en adelante trae columnas nuevas en el `preinstall_from_26.09`, y `AD_System` no lo refleja (§6.9) | 2026-12-02, `98b26d0` con el core `dev` `Versión 26.09 20261113-1455`: compilación, chequeos de §5 y arranque con el `application.properties` externo, token y GET (listados, por id, genérico) contra una base local. Con un `OXP.jar` sin `0062d41b` en `loader.path`: deducido del código, sin ejecutar | §6.8, §6.9 |
| desde `01dbeaf` (2026-10-01) | Un core que incluya `e1259b8a`, `69d66fde` y `f3439a62` (los dos últimos, del 2026-10-01). **Hoy solo `dev`**: ningún release los incluye | 26.09 (`28-08-2026`). El `preinstall_from_26.09` de `dev` solo registra callouts de facturas: datos del diccionario, sin columnas nuevas | 2026-11-02, con el core `dev` `Versión 26.09 20261028-2019`: compilación y tests de liquidaciones. Con el `OXP.jar` de una instancia de core customizado en `loader.path`: chequeo estático, sin ejecutar | §6.5, §6.6 |
| desde `2bdd59b` (2026-09-04) | Un core que incluya `e1259b8a` (2026-09-04). **Hoy solo `dev`**: ningún release lo incluye todavía, el primero va a ser el siguiente a 26.09 | 26.09 (`28-08-2026`). El `preinstall_from_26.09` de `dev` está vacío, así que este core no agrega cambios de esquema | 2026-09-30, con el core `dev@b9213a78` (`Versión 26.09 20260929-2359`): compilación, suite de integración y smoke con una instancia customizada vía `loader.path` | §6.1 |
| hasta `8ddb196` (2026-09-04) | 26.05 o posterior (sin requisitos posteriores conocidos) | La de su core; ojo con bases anteriores a 26.05 | 2026-09-30: `8ddb196` compila con el core `dev` del 2026-08-25 (`Libertya 20260825-1522`) y `2bdd59b` ya no | §6.2 |
| publicada como `lyrestapi-1.0.0_for_LY22.0ar.jar` (commit no registrado) | 22.0 **más** los commits de core `a101ec1` y `99b34e5` (incluidos de fábrica desde `v25.0`) | 22.0 | Según el manual para desarrolladores | §6.3 |

---

## 5. Chequeos antes de armar y desplegar un jar

```bash
# 1) El core a embeber tiene todo lo que lyrestapi necesita (uno por requisito de la tabla de §4)
javap -cp $OXP_HOME/lib/OXP.jar org.openXpertya.model.MField | grep -q getAD_Field_ID && echo OK   # §6.1
javap -cp $OXP_HOME/lib/OXP.jar org.openXpertya.model.MTab | grep -q getQueryDefinition && echo OK  # §6.5
javap -cp $OXP_HOME/lib/OXP.jar org.openXpertya.model.MRole | grep -q getRecordWhere && echo OK     # §6.8 (javap sin -p no lista los private)
javap -cp $OXP_HOME/lib/OXP.jar org.openXpertya.model.MOrder | grep -q setSkipManualGeneralDiscount && echo OK  # §6.10, solo POST /sales

# 1b) Si cambió el core respecto del último jar: los tests de POST /sales, que dependen de su comportamiento interno (§6.10)
DB_NAME=libertya_rel_22ar_for_api_25 ./gradlew test --tests 'org.libertya.api.SaleIntegrationTests' \
                                                    --tests 'org.libertya.api.service.SaleServiceAmountsTests'

# 2) Qué versión de core se va a embeber
unzip -p $OXP_HOME/lib/OXP.jar META-INF/MANIFEST.MF | grep Implementation-Version

# 3) OXPXLib.jar sano: la primera tiene que decir "3 files" y la segunda "0 files" (§6.4)
X=$OXP_HOME/lib/OXPXLib.jar
unzip -l $X org/postgresql/ds/PGSimpleDataSource.class oracle/jdbc/OracleConnection.class \
            javax/mail/internet/AddressException.class | tail -1
unzip -l $X 'org/slf4j/impl/*' | tail -1

# 4) Esquema de la base destino: tiene que coincidir con el DB_VERSION del core embebido (§2)
psql -h <host> -U <usuario> -d <base> -Atc "SELECT version FROM AD_System"
#    Con un core `dev` del 2026-11-03 en adelante, además, tiene que dar 2 (§6.9)
psql -h <host> -U <usuario> -d <base> -Atc "SELECT count(*) FROM information_schema.columns
  WHERE (table_name, column_name) IN (('c_allocationhdr','exchangerate'), ('gl_journal','c_allocationhdr_id'))"

# 5) Después de desplegar: confirmar en el log de arranque qué core se cargó
grep "Core de Libertya cargado desde" <log>
```

Si la instancia pone su propio `OXP.jar` en `loader.path`, el chequeo 1 hay que correrlo **también sobre ese
jar**, porque es el que termina ejecutándose (§3, caso 3). Si ese jar es de otra rama del core (un core
customizado), el chequeo 1 no alcanza: ver §6.6.

Ese jar, además, tiene que ser el del build del core (`lib/OXP.jar.default`), no el `lib/OXP.jar` instalado. El
instalado viene firmado y con librerías de terceros adentro, y con él la app no arranca (§6.7). Las dos líneas
tienen que decir "0 files":

```bash
J=<el jar que va en loader.path>
unzip -l $J 'META-INF/*.SF' | tail -1
unzip -l $J 'javax/servlet/*' 'org/slf4j/*' 'com/fasterxml/*' | tail -1
```

---

## 6. Bitácora

### 6.1 2026-09-04 — lyrestapi usa `MField.getAD_Field_ID()`, que agregó el core en `e1259b8a`

**Qué cambió en el core:** el commit `e1259b8a` (2026-09-04) agrega tres getters públicos a `MField`:
`getAD_Field_ID()`, `getAD_Table_ID()` y `getReadOnlyLogic()`. Son 13 líneas de Java, **sin cambios de
diccionario ni de base**. No es un error del core: lyrestapi pasó a depender de ellos.

**Qué cambió en lyrestapi:** los endpoints de estado de ventana (commits `2bdd59b`, `046c205` y `abd22a7`, del
2026-09-04 al 2026-09-18) llaman a `MField.getAD_Field_ID()` desde `WindowFieldStateEngine` y
`WindowCalloutExecutor`. Endpoints afectados: `POST /v1.0/tabs/{id}/new-record`, `/evaluate` y `/callout`.

**Cómo se manifiesta:**

- **Al compilar** con un core anterior: `cannot find symbol: method getAD_Field_ID()`. Pasó el 2026-09-29: ningún
  `OXP.jar` de la máquina de desarrollo tenía el commit.
- **En un despliegue normal** (core embebido): nada. El fat jar trae su propio core, y este commit no pide
  cambios de base: una instancia con la base en 26.09 no necesita actualizar nada para usar un lyrestapi que
  embeba `dev`.
- **Con el `OXP.jar` de la instancia en `loader.path`** y ese jar anterior a `e1259b8a`: la app arranca normal y
  el resto funciona, pero esos tres endpoints responden **500** con
  `NoSuchMethodError: org.openXpertya.model.MField.getAD_Field_ID()I`. Verificado el 2026-09-30: la misma llamada
  da 500 con el jar de una instancia de agosto por delante y 200 con el core embebido. Como es un `Error` y no una
  `Exception`, los `catch` de los controllers no lo atrapan.

**Qué hacer:** compilar con un core que incluya `e1259b8a` (hoy, `dev`). Para una instancia que use su propio
`OXP.jar`: construirlo sobre un core que incluya ese commit. Si eso no es posible, esos tres endpoints no están
disponibles en esa instancia. Chequeo: §5, paso 1.

### 6.2 2026-01-30 — Desde 26.05, el core exige `InventoryType` en los inventarios físicos

**Qué cambió en el core:** el commit `777a2aeb` (2026-01-30, incluido desde `v26.05`) agrega a
`MInventory.beforeSave` la validación *"tipo de inventario obligatorio"* para los inventarios físicos. La
columna `M_Inventory.InventoryType` llega con el esquema de 26.05.

**Qué cambió en lyrestapi:** nada. Es un ejemplo del caso 2 de §3: **core embebido más nuevo que la base**.

**Cómo se manifiesta:** con un core 26.05 o posterior embebido contra una base anterior, `POST
/v1.0/inventories` responde `409` con `InventoryTypeRequired`, porque la base no tiene la columna y el modelo la
ve siempre en null. Pasa hoy en la base de los tests de integración (`libertya_rel_22ar_for_api_25`, esquema
`03-05-2022`): los tests de inventario fallan por esto, no por datos.

**Qué hacer:** que la base de la instancia esté en el esquema del core embebido (§3, regla práctica). Para la
base de tests, actualizarla a 26.05 o posterior.

### 6.3 LY 22.0ar — lyrestapi necesitaba dos commits de core posteriores al release

Del manual para desarrolladores (`docs/referencia/`, sección "Release para LY CORE 22.0ar"): lyrestapi se apoya
en `a101ec1` (`DocumentEngine`: tomar el mensaje de la excepción si `CLogger` no trae error) y `99b34e5`
(salida a log en la gestión de conexiones), ambos de 2023-08. Para 22.0 se armó el core con el parche
`org.libertya.core.22.0.patches.a101ec1.99b34e5.jar` y el jar se publicó como
`lyrestapi-1.0.0_for_LY22.0ar.jar`. Síntoma sin el parche: falla la compilación de `ErrorController`
(`Cannot resolve symbol 'ERROR_STATUS_CODE'`). Desde `v25.0` los dos commits vienen incluidos.

### 6.4 Desde el core con soporte Java 11 (`a0e93ef`, incluido desde `v25.0`) — `OXPXLib.jar` trae `slf4j`

No es una incompatibilidad de API sino de empaquetado. Desde `a0e93ef` el `OXPXLib.jar` que arma el core puede
incluir `org/slf4j/impl/JDK14LoggerFactory`, que choca con el Logback de Spring Boot: la app no arranca
(`LoggerFactory is not a Logback LoggerContext`). Hay que usar un `OXPXLib.jar` sin `org/slf4j/impl` (§5,
paso 3). El manual describe cómo quitarlo (sección "Consideraciones para LY CORE 26.0 o superiores"), junto con
el reemplazo del driver JDBC para conectarse a Postgres 16 con `scram-sha-256`.

### 6.5 2026-10-01 — lyrestapi usa `MQueryPreparation` y `MTabQueryDefinition`, que agregó el core en `69d66fde` y `f3439a62`

**Qué cambió en el core:** los commits `69d66fde` y `f3439a62` (2026-10-01) agregan las clases
`MQueryPreparation` y `MTabQueryDefinition`, y los métodos `MTab.getQueryDefinition()` y
`MTab.getContextualWhereClause()`. Ningún release los incluye todavía (`git tag --contains` vacío): solo `dev`.
No tocan el esquema.

**Qué cambió en lyrestapi:** `WindowRecordRepository` (commit `01dbeaf`, 2026-10-01) los usa para recuperar los
registros de una pestaña según su contexto. Endpoint afectado: `POST /v1.0/tabs/{id}/records`. Se registró recién
el 2026-11-02: hasta entonces esta tabla solo mencionaba `e1259b8a`.

**Cómo se manifiesta:**

- **Al compilar** con un core anterior: `cannot find symbol: class MQueryPreparation`. javac corta en los imports
  que faltan, así que este error tapa el de `getAD_Field_ID` de §6.1 si también falta.
- **En un despliegue normal** (core embebido): nada.
- **Con el `OXP.jar` de la instancia en `loader.path`** y ese jar sin estos commits: la app arranca, porque los
  tipos que faltan no aparecen en firmas de beans, solo dentro de los métodos. Las dos clases nuevas se toman del
  core embebido sin aviso, pero `MTab.getQueryDefinition()` no existe en el `MTab` de la instancia, así que
  `/tabs/{id}/records` responde **500** (`NoSuchMethodError`) recién al llamarlo. Lo mismo que §6.1 para
  `/new-record`, `/evaluate` y `/callout`.

**Qué hacer:** compilar con un core que incluya los dos commits (hoy, `dev`). Chequeo: §5, paso 1.

### 6.6 2026-11-02 — Desplegar con el `OXP.jar` de un core customizado de otra rama

**El caso:** una instalación cuyo core es un fork del público (en el caso verificado, `DB_VERSION 16-11-2020`)
con reglas de negocio propias, por ejemplo validaciones en `beforeSave` que el core público no tiene. lyrestapi ya
no compila contra ese core (le faltan los commits de §6.1 y §6.5), y embeberle el core público no sirve: correría
sin esas reglas, sin los plugins de la instalación y contra un esquema de otra versión, todo sin que nada avise.

**Lo que se hace:** compilar con el core público y desplegar con el `OXP.jar` de la instalación **por delante** en
`-Dloader.path` (§3, caso 3). Tiene que ser el del build (`lib/OXP.jar.default`), no el instalado: ver §6.7. Así
corren las clases de la instalación, y lo que les falta se toma del core embebido. **Solo el `OXP.jar`:** el `OXPXLib.jar` embebido se mantiene (`docs/planes/plan-endpoint-generico.md` §4,
cuidado 2). En el caso verificado, el `OXPXLib.jar` público contenía todas las clases del de la instalación salvo una
de `org/apache/ecs/xhtml`, y la app arrancó y respondió igual con uno y con los dos.

**Por qué el chequeo 1 de §5 no alcanza:** al compilar contra un core y ejecutar con otro, hay dos cosas que
pueden romperse sin que nada lo detecte de antemano:

1. **Referencias del bytecode** (clases, métodos y campos del core) que no existen en el core de la instalación →
   `NoSuchMethodError`/`NoClassDefFoundError` en runtime.
2. **Constantes `static final` del core**: javac copia su valor dentro del bytecode de lyrestapi, así que si la
   instalación les da otro valor, lyrestapi usa el del core público sin error.

**Verificado el 2026-11-02 (estático, sin ejecutar)** con el bytecode compilado contra el core `dev` 20261028 y
un `OXP.jar` customizado de ese tipo:

- de las **394** referencias al core, faltan **5**: las de §6.1 y §6.5. Todas se usan solo en `/tabs/{id}/records`,
  `/new-record`, `/evaluate` y `/callout`;
- las **129** constantes del core que usa el código valen lo mismo en los dos.

**Cómo se manifiesta:** esos cuatro endpoints dan 500; el resto responde con la lógica de la instalación. Si
`loader.path` no trae los jars de la instalación, la app corre con el core público sin avisar. La forma de
confirmarlo es el log de arranque (§5, paso 5) y, si la instalación tiene una regla propia fácil de disparar,
probarla.

**Qué hacer:** antes de desplegar en una instalación así, repetir los dos chequeos estáticos con su `OXP.jar`
(las referencias del bytecode y las constantes; hoy no hay script en el repo, ver `docs/PENDIENTES.md` P5) y
avisar qué endpoints quedan sin soporte. En Docker hay que
sobreescribir el `ENTRYPOINT`, que fija `-Dloader.path`.

### 6.7 2026-11-05 — El `OXP.jar` instalado en un servidor no sirve para `loader.path`

**Qué pasó:** al desplegar en una instalación de core customizado (el caso de §6.6) con
`-Dloader.path=/ServidorOXP/lib/OXP.jar,...`, la app no arrancó:

```
java.lang.IllegalStateException: Error processing condition on ...UserDetailsServiceAutoConfiguration
...
Caused by: java.lang.SecurityException: class "javax.servlet.DispatcherType"'s signer information does not
match signer information of other classes in the same package
```

El mismo error aparece también con `javax.annotation.Nonnull`.

**Por qué:** en un servidor instalado hay dos `OXP.jar`, y no son lo mismo:

| | `lib/OXP.jar.default` | `lib/OXP.jar` |
|---|---|---|
| Qué es | El artefacto del build del core: lo que publica el CI y lo que copia un despliegue | Lo que se rearma encima al instalar, con lo que agregan los componentes |
| En el caso verificado | 32 MB, sin firma, sólo clases de Libertya y de la customización | 54 MB, firmado con `LIBERTYA`, con servlet-api 2.x, jsr305, slf4j, Jackson, Guava, Jetty y clientes de AFIP adentro |

Las entradas de `loader.path` van delante de `BOOT-INF/lib` (`docs/planes/plan-endpoint-generico.md` §4), así que
esas librerías le ganan a las de Spring Boot. La JVM no admite que las clases de un mismo paquete tengan firmas
distintas: `javax.servlet` viene firmado en el jar instalado y sin firmar en `tomcat-embed-core`, y la app no
arranca. Aunque se le quitaran las firmas, chocarían igual las versiones viejas de slf4j y Jackson. Las clases
de core de los dos jars coinciden salvo una, que no está identificada.

Las pruebas de §6.6 no lo detectaron porque se hicieron con un `OXP.jar` de release, que es el limpio. Se descartó
el `Class-Path:` del manifest: el jar instalado no lo tiene.

**Qué hacer:** poner en `loader.path` el `OXP.jar.default` de la instalación, mediante un symlink cuyo nombre
termine en `.jar`. `PropertiesLauncher` descarta sin avisar las entradas que no terminan en `.jar` o `.zip`
(verificado en su bytecode), así que poner el `.default` directo no funciona:

```bash
mkdir -p /lyrestapi/libs/core-instancia
ln -s /ServidorOXP/lib/OXP.jar.default /lyrestapi/libs/core-instancia/OXP.jar
# -Dloader.path=/lyrestapi/libs/core-instancia/OXP.jar,/lyrestapi/libs/JasperReports-ngroovy.jar
```

El symlink sigue los despliegues del core sin tocar lyrestapi. Verificado el 2026-11-05: con esa configuración la
app arrancó y las pruebas funcionales de las liquidaciones de tarjetas dieron bien. El chequeo previo está en §5.

**Límite:** en el caso verificado el código propio está en el build del core (un fork), así que el `.default` lo
trae. Si la customización es un componente que el instalador mezcla en `lib/OXP.jar`, el `.default` **no** tiene sus
clases y el instalado no se puede usar. Ese caso está abierto: `docs/PENDIENTES.md` P6.

### 6.8 2026-11-10 — lyrestapi usa `MRole.getRecordWhere()`, que el core hizo público en `0062d41b`

**Qué cambió en el core:** el commit `0062d41b` (2026-11-10) cambia la visibilidad de
`MRole.getRecordWhere(int, String)` de `private` a `public`. Ese método arma la cláusula `WHERE` con las
restricciones por registro del rol (`AD_Record_Access`: registros incluidos o excluidos) y los bloqueos privados
del usuario (`MPrivateAccess`). Ningún release lo incluye todavía (`git tag --contains` vacío): solo `dev`. No toca
el esquema.

**Qué cambió en lyrestapi:** `RecordAccessFilter` (commit `bae6c00`, 2026-11-10) lo usa para que la API respete
las mismas restricciones por registro que el ERP. Lo llaman `ClientOrgAuth` (lectura por id y modificación de
registros existentes), `AbstractRepository.filterByRole` (listados y conteos) y `NativeReportGenerator`. Solo
corre cuando el token trae rol (los que emite `POST /token/context`). Con un token sin rol, el de `POST /token`, no
se llama.

**Cómo se manifiesta:**

- **Al compilar** con un core anterior: `getRecordWhere(int,java.lang.String) has private access in
  org.openXpertya.model.MRole`.
- **En un despliegue normal** (core embebido): nada.
- **Con el `OXP.jar` de la instancia en `loader.path`** y ese jar sin `0062d41b`: la app arranca, pero toda
  petición con un token con rol que pase por los caminos de arriba responde **500** (`IllegalAccessError`, que es
  un `Error` y los controllers no lo atrapan). A diferencia de §6.1 y §6.5, no son unos pocos endpoints: es casi
  toda la API para esos tokens. Deducido del código, sin ejecutar: no había un `OXP.jar` sin el commit a mano.

**Qué hacer:** compilar con un core que incluya `0062d41b` (hoy, `dev`). Para una instancia que use su propio
`OXP.jar`, construirlo sobre un core que lo incluya. Chequeo: §5, paso 1.

### 6.9 2026-11-03 — El core `dev` vuelve a cambiar el esquema sin cambiar `DB_VERSION`

**Qué cambió en el core:** del 2026-11-03 al 2026-11-13, el `preinstall_from_26.09` de `dev` sumó columnas
(`C_AllocationHdr.ExchangeRate` en `b558b617`, `GL_Journal.C_AllocationHdr_ID` en `fe7c3801`), funciones con la tasa
de cambio propia de los pagos (`e17ac0a6`) y cambios en `currencyrate` y en la vista `c_alldocumentscc_v`. Es la
tasa de cambio propia en recibos, órdenes de pago y facturas de proveedor. El `DB_VERSION` de `dev` sigue en
`28-08-2026`, el mismo que `v26.09`.

**Qué cambió en lyrestapi:** nada. Es el caso 2 de §3 (core embebido más nuevo que la base), con una trampa:
`SELECT version FROM AD_System` da `28-08-2026` tanto en una base 26.09 de release como en una que ya corrió el
`preinstall` de `dev`, así que el chequeo 4 de §5 no alcanza para distinguirlas.

**Cómo se manifiesta:** con un lyrestapi que embebe un core `dev` del 2026-11-03 en adelante (por ejemplo
`20261113-1455`) contra una base 26.09 de release, pueden fallar en runtime las operaciones que tocan lo nuevo:
recibos, órdenes de pago, diferencia de cambio y cuenta corriente. No verificado: es lo que predice §3.

**Qué hacer:** antes de desplegar, confirmar que la base corrió el `preinstall` del core embebido. Chequeo: §5,
paso 4, la consulta de columnas.

### 6.10 2026-12-15 — `POST /v1.0/sales` depende del comportamiento interno del core y no corre con un core de otra rama

**Qué cambió en el core:** nada nuevo. El endpoint usa `MOrder.setSkipManualGeneralDiscount` y
`MOrderLine.setSkipManualGeneralDiscount`, que entraron en el core público con `46b35769` (2021-12-20, refactor del
cálculo de percepciones). `git tag --contains` da `v25.0` en adelante; el repo no tiene tags anteriores. No toca el
esquema. La tabla de §4 no cambia.

**Qué cambió en lyrestapi:** `SaleService` (rama `ventas`, desde `a093d5a`) registra una venta ya facturada en otro
sistema sin que Libertya recalcule los importes. Para eso reproduce lo que hace el TPV de escritorio con métodos
internos del core: modo TPV en pedido y factura, `setSkipManualGeneralDiscount` en el pedido (sin él, el pedido del
core público recalcula los impuestos aunque esté en modo TPV), `C_OrderTax` y `C_InvoiceTax` cargados a mano,
`skipAfterAndBeforeSave` y número manual. Diseño y evidencia: `docs/planes/plan-ventas.md`.

**Cómo se manifiesta:**

- **Al compilar con el core público:** nada.
- **Al actualizar el core embebido:** si el core cambia cómo calcula o completa pedidos y facturas, `SaleService`
  puede dejar de dar los importes autorizados. `verifyInvoice` controla la factura completada (número, neto, total,
  cada impuesto y caja diaria) y, si no da, deshace todo y responde `409`: no quedan facturas mal, pero la venta deja
  de funcionar. Solo los tests lo detectan antes de que llegue a una instalación.
- **Con el `OXP.jar` de un core de otra rama en `loader.path` (§6.6):** en un fork separado antes de 2021-12 no
  existen esos dos métodos, así que toda venta responde **500** (`NoSuchMethodError` al crear el pedido). La
  transacción se deshace y no queda nada creado; el resto de la API no se ve afectado. En ese fork el método ni
  siquiera hace falta: su `MOrder.calculateTaxTotal` no recalcula con el modo TPV solo (sale con `isTPVInstance()`),
  mientras que el del core público pide además `isSkipManualGeneralDiscount()`. Pero aunque se salteara esa llamada,
  el resultado no sería el mismo: en el fork verificado, `MInvoiceLine.setLineNetAmt` redondea con `HALF_UP` y no con
  `HALF_DOWN`, y el control de precio unitario de `SaleService.unitPrice` sigue al core público. Verificado el
  2026-12-15 con `javap` sobre el `OXP.jar` de un core de ese tipo (faltan los dos métodos; los de `MInvoice` están) y
  con su código fuente. La venta no se ejecutó con ese core.
- **Provincia en el remito:** desde `50b5d124` (2026-06-19, primer release `v26.09`), `MInOut.beforeSave` del core
  público exige `C_Region_ID` en la dirección del cliente cuando su país tiene provincias. `SaleService` controla lo
  mismo antes de crear nada, con cualquier core. Con un core público anterior a 26.09, o con un fork sin ese control,
  el endpoint es más estricto que el core: responde `409 Configuracion: …` a una venta que el core aceptaría. Es a
  propósito, para que el endpoint se comporte igual en todas las instalaciones.

**Qué hacer:**

- **Después de cambiar el core embebido**, correr los tests de ventas antes de armar el jar (§5, paso 1b).
- **Con un `OXP.jar` de instancia en `loader.path`**, el chequeo del paso 1 sobre ese jar dice si el endpoint puede
  correr. Si falla, `POST /sales` no está soportado en esa instalación: adaptarlo a su core es un desarrollo aparte, y
  hay que probarlo contra su base.
- **Si se encara para un core de otra rama**, lo que se sabe hoy (verificado contra el fuente y el `OXP.jar` del fork
  y contra una copia de desarrollo de su base; nada ejecutado):
  1. **Pedido:** llamar a `setSkipManualGeneralDiscount` solo si el método existe. En el fork alcanza con el modo TPV.
  2. **Precio unitario:** que `SaleService.unitPrice` siga el redondeo del neto de línea de ese core. Si no, en un
     empate de redondeo la factura da otro neto que el pedido y la venta responde `409` (se deshace, pero se rechaza
     una venta válida).
  3. **Fechas del pedido:** en la instalación verificada, un plugin propio (paquete de sucursales, activo en
     `AD_PLUGIN`, con su clase dentro del `OXP.jar` de la instalación y también del `.default`) pone en su
     `preBeforeSave` la fecha de hoy en `DateOrdered`, `DateAcct`, `DatePromised` y `DatePrinted` de todo pedido de
     venta. El pedido quedaría con otra fecha que la factura y el remito. Hay que decidir si se acepta o cómo evitarlo.
  4. **Provincia:** decidir si se mantiene el control previo, porque el remito de ese core no la exige.
  5. **Lo que no se revisó:** los demás plugins y ModelValidators de la instalación.
  6. **Prueba:** contra una base de la instalación con domicilios reales. La copia de desarrollo verificada casi no
     tiene `C_Location`, así que no alcanza para el caso completo.

---

## 7. Plantilla para una entrada nueva

```markdown
### 6.N AAAA-MM-DD — <qué empezó a usar lyrestapi, o qué cambió en el core>

**Qué cambió en el core:** commit `<hash>` (fecha), primer release que lo incluye (o "ninguno todavía").
¿Toca el esquema de la base? (`preinstall`, diccionario)

**Qué cambió en lyrestapi:** commit(s) `<hash>`, clases y endpoints afectados.

**Cómo se manifiesta:** al compilar / en un despliegue normal / con el `OXP.jar` de la instancia en
`loader.path`.

**Qué hacer:** versión mínima de core, y el chequeo que se suma a §5.
```
