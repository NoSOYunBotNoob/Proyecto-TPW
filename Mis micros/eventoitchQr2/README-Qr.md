## Ejecutar esta copia con Railway

Configura `DB_PASSWORD` con la contraseña de MySQL en el entorno de ejecución.
`DB_USERNAME` usa `root` por defecto y `DB_URL` apunta al esquema propio
en Railway. Al arrancar, Hibernate valida que las tablas propias ya existan.

Las consultas a Eventos, Espacios y Usuarios que necesita cada copia se hacen
por JDBC en sus esquemas del mismo servidor. El usuario de MySQL debe tener
permiso de lectura en los esquemas consultados.

Para el flujo entre las tres copias, inicia Eureka (por defecto en el puerto
9099), Inscripciones2 (9091), Agenda2 (9092) y Qr2 (9093). Agenda2 y Qr2 se
comunican con las otras copias por sus nombres con sufijo `2`. Si ejecutas
las versiones originales al mismo tiempo, configura puertos distintos.

Antes de arrancar estas copias, aplica la migración
`Migracion_Agendas_Inscripciones_Qr2.sql` en MySQL con los servicios detenidos.
Revisa duplicados de asistencia antes de aplicar el índice único. Solo Asistencia
escribe su tabla. QR registra la entrada por HTTP con `ASISTENCIA_URL`
(`http://localhost:8088` por defecto).

Asistencia consulta las sesiones de la agenda asignada al alumno. Los valores
predeterminados de `AGENDA_URL` e `INSCRIPCIONES_URL` son
`http://localhost:9092` y `http://localhost:9091`, respectivamente.

Para usar Eureka, configura la misma URL del registro en todos los servicios.
Deja vacía `microservicios.asistencia.url` en QR para descubrir Asistencia.
Eventos apunta a Agenda con `AGENDA_URL` (por defecto `http://localhost:9092`).

La cancelacion global usa PUT /api/agenda/evento/{id}/cancelar.
La suspension temporal asigna POSPUESTO a la sesion en Agenda.

El escaneo empieza en `POST /api/qr/validar` o `POST /api/qr/escanear`.
QR valida la sesión y la inscripción, y llama `POST /api/asistencia`. Si recibe
un 409 y encuentra la asistencia confirmada de esa inscripción y fecha,
devuelve el registro original con `registradaAhora: false`.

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

## Rutas de QR2

`POST /api/qr` y `PUT /api/qr/{id}` reciben `agendaId` y `fechaEvento`.
`POST /api/qr/validar` recibe `token` y `estudianteId` y devuelve la asistencia.
`GET /api/qr/{id}/imagen` devuelve el PNG.
Para agendas anteriores a la migración, `POST /api/qr/eventos/{eventoId}/generar`
crea los QR por agenda y día para las sesiones reservadas. El escaneo de un
token histórico sin agenda devuelve HTTP 410.
