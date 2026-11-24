-- Seleccionar eventoitc_clima con Clima detenido. Idempotente.
CREATE TABLE IF NOT EXISTS evaluaciones_sesion (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 clave VARCHAR(160) NOT NULL,
 huella VARCHAR(64) NOT NULL,
 evento_id BIGINT NOT NULL,
 sesion_id BIGINT NOT NULL,
 revision BIGINT NOT NULL,
 inicio DATETIME(6) NOT NULL,
 fin DATETIME(6) NOT NULL,
 zona_horaria VARCHAR(255) NOT NULL,
 riesgo BIT(1) NOT NULL,
 probabilidad_maxima DOUBLE NOT NULL,
 viento_maximo DOUBLE NOT NULL,
 evaluada_en DATETIME(6) NOT NULL,
 valida_hasta DATETIME(6) NOT NULL,
 motivo VARCHAR(500) NOT NULL,
 CONSTRAINT uk_evaluacion_clave UNIQUE(clave)
) ENGINE=InnoDB;
