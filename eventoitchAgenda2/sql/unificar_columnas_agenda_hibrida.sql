-- MySQL 8+. Seleccionar la base que usa Agenda y detener sus instancias.
-- Este script corresponde a la tabla híbrida que tiene las nueve columnas adicionales.
SELECT DATABASE() AS esquema_actual, @@hostname AS servidor, @@port AS puerto;

-- Si aparecen filas, comparar los valores antes de repetir la migración.
-- LIBERADO y estatus requieren revisión porque su significado no se deduce del esquema.
SET @agenda_conflictos = NULL;
DROP TEMPORARY TABLE IF EXISTS agenda_conflictos_columnas;
CREATE TEMPORARY TABLE agenda_conflictos_columnas AS
SELECT id,
       fecha_inicio, fechaInicio, fecha_fin, fechaFin, fecha,
       evento_id, idEvento, espacio_id, idEspacio,
       hora_inicio, horaInicio, hora_fin, horaFin,
       estado_disponibilidad, estadoDisponibilidad, estatus, totalDias
FROM agenda
WHERE (fecha_inicio IS NOT NULL AND fechaInicio IS NOT NULL AND fecha_inicio <> fechaInicio)
   OR (fecha_fin IS NOT NULL AND fechaFin IS NOT NULL AND fecha_fin <> fechaFin)
   OR (idEvento IS NOT NULL AND evento_id <> idEvento)
   OR (idEspacio IS NOT NULL AND espacio_id <> idEspacio)
   OR (horaInicio IS NOT NULL AND hora_inicio <> horaInicio)
   OR (horaFin IS NOT NULL AND hora_fin <> horaFin)
   OR (estadoDisponibilidad IS NOT NULL
       AND CAST(estado_disponibilidad AS CHAR) <> CAST(estadoDisponibilidad AS CHAR))
   OR estatus IS NOT NULL
   OR (totalDias IS NOT NULL AND totalDias <>
       DATEDIFF(COALESCE(fecha_fin, fechaFin, fecha), COALESCE(fecha_inicio, fechaInicio, fecha)) + 1)
   OR COALESCE(fecha_fin, fechaFin, fecha) < COALESCE(fecha_inicio, fechaInicio, fecha);

SELECT * FROM agenda_conflictos_columnas ORDER BY id;
SET @agenda_conflictos = (SELECT COUNT(*) FROM agenda_conflictos_columnas);
SELECT IF(@agenda_conflictos = 0, 'Se puede unificar la tabla agenda',
          'Migracion detenida: revisar las filas listadas') AS resultado,
       @agenda_conflictos AS filas_en_conflicto;

-- Las dos operaciones dependen de la misma comprobación.
UPDATE agenda
SET fecha_inicio = COALESCE(fecha_inicio, fechaInicio, fecha),
    fecha_fin = COALESCE(fecha_fin, fechaFin, fecha)
WHERE @agenda_conflictos = 0 AND (fecha_inicio IS NULL OR fecha_fin IS NULL);

SET @agenda_sql = IF(@agenda_conflictos = 0,
    'ALTER TABLE agenda
       MODIFY COLUMN fecha_inicio DATE NOT NULL,
       MODIFY COLUMN fecha_fin DATE NOT NULL,
       DROP COLUMN fecha,
       DROP COLUMN estadoDisponibilidad,
       DROP COLUMN estatus,
       DROP COLUMN fechaFin,
       DROP COLUMN fechaInicio,
       DROP COLUMN horaFin,
       DROP COLUMN horaInicio,
       DROP COLUMN idEspacio,
       DROP COLUMN idEvento,
       DROP COLUMN totalDias',
    'DO 0');
PREPARE agenda_migracion FROM @agenda_sql;
EXECUTE agenda_migracion;
DEALLOCATE PREPARE agenda_migracion;
DROP TEMPORARY TABLE agenda_conflictos_columnas;

SHOW COLUMNS FROM agenda;
