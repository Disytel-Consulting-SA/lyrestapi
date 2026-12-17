# Selector de combinaciones contables

Los campos de referencia semántica `account` conservan el endpoint histórico
`/v1.0/validcombinations`. El selector dinámico agrega una consulta no destructiva:

```
GET /v1.0/validcombinations/schema?schemaId=1010016&combinationId=1034364
```

Ambos parámetros son opcionales. Orden de resolución: esquema explícito del
registro/ventana, esquema de la combinación existente, esquema primario de la
compañía autenticada. La traducción se resuelve igual que en el schema de ventanas.

El backend devuelve:

- `schema_id`, `name`: esquema resuelto.
- `dimensions`: campos activos del esquema en orden de CORE; su referencia
  semántica y endpoint provienen de la ventana de combinaciones (153).
  La obligatoriedad corresponde al elemento del esquema.
- `text_fields`: combinación y alias cuando el esquema lo habilita.
- `context_values`: contexto para resolver los lookups de las dimensiones.
- `search_filter`: filtro base para GET de combinaciones activas, completamente
  calificadas y del esquema/compañía resueltos.
- `current_record`: combinación actual, incluso si no está completamente
  calificada, o null.

La consulta respeta la compañía y los permisos de lectura del rol. El filtro
base no reemplaza el control de acceso del endpoint existente. No modifica
CORE ni el CRUD previo. El controlador tiene su propio mapping Spring, con
contrato OpenAPI separado, sin editar los stubs autogenerados.

## Pruebas funcionales y de regresión

1. Abrir Esquema Contable / CG, editar y abrir una cuenta asignada (por ejemplo
   SuspenseBalancing_Acct). La combinación actual debe aparecer aunque
   IsFullyQualified sea N; se deben recuperar sus dimensiones.
2. Buscar por combinación (prefijo, sin distinguir mayúsculas) o por dimensiones.
   Limpiar y buscar sin criterios para listar las combinaciones calificadas.
   Verificar paginación, selección, doble clic, Aceptar y Cancelar.
3. Verificar que no se modifica el campo padre al cancelar, que Aceptar cambia
   solamente su ID local y que guardar el registro utiliza el CRUD habitual.
   Organización 0 es un valor de dimensión válido, no un filtro vacío.
4. Probar en otras tablas con referencia account; al no existir combinación ni
   esquema en contexto debe usarse el esquema primario de la compañía.
5. Probar con otra compañía y un rol sin acceso al esquema/ventana: no deben
   obtenerse metadatos ni combinaciones de otra compañía.
6. Campos de solo lectura, vistas ficha/grilla/lista y endpoints históricos:
   deben conservar su comportamiento.

Esta etapa selecciona combinaciones existentes. El alta/reutilización mediante
la lógica de MAccount y el tratamiento del alias al guardar serán una etapa
separada; no se usa PUT ni DELETE desde el selector.
