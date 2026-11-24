-- Seleccionar eiinscripciones con Inscripciones detenida. Idempotente.
CREATE TABLE IF NOT EXISTS inscripcion_avisos (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 clave VARCHAR(160) NOT NULL,
 usuario_id BIGINT NOT NULL,
 evento_id BIGINT NOT NULL,
 agenda_id BIGINT,
 titulo VARCHAR(150) NOT NULL,
 mensaje VARCHAR(4000) NOT NULL,
 correo BIT(1) NOT NULL DEFAULT b'0',
 completado BIT(1) NOT NULL DEFAULT b'0',
 intentos INT NOT NULL DEFAULT 0,
 proximo_intento DATETIME(6) NOT NULL,
 ultimo_error VARCHAR(500),
 version BIGINT NOT NULL DEFAULT 0,
 CONSTRAINT uk_inscripcion_aviso_clave UNIQUE(clave),
 KEY idx_inscripcion_aviso_pendiente(completado,proximo_intento)
) ENGINE=InnoDB;
