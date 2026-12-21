# Creación de rutas e itinerarios

Para una base de datos PostgreSQL existente, antes de usar la creación de rutas
sin itinerario ejecutar una vez
`src/main/resources/db/migration/route-itinerary-nullable.sql`. Hibernate crea
la columna como nullable en bases nuevas; `ddl-auto=update` no garantiza quitar
una restricción NOT NULL existente. El proyecto no ejecuta esta migración
automáticamente.

`POST /api/routes/without-itinerary` requiere `Route.Manage` y un JSON con
`name`, `description`, `branchId` y `original` (booleano, por defecto false).
Crea la ruta sin itinerario ni horarios y devuelve 201 con sus datos.

`POST /api/routes/{routeId}/itineraries?useBranchStartTime=true` requiere
`Itinerary.Manage` y `Stopover.Manage`. Crea un itinerario independiente sin
cambiar la asociación de la ruta. Su nombre y descripción se copian de la ruta.
La respuesta 201 incluye el muelle inicial y las escalas, con `distance` en
segundos desde el inicio. La fecha y hora no se guardan en el itinerario.

El parámetro es opcional y por defecto es true. En ese caso se usa el muelle y
la hora de salida del ramal como origen; los horarios anteriores se rechazan.
Si un horario coincide con el origen en muelle y hora, no se duplica como
escala. Los intervalos que no sean segundos enteros se rechazan. Si es false,
el horario más temprano de la ruta es el origen y se
requiere al menos un horario. Como los horarios no incluyen fecha, no se puede
inferir con certeza si un recorrido cruza la medianoche.
