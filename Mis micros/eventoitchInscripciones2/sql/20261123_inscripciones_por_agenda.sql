-- MySQL: ejecutar con Inscripciones detenido, antes de iniciar la nueva version.
-- Conserva todas las filas, IDs, estados e inscripciones historicas sin agenda.
-- Ejecutar una sola vez sobre el esquema de Inscripciones.

-- Esta consulta debe devolver cero filas. Si devuelve filas, revisarlas antes
-- del ALTER; la migracion no elimina ni fusiona inscripciones.
SELECT agenda_id, estudiante_id, COUNT(*) AS registros
FROM eiinscripciones.inscripciones
WHERE agenda_id IS NOT NULL
GROUP BY agenda_id, estudiante_id
HAVING COUNT(*) > 1;

-- MySQL aplica ambos cambios en el mismo ALTER. La unicidad incluye filas
-- dadas de baja para que POST pueda restaurar la inscripcion de esa agenda.
ALTER TABLE eiinscripciones.inscripciones
    DROP INDEX uk_inscripcion_evento_estudiante,
    ADD CONSTRAINT uk_inscripcion_agenda_estudiante
        UNIQUE (agenda_id, estudiante_id);
