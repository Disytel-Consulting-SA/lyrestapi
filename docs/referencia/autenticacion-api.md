# Autenticación y selección de contexto

## Integraciones tradicionales

Enviar POST /token con los headers username, password, clientid y orgid.
La respuesta exitosa (HTTP 200) contiene el texto `Bearer <JWT>`, utilizable
directamente como header Authorization. No se requiere roleid ni una selección
posterior de perfil. Los permisos propios de cada endpoint siguen vigentes.

Se conserva primero la búsqueda histórica del usuario en su compañía y
organización. Si no coincide, se admite un contexto adicional únicamente si
las credenciales identifican inequívocamente un usuario activo con un perfil
activo autorizado para esa compañía y organización. Se reutilizan las reglas
de organizaciones de CORE. No se selecciona automáticamente ningún perfil.

El header roleid es opcional; si se informa, se valida su asignación al contexto.
El header expirationminutes permite solicitar una vigencia positiva limitada
por la configuración del servidor. Credenciales o contexto rechazados: 403;
identificadores numéricos inválidos: 400.

## Dynamic UI

1. POST /token/options, sin Bearer, con username y password en headers.
   Devuelve HTTP 200 y un arreglo de compañías con sus organizaciones autorizadas:
   ```json
   [{"ad_client_id":1010016,"name":"Libertya","organizations":[{"ad_org_id":0,"name":"*"}]}]
   ```
   No emite token. Sin opciones autorizadas: 403; headers obligatorios ausentes: 400.
2. POST /token con los cuatro headers tradicionales y
   `contextselectionrequired: true`. Se valida el contexto mediante perfiles
   asignados. El JWT inicial contiene contextSelectionRequired=true, sin roleID.
   Un roleid enviado en este paso se ignora.
3. GET /v1.0/roleoptions con Authorization: Bearer <JWT inicial>.
   Devuelve perfiles autorizados para la identidad, compañía y organización
   del JWT, como objetos con ad_role_id y name.
4. POST /token/context con Authorization y el header roleid seleccionado.
   Devuelve HTTP 200 con un nuevo Bearer, roleID y el mismo usuario, compañía,
   organización y vencimiento. Un perfil no autorizado devuelve 400;
   un contexto de autenticación rechazado devuelve 403.

El JWT restringido solo permite GET /v1.0/roleoptions y POST /token/context
entre las rutas autenticadas; las operaciones de negocio devuelven 403.
El JWT contextual permite operar según los controles de cada endpoint.
Puede solicitarse otro perfil autorizado sin volver a enviar la contraseña.

## Validación y compatibilidad

Los tokens tradicionales emitidos mediante la búsqueda histórica conservan
su estructura y la validación opcional security.access.validate.user.
Los emitidos mediante la autorización ampliada incorporan el claim interno
multiClientAuthorized=true: no restringe rutas ni exige seleccionar perfil,
pero obliga a revalidar identidad activa y acceso al contexto al resolver
UserInfo, incluso si la validación opcional está desactivada.
Los tokens con perfil o selección pendiente también revalidan su autorización.
Los claims internos no son parámetros que deba proporcionar el integrador.

Utilizar HTTPS y no registrar contraseñas ni tokens. La selección de compañía
y organización es común a la sesión del frontend; la selección de perfil
por pestaña es responsabilidad del frontend, no una sesión del servidor.

## Evidencia funcional

Sobre el commit ebac5e5 se confirmaron compilación, emisión y uso de JWT
tradicional multicompañía, GET y PUT sin perfil, bloqueo de operaciones con
JWT restringido, recuperación y selección de perfiles y rechazo de contextos
y credenciales inválidos. No constituye una certificación de todos los endpoints.
