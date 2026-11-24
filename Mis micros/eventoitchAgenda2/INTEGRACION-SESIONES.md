# Integración y correcciones de sesiones

## Actualización

Detener los servicios y aplicar estas migraciones antes de arrancar la nueva versión.

1. En eiagenda, aplicar sql/sesiones_pospuestas.sql si POSPUESTO todavía no existe.
2. En asistencia_db, aplicar sql/asistencia_por_sesion.sql.
3. En constancias_db, aplicar sql/constancias_revalidacion.sql.

Las dos últimas migraciones son idempotentes y conservan los registros existentes.
La migración de Constancias se detiene si hay duplicados por alumno y evento.

## Registro por sesión

QR conserva su código compartido por agenda y día. En cada escaneo identifica la
sesión reservada correspondiente a la hora actual y envía sesionId a Asistencia.
Cada alumno puede registrar una asistencia por sesión. Dos sesiones el mismo día
requieren dos registros. Repetir el escaneo de la misma sesión devuelve el original.

Asistencia devuelve totalSesiones, sesionesAsistidas, registrosPorRevisar y porcentaje.
Los campos históricos totalDias y diasAsistidos se conservan como alias de los conteos
por sesión para mantener compatibilidad con consumidores anteriores.

Las asistencias antiguas con sesion_id NULL se reconocen por fecha y hora cuando hay
una sola coincidencia. Los casos ambiguos bloquean la certificación. Para resolverlos,
usar PUT /api/asistencia/{id} con sesionId y motivoCorreccion. No se copian registros
antiguos a varias sesiones ni se eliminan datos para hacerlos coincidir.

POSPUESTO conserva la sesión requerida y bloquea la certificación. CANCELADO retira
la sesión del total. Cero sesiones requeridas no concede constancia.

## Historial y correcciones

Las sesiones iniciadas conservan fecha, horario y estado. Se permite reintentar una
operación que deja exactamente los mismos datos. Los cambios de rango generales
se bloquean si afectan una agenda que ya contiene sesiones iniciadas.

Eliminar una agenda cierra la convocatoria y cancela sus sesiones futuras, conservando
las sesiones iniciadas. GET /api/agenda/{id}/sesiones/historial incluye la programación
conservada de agendas eliminadas. Asistencia usa esta consulta.

PUT de Asistencia exige motivoCorreccion, conserva las referencias, verifica la hora
contra la sesión y registra antes/después en asistencia_correcciones.
Resolver una asistencia antigua requiere una sesión de su agenda y la misma fecha.
Las asistencias vinculadas no cambian de sesión. DELETE registra la baja administrativa.

## Coordinación con Inscripciones

Las rutas públicas de actualización, baja y cancelación de Agenda delegan en
Inscripciones. Este servicio adquiere el cerrojo global que usan altas, promociones
y cambios de inscripción. Para reprogramar comprueba los cruces con otras agendas
de los alumnos confirmados antes de enviar la operación a Agenda.

La escritura se realiza en las rutas /interno/agenda, protegidas por X-Coordinacion.
COORDINACION_TOKEN debe coincidir en Agenda e Inscripciones. El valor predeterminado
compartido es para desarrollo local y se puede sustituir mediante la variable de entorno.
Inscripciones y Agenda deben estar disponibles para modificar la programación.

Las consultas que Agenda realiza a Inscripciones durante esa operación son de lectura
y no intentan adquirir el cerrojo de coordinación. Esto evita la espera circular.

PUT /api/agenda/evento/{eventoId}/cancelar cancela todas las agendas en una transacción
local de Agenda. Si una respuesta HTTP se pierde, consultar el estado antes de reintentar.
La cancelación repetida conserva el historial.

## Constancias

La emisión exige asistencia completa, ausencia de sesiones pospuestas, fin de todas las
sesiones requeridas y registros históricos resueltos. Asistencia devuelve una huella
del resumen. Constancias la guarda y la comprueba al consultar, listar o descargar el PDF.
Si la programación o asistencia cambió, la descarga se bloquea y debe repetirse
POST /api/constancia. La reemisión conserva el folio anterior en constancia_revisiones
y genera uno nuevo. Un PDF ya descargado no se puede retirar de la computadora del alumno.

Constancias consume el contrato booleano de Eventos y sus nombres de campo actuales.
Hasta recibir Usuarios, obtiene nombre y apellidos por JDBC del mismo esquema de
Usuarios utilizado por QR e Inscripciones, con permiso de lectura para su cuenta MySQL.

## Conexiones locales

Agenda: 9092. Inscripciones: 9091. QR: 9093. Eventos: 8083. Espacios: 8082.
Asistencia: 8088. Constancias: 8090. Eureka: 9099.

Las URLs configurables de los clientes permiten despliegues en otras máquinas.
Para usar descubrimiento, las URLs deben estar vacías y todos los servicios deben
consultar el mismo registro Eureka con los nombres registrados correspondientes.
