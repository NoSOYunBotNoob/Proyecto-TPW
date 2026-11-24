-- MySQL 8+. Seleccionar constancias_db y detener Constancias antes de ejecutar.
-- Idempotente. Se detiene si existen varios documentos para el mismo alumno y evento.
DROP PROCEDURE IF EXISTS migrar_constancias_revalidacion;
DELIMITER $$
CREATE PROCEDURE migrar_constancias_revalidacion()
BEGIN
 IF EXISTS(SELECT 1 FROM constancias GROUP BY idEstudiante,idEvento HAVING COUNT(*)>1) THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Resolver constancias duplicadas por alumno y evento antes de continuar';
 END IF;
 IF NOT EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='constancias' AND column_name='huella_resumen') THEN
  ALTER TABLE constancias ADD COLUMN huella_resumen VARCHAR(64) NULL;
 END IF;
 IF NOT EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='constancias' AND column_name='version') THEN
  ALTER TABLE constancias ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
 END IF;
 UPDATE constancias SET version=0 WHERE version IS NULL;
 ALTER TABLE constancias MODIFY version BIGINT NOT NULL DEFAULT 0;
 IF NOT EXISTS(SELECT 1 FROM information_schema.statistics WHERE table_schema=DATABASE() AND table_name='constancias' AND index_name='uk_constancia_alumno_evento') THEN
  ALTER TABLE constancias ADD CONSTRAINT uk_constancia_alumno_evento UNIQUE(idEstudiante,idEvento);
 END IF;
 CREATE TABLE IF NOT EXISTS constancia_revisiones (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  constanciaId BIGINT NOT NULL,
  folioAnterior VARCHAR(255),
  fechaEmisionAnterior DATETIME(6),
  huellaAnterior VARCHAR(255),
  fechaRevision DATETIME(6) NOT NULL
 ) ENGINE=InnoDB;
END$$
DELIMITER ;
CALL migrar_constancias_revalidacion();
DROP PROCEDURE migrar_constancias_revalidacion;
-- Documentos anteriores sin huella requieren POST /api/constancia para revalidar
-- y reemitir. La revision guarda el folio anterior.