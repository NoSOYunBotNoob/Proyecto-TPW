-- MySQL 8+. Seleccionar asistencia_db y detener Asistencia antes de ejecutar.
-- Idempotente. Conserva las asistencias historicas con sesion_id NULL.
DROP PROCEDURE IF EXISTS migrar_asistencia_por_sesion;
DELIMITER $$
CREATE PROCEDURE migrar_asistencia_por_sesion()
BEGIN
 DECLARE indice_anterior VARCHAR(255);
 IF NOT EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='asistencia' AND column_name='sesion_id') THEN
  ALTER TABLE asistencia ADD COLUMN sesion_id BIGINT NULL;
 END IF;
 IF NOT EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='asistencia' AND column_name='version') THEN
  ALTER TABLE asistencia ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
 END IF;
 UPDATE asistencia SET version=0 WHERE version IS NULL;
 ALTER TABLE asistencia MODIFY version BIGINT NOT NULL DEFAULT 0;
 -- Retirar cualquier restriccion anterior que limite una asistencia por dia.
 REPEAT
  SELECT MIN(index_name) INTO indice_anterior FROM (
   SELECT index_name FROM information_schema.statistics
   WHERE table_schema=DATABASE() AND table_name='asistencia' AND non_unique=0
   GROUP BY index_name HAVING COUNT(*)=3
    AND SUM(column_name IN ('idEvento','idEstudiante','fechaAsistencia'))=3
  ) indices_diarios;
  IF indice_anterior IS NOT NULL THEN
   SET @asistencia_ddl=CONCAT('ALTER TABLE asistencia DROP INDEX `',REPLACE(indice_anterior,'`','``'),'`');
   PREPARE migracion FROM @asistencia_ddl;
   EXECUTE migracion;
   DEALLOCATE PREPARE migracion;
  END IF;
 UNTIL indice_anterior IS NULL END REPEAT;
 IF NOT EXISTS(SELECT 1 FROM information_schema.statistics WHERE table_schema=DATABASE() AND table_name='asistencia' AND index_name='uk_asistencia_sesion_estudiante') THEN
  ALTER TABLE asistencia ADD CONSTRAINT uk_asistencia_sesion_estudiante UNIQUE(sesion_id,idEstudiante);
 END IF;
 CREATE TABLE IF NOT EXISTS asistencia_correcciones (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  asistenciaId BIGINT NOT NULL,
  fechaCorreccion DATETIME(6) NOT NULL,
  motivo VARCHAR(500) NOT NULL,
  antes VARCHAR(1000) NOT NULL,
  despues VARCHAR(1000) NOT NULL
 ) ENGINE=InnoDB;
END$$
DELIMITER ;
CALL migrar_asistencia_por_sesion();
DROP PROCEDURE migrar_asistencia_por_sesion;
-- Los registros ambiguos se revisan con PUT /api/asistencia/{id},
-- indicando sesionId y motivoCorreccion. No se asignan sesiones arbitrariamente.
