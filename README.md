# Viajes con combinaciones

`GET /api/combined-trips?origin=1&destination=2&date=2026-11-06&time=08:00`
busca viajes directos y con combinaciones en los horarios SQL, sin consultar Neo4j.
`origin` y `destination` son IDs de muelles. La fecha determina el día de
disponibilidad (`L`, `M`, `X`, `J`, `V`, `S`, `D`).

Parámetros opcionales: `minTransferMinutes` (0–180, por defecto 10),
`maxTransfers` (0–3, por defecto 2) y `limit` (1–100, por defecto 20).
Los resultados están ordenados por hora de llegada y luego por cantidad de
transbordos. Solo se transborda en un mismo muelle `PUBLIC` o `COMMUNITY`;
no se calculan caminatas ni viajes que crucen medianoche. No hay un límite
máximo de espera entre tramos.

Para las mismas rutas y las mismas pasadas por origen y destino, se muestra
una sola opción: la que usa los primeros transbordos viables, ordenados por
hora de llegada al muelle de cada transbordo. Si hay empate, se desempata de
forma determinista por los identificadores de horarios. El límite se aplica
después de eliminar estas opciones duplicadas.

Cada resultado incluye horarios, duración en minutos, cantidad de transbordos,
`legs` con los datos de cada tramo y `connectionUncertain`, que indica una
demora informada antes de un transbordo. Se excluyen operaciones canceladas.
Los demás estados de operación y marea se incluyen sin asumir que una demora
tenga duración conocida. Si se fuerza un recorrido distinto del esperado,
se devuelve ese recorrido con estado de marea `UNKNOWN`.
Para dibujar un tramo se puede consultar el endpoint existente
`POST /routes/{routeId}/geometry` con los IDs de los muelles del tramo.

Cada ruta representa una única salida del ramal; las rutas de un mismo ramal
son recorridos alternativos. Como el modelo no tiene secuencia de paradas, los
horarios se relacionan por orden de hora, como en `/api/next-trips`. Las
pasadas por el mismo muelle a distintas horas se conservan como opciones
distintas en origen o destino. Los feriados no se infieren del calendario.

# Autenticación

`POST /api/login` con `{"email":"...","password":"..."}` devuelve
`{"token":"...","user":{"id":1,"email":"...","permissions":["..."]}}`. El token
dura 24 h y se firma con `JWT_SECRET` (base64, al menos 256 bits, definida en `.env`).
Si falta, la API usa una clave aleatoria y los tokens dejan de valer al reiniciar.
Un login fallido responde 401; después de 5 fallos en 15 minutos para el mismo
email e IP responde 429 hasta que pase la ventana.

Sin token se pueden hacer todas las lecturas `GET` públicas (horarios, muelles,
búsqueda de viajes, etc.) y `POST /routes/{routeId}/geometry`. Las lecturas de
`/api/users/**` y `/backups/**`, y cualquier escritura, requieren un token válido;
sin él responden 401 con `{"error":"Unauthorized"}`, y sin el permiso necesario
403 con `{"error":"Forbidden"}`.

Un token Bearer inválido o vencido no corta la petición: se trata como anónima.
Así una app con un token vencido sigue pudiendo consultar horarios, y los endpoints
protegidos responden 401.

`POST /api/signup` requiere `User.Manage` y una contraseña de al menos 8 caracteres.
Para asignar o quitar permisos (`/api/users/{email}/permissions`) hace falta
`Role.Manage`; nadie puede cambiar sus propios permisos (403) y el permiso tiene que
existir en la tabla `roles` (si no, 400).

# Tests

`.\gradlew.bat test` ejecuta las pruebas aisladas sin iniciar bases de datos.
Para ejecutar además las pruebas de integración, iniciar Docker Desktop y ejecutar
`.\gradlew.bat integrationTest`. Esta tarea crea contenedores descartables de
PostgreSQL y Neo4j, con puertos asignados automáticamente y datos de prueba;
no usa el `docker-compose.yaml` del proyecto ni las bases configuradas para la aplicación.
La sincronización de mareas se sustituye por un mock durante estas pruebas.

# Sinónimos de muelles

`GET /api/docks/search/findNearby` busca palabras en el nombre del muelle,
la vía, su categoría y los sinónimos, sin distinguir mayúsculas ni tildes.
Cada resultado incluye `synonyms` con los IDs y nombres completos.

`GET /api/docks/{dockId}/synonyms` lista los sinónimos. Para agregarlos se usa
`POST` a la misma URL con `{"synonym":"salita capitán"}`; para eliminarlos
permanentemente se usa `DELETE /api/docks/{dockId}/synonyms/{synonymId}`.
Ambas modificaciones requieren `Dock.Manage`.

En bases existentes, aplicar `src/main/resources/db/migration/dock-synonyms.sql`
antes de desplegar la búsqueda. El proyecto no ejecuta automáticamente estos
scripts de migración.
