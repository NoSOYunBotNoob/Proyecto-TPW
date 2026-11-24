-- Seleccionar eventoitc_notificaciones con Notificaciones detenido. Idempotente.
DROP PROCEDURE IF EXISTS migrar_notificaciones_entregas;
DELIMITER $$
CREATE PROCEDURE migrar_notificaciones_entregas()
BEGIN
 IF NOT EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='notificaciones' AND column_name='clave_idempotencia') THEN
  ALTER TABLE notificaciones ADD COLUMN clave_idempotencia VARCHAR(180) NULL;
 END IF;

 IF NOT EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='notificaciones' AND column_name='huella_solicitud') THEN
  ALTER TABLE notificaciones ADD COLUMN huella_solicitud VARCHAR(64) NULL;
 END IF;

 IF NOT EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='notificaciones' AND column_name='evento_id') THEN
  ALTER TABLE notificaciones ADD COLUMN evento_id BIGINT NULL;
 END IF;

 IF NOT EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='notificaciones' AND column_name='agenda_id') THEN
  ALTER TABLE notificaciones ADD COLUMN agenda_id BIGINT NULL;
 END IF;

 IF NOT EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='notificaciones' AND column_name='sesion_id') THEN
  ALTER TABLE notificaciones ADD COLUMN sesion_id BIGINT NULL;
 END IF;

 IF NOT EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='notificaciones' AND column_name='correo_estado') THEN
  ALTER TABLE notificaciones ADD COLUMN correo_estado VARCHAR(30) NOT NULL DEFAULT 'NO_SOLICITADO';
 END IF;

 IF NOT EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='notificaciones' AND column_name='correo_destinatario') THEN
  ALTER TABLE notificaciones ADD COLUMN correo_destinatario VARCHAR(254) NULL;
 END IF;

 IF NOT EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='notificaciones' AND column_name='correo_intentos') THEN
  ALTER TABLE notificaciones ADD COLUMN correo_intentos INT NOT NULL DEFAULT 0;
 END IF;

 IF NOT EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='notificaciones' AND column_name='correo_proximo_intento') THEN
  ALTER TABLE notificaciones ADD COLUMN correo_proximo_intento DATETIME(6) NULL;
 END IF;

 IF NOT EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='notificaciones' AND column_name='correo_actualizado') THEN
  ALTER TABLE notificaciones ADD COLUMN correo_actualizado DATETIME(6) NULL;
 END IF;

 IF NOT EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='notificaciones' AND column_name='correo_enviado_en') THEN
  ALTER TABLE notificaciones ADD COLUMN correo_enviado_en DATETIME(6) NULL;
 END IF;

 IF NOT EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='notificaciones' AND column_name='correo_error') THEN
  ALTER TABLE notificaciones ADD COLUMN correo_error VARCHAR(500) NULL;
 END IF;

 IF NOT EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='notificaciones' AND column_name='version') THEN
  ALTER TABLE notificaciones ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
 END IF;

 IF NOT EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='notificaciones' AND column_name='eliminado') THEN
  ALTER TABLE notificaciones ADD COLUMN eliminado BIT(1) NOT NULL DEFAULT b'0';
 END IF;
 UPDATE notificaciones SET version=0 WHERE version IS NULL;
 IF NOT EXISTS(SELECT 1 FROM information_schema.statistics WHERE table_schema=DATABASE() AND table_name='notificaciones' AND column_name='clave_idempotencia' AND non_unique=0) THEN
  ALTER TABLE notificaciones ADD CONSTRAINT uk_notificacion_clave UNIQUE(clave_idempotencia);
 END IF;
END$$
DELIMITER ;
CALL migrar_notificaciones_entregas();
DROP PROCEDURE migrar_notificaciones_entregas;
INSERT IGNORE INTO tipos_notificacion(nombre,descripcion) VALUES
 ('GENERAL','Notificacion general'),('EVENTO','Informacion de eventos'),
 ('CLIMA','Alertas climaticas'),('RECORDATORIO','Recordatorios'),('URGENTE','Avisos urgentes');
