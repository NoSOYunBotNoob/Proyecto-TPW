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

## Ampliar una agenda con inscripciones (2026-11-25)

PUT /api/agenda/{id} permite ampliar fechaFin conservando fechaInicio y la agenda
RESERVADO. Los nuevos días deben ser futuros. El horario del body se aplica a las
sesiones nuevas; las existentes conservan ID, revisión, fecha, horario, estado y
asistencias. No se reactiva una sesión POSPUESTO al ampliar el rango.

No enviar espacioId al crear o actualizar: se obtiene de Eventos. El dato continúa
en las respuestas para consultar la ocupación. Un cambio de espacio en Eventos
que no coincida con la agenda requiere revisar su programación antes de ampliarla.

Inscripciones obtiene el plan de ampliación bajo su cerrojo compartido y valida
los horarios de todos los alumnos confirmados. Agenda comprueba solapamientos
con sesiones RESERVADO o BLOQUEADO en el espacio del evento. Si cualquier nuevo
día está ocupado, se revierte toda la ampliación, incluidos avisos y solicitudes QR.
Los alumnos en espera siguen sujetos a validación de horario al ser promovidos.

Ejemplo de body para PUT /api/agenda/26 (sin espacioId):

```json
{
  "eventoId": 11,
  "fechaInicio": "2026-11-25",
  "fechaFin": "2026-11-26",
  "horaInicio": "14:00:00",
  "horaFin": "15:00:00",
  "estadoDisponibilidad": "RESERVADO",
  "publicada": true,
  "inscripcionInicio": "2026-11-25T00:00:00",
  "inscripcionFin": "2026-11-26T23:59:59"
}
```

Asistencia incluye las nuevas sesiones en su resumen y recalcula porcentaje y huella.
Una asistencia de dos sesiones requeridas equivale al 50 %. Constancias exige 100 %,
fin de todas las sesiones y cero registros por revisar. Una constancia anterior cuya
huella cambie necesita nueva emisión, incluso si el alumno vuelve a completar el 100 %.
No se requieren migraciones adicionales en Asistencia ni Constancias para esta ampliación.

Reiniciar Agenda e Inscripciones con ambas versiones actualizadas. No hay migración
SQL adicional por este cambio. La ruta interna prever-ampliacion requiere identidad
de Inscripciones y X-Coordinacion, igual que las escrituras coordinadas.