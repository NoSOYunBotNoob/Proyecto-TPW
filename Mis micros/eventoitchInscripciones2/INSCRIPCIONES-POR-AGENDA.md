# Inscripciones por agenda

Un estudiante puede tener varias inscripciones del mismo evento. Cada una se
identifica por `agendaId` y `estudianteId`; repetir esa pareja devuelve 409.
Una inscripción eliminada se restaura con POST para esa misma agenda. Para
reactivar una cancelada se utiliza PUT con su ID.

Se comparan todas las sesiones reservadas de la nueva agenda con todas las
inscripciones confirmadas del estudiante, incluso las del mismo evento.
Sólo hay cruce cuando coinciden la fecha y algún intervalo de tiempo:
`inicioA < finB && inicioB < finA`. Por ejemplo, 08:00–09:00 y 11:00–12:00
son compatibles; dos agendas de 08:00–09:00 chocan. También se admiten
08:00–09:00 y 09:00–10:00, o el mismo horario en días diferentes.

La edición, reactivación y promoción desde la lista de espera vuelven a
comprobar cruces. Las solicitudes en espera no reservan horario; sólo se
confirman cuando hay cupo y su horario sigue siendo compatible. El cupo y
la cola se calculan por agenda. Cada agenda dispone de `cupoMaximo` del evento,
con posiciones de espera independientes. La conciliación automática puede
confirmar solicitudes que esperaban por el cupo global. Reiniciar Inscripciones
para aplicar este ajuste; no requiere migración SQL adicional. Los registros
históricos sin agenda requieren asignación explícita y no ocupan plazas de otras agendas.

## Aplicar el cambio

1. Publicar las versiones actualizadas de Inscripciones, QR y Asistencia.
2. Al arrancar, Inscripciones actualiza automáticamente el índice de MySQL,
   antes de que Hibernate valide las tablas. Detecta el esquema de `DB_URL`,
   conserva las filas y permite volver a arrancar sin repetir cambios.
   Si todavía falta `agenda_id`, la agrega sin asignar agendas a registros
   históricos. No requiere ejecutar SQL manual para este cambio.
   La cuenta configurada necesita permiso `ALTER` sobre su tabla. Un esquema
   ya actualizado no requiere nuevas alteraciones. Si hay duplicados por
   agenda y estudiante, el arranque falla sin eliminarlos; requieren revisión.
3. Crear las inscripciones enviando `agendaId` y `estudianteId` a
   `POST /api/inscripciones`. El evento se deriva de la agenda.

El archivo `sql/20261123_inscripciones_por_agenda.sql` se conserva como
alternativa para el administrador de la base, antes del primer arranque.
No debe ejecutarse después de la migración automática.

## Entrega al equipo

Subir las carpetas `eventoitchInscripciones2`, `eventoitchQr2` y
`asistencia/asistencia`, incluidos los archivos nuevos dentro de `src`.
Las versiones anteriores de QR y Asistencia no contemplan varias agendas.

Cada responsable conserva su `.env` privado con los datos de su base y su
identidad de backend, y ajusta las URL/IP de su despliegue. Al descargar
desde cero, hay que completar `.env.example` con esas credenciales por un
canal privado: el repositorio no incluye contraseñas ni secretos reales.
Las bases preparadas, un JDK compatible y las dependencias del servicio
siguen siendo requisitos de arranque.

Todos los servicios con base de datos requieren `DB_URL`, `DB_USERNAME`
y `DB_PASSWORD` explícitos. Cada `.env` debe indicar el host, puerto y
esquema de Railway del responsable de ese servicio; no hay conexión
predeterminada a localhost ni al Railway de otro integrante. La migración
utiliza ese mismo datasource y nunca cambia a una base local. Las bases
locales H2 y MySQL temporal se utilizan exclusivamente en las pruebas.

## Consultas e integración

- `GET /api/inscripciones?eventoId=1&estudianteId=2` devuelve todas las
  inscripciones. Se puede añadir `agendaId` para filtrar una agenda.
- `GET /api/inscripciones/buscar?eventoId=1&estudianteId=2&agendaId=10`
  devuelve una inscripción concreta. La consulta anterior sin agenda sigue
  funcionando cuando hay una sola coincidencia; devuelve 409 y solicita
  `agendaId` si hay varias, para evitar elegir una arbitrariamente.
- QR envía la agenda de su código al buscar la inscripción.
- Asistencia resume las sesiones de todas las agendas del alumno en ese
  evento y conserva la relación de cada asistencia con su inscripción.

## Verificación

Ejecutar `.\mvnw.cmd test` en Inscripciones, QR y Asistencia. Las pruebas
usan H2 y dependencias HTTP simuladas; cubren horarios separados, iguales,
parciales, consecutivos, fechas diferentes, agendas con varias sesiones,
ediciones, restauraciones, concurrencia, promociones y QR de ambas agendas.
Las pruebas `MigracionUnicidadMySqlTest` se habilitan con
`-Dtest.mysql.url=jdbc:mysql://127.0.0.1:PUERTO/` sobre un MySQL temporal
aislado, con root sin contraseña. Crean y borran únicamente sus esquemas
de prueba; no utilizan el datasource privado de la aplicación.
