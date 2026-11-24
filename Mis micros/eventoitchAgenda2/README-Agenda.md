## Ejecutar esta copia con Railway

Configura `DB_PASSWORD` con la contraseña de MySQL en el entorno de ejecución.
`DB_USERNAME` usa `root` por defecto y `DB_URL` apunta al esquema propio
en Railway. Al arrancar, Hibernate valida que las tablas propias ya existan.

Agenda consulta Eventos por HTTP con EVENTOS_URL (http://localhost:8083 por defecto). Agenda consulta Espacios e Inscripciones mediante clientes HTTP.

Para el flujo entre las tres copias, inicia Eureka (por defecto en el puerto
9099), Inscripciones2 (9091), Agenda2 (9092) y Qr2 (9093). Agenda2 y Qr2 se
comunican con las otras copias por sus nombres con sufijo `2`. Si ejecutas
las versiones originales al mismo tiempo, configura puertos distintos.

Antes de arrancar estas copias, aplica la migración
`Migracion_Agendas_Inscripciones_Qr2.sql` en MySQL con los servicios detenidos.
Revisa duplicados de asistencia antes de aplicar el índice único. La cuenta
debe poder consultar las tablas de Agenda e Inscripciones de la misma
instancia y Qr2 necesita permisos de lectura, inserción y actualización en
`asistencia_db.asistencia`.

Con Agenda detenida, aplica [unificar_columnas_agenda.sql](sql/unificar_columnas_agenda.sql)
sobre el esquema de Agenda antes de iniciar esta versión. El script completa las fechas
faltantes con la fecha histórica, elimina esa columna de agenda y renombra las columnas
de la cola QR conservando sus datos. Si el esquema tiene variantes adicionales como
fechaInicio o idEvento, compara sus valores con las columnas oficiales antes de retirarlas.


Para probar el flujo, usa las colecciones Postman de las copias.

1. Crea una reserva en Agenda2 con `publicada: true`,
   `inscripcionInicio` e `inscripcionFin` en hora de Ciudad de México.
   Usa el `id` devuelto como `agendaId` en las siguientes solicitudes.
2. Envía `agendaId` y `estudianteId` a `POST /api/inscripciones`. El cupo
   total por evento sale de la capacidad del espacio. Las inscripciones
   históricas sin agenda requieren asignación explícita; puedes asignarla
   con `PUT /api/inscripciones/{id}` mientras la agenda esté abierta,
   siempre que el horario sea compatible.
3. Consulta `GET /api/qr/agendas/{agendaId}`. Si todavía no existe el QR,
   créalo con `POST /api/qr` enviando `agendaId` y `fechaEvento`.
   Los QR históricos sin agenda requieren regeneración.
4. Escanea durante el horario de la sesión. Repite el escaneo para
   comprobar que conserva la asistencia y devuelve `registradaAhora: false`.

## Referencia de la versión original

Los perfiles `soporte` y `equipo` descritos en las notas históricas ya no
forman parte de esta copia.

# Agenda con rango y sesiones diarias

En `POST /api/agenda`, envía `eventoId` para identificar el evento. Agenda
obtiene el espacio asignado al evento y lo usa para validar disponibilidad y
traslapes. La respuesta incluye `espacioId`.

La API usa fechas inclusivas. Cada día tiene una sesión que se puede cancelar
individualmente. Los ajustes de una sesion conservan las inscripciones existentes. Cerrar una
convocatoria con `publicada: false` conserva la reserva del espacio.

[Guia completa, migracion y ejemplos de POST/PUT](../eventoitchSoporte/README-Flujo-Diario.md).

PUT /api/agenda/{id}/sesiones/{fechaOriginal} cambia solo esa sesion. DELETE en esa ruta la cancela definitivamente. Para posponer, use PUT con estadoDisponibilidad=POSPUESTO. El PUT general conserva excepciones de dias que sigan en el rango.
GET /api/agenda/sesiones?eventoId=1 devuelve solo sesiones efectivas reservadas para QR y Asistencia.
La generacion de QR es asincrona con solicitudes persistidas y reintentos configurables.

### Suspensión por clima

Clima puede consultar las sesiones vigentes de la fecha afectada con
`GET /api/agenda/sesiones?eventoId={eventoId}&fecha={fechaEfectiva}`. Después usa
el `agendaId` y la `fechaOriginal` de la sesión afectada para solicitar su suspensión con
`DELETE /api/agenda/{agendaId}/sesiones/{fechaOriginal}`. El resto de la agenda
sigue vigente. Para reubicar esa misma sesión, usa
`PUT /api/agenda/{agendaId}/sesiones/{fechaOriginal}` con la nueva fecha y horario.
La fecha original sigue identificando la sesión y la nueva fecha es la que
consultan QR y Asistencia. La reprogramacion conserva las inscripciones y valida la ocupacion del espacio.

POSPUESTO se asigna con PUT de la sesión y conserva la sesión pendiente de nueva fecha.
CANCELADO indica cancelación definitiva. Asistencia excluye CANCELADO del total requerido
y conserva POSPUESTO en el total requerido hasta resolverlo. Las sesiones pospuestas impiden certificar. Al reprogramar se asigna RESERVADO.
La cancelación global se solicita en PUT /api/agenda/evento/{eventoId}/cancelar
y se confirma en una transacción local de Agenda.
Aplicar sql/sesiones_pospuestas.sql antes de iniciar esta versión.