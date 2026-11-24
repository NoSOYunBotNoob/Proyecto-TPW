-- Seleccionar eiagenda con Agenda detenida. Puede ejecutarse varias veces.
DROP PROCEDURE IF EXISTS migrar_agenda_clima;
DELIMITER $$
CREATE PROCEDURE migrar_agenda_clima()
BEGIN
 IF NOT EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='agenda_sesiones' AND column_name='revision') THEN
  ALTER TABLE agenda_sesiones ADD COLUMN revision BIGINT NOT NULL DEFAULT 0;
 END IF;
 IF NOT EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='agenda_sesiones' AND column_name='consulta_clima_id') THEN
  ALTER TABLE agenda_sesiones ADD COLUMN consulta_clima_id BIGINT NULL;
 END IF;
 UPDATE agenda_sesiones SET revision=0 WHERE revision IS NULL;
END$$
DELIMITER ;
CALL migrar_agenda_clima();
DROP PROCEDURE migrar_agenda_clima;

CREATE TABLE IF NOT EXISTS agenda_ubicaciones_clima (
 espacio_id BIGINT NOT NULL PRIMARY KEY,
 latitud DECIMAL(10,7) NOT NULL,
 longitud DECIMAL(10,7) NOT NULL,
 revision BIGINT NOT NULL DEFAULT 0
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS agenda_evaluaciones_clima (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 clave VARCHAR(160) NOT NULL,
 sesion_id BIGINT NOT NULL,
 revision_sesion BIGINT NOT NULL,
 estado VARCHAR(30) NOT NULL,
 consulta_clima_id BIGINT,
 intentos INT NOT NULL DEFAULT 0,
 ultimo_error VARCHAR(500),
 proximo_intento DATETIME(6) NOT NULL,
 version BIGINT NOT NULL DEFAULT 0,
 CONSTRAINT uk_agenda_evaluacion_clave UNIQUE(clave)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS agenda_avisos (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 clave VARCHAR(160) NOT NULL,
 agenda_id BIGINT NOT NULL,
 evento_id BIGINT NOT NULL,
 sesion_id BIGINT NOT NULL,
 titulo VARCHAR(150) NOT NULL,
 mensaje VARCHAR(4000) NOT NULL,
 tipo_codigo VARCHAR(30) NOT NULL,
 correo BIT(1) NOT NULL DEFAULT b'0',
 audiencia_resuelta BIT(1) NOT NULL DEFAULT b'0',
 completado BIT(1) NOT NULL DEFAULT b'0',
 intentos INT NOT NULL DEFAULT 0,
 proximo_intento DATETIME(6) NOT NULL,
 ultimo_error VARCHAR(500),
 version BIGINT NOT NULL DEFAULT 0,
 CONSTRAINT uk_aviso_clave UNIQUE(clave),
 KEY idx_aviso_pendiente(completado,proximo_intento)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS agenda_aviso_destinatarios (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 aviso_id BIGINT NOT NULL,
 usuario_id BIGINT NOT NULL,
 entregado BIT(1) NOT NULL DEFAULT b'0',
 notificacion_id BIGINT,
 CONSTRAINT uk_aviso_usuario UNIQUE(aviso_id,usuario_id)
) ENGINE=InnoDB;
