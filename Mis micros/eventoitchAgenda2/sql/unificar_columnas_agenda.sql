-- MySQL 8+. Ejecutar con el esquema de Agenda seleccionado y el servicio detenido.
-- Conserva las fechas de rango existentes y recupera cada extremo que falte.
SET @agenda_tiene_fecha = EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'agenda' AND column_name = 'fecha'
);

SET @agenda_sql = IF(@agenda_tiene_fecha,
    'UPDATE agenda
     SET fecha_inicio = COALESCE(fecha_inicio, fecha),
         fecha_fin = COALESCE(fecha_fin, fecha)
     WHERE fecha_inicio IS NULL OR fecha_fin IS NULL',
    'DO 0');
PREPARE agenda_migracion FROM @agenda_sql;
EXECUTE agenda_migracion;
DEALLOCATE PREPARE agenda_migracion;

-- MySQL aplica este ALTER como una unidad. Volver a correr el script es seguro.
SET @agenda_sql = IF(@agenda_tiene_fecha,
    'ALTER TABLE agenda
         MODIFY COLUMN fecha_inicio DATE NOT NULL,
         MODIFY COLUMN fecha_fin DATE NOT NULL,
         DROP COLUMN fecha',
    'DO 0');
PREPARE agenda_migracion FROM @agenda_sql;
EXECUTE agenda_migracion;
DEALLOCATE PREPARE agenda_migracion;

SET @agenda_sql = IF(EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'agenda_qr_pendientes' AND column_name = 'eventoId'
), 'ALTER TABLE agenda_qr_pendientes RENAME COLUMN eventoId TO evento_id', 'DO 0');
PREPARE agenda_migracion FROM @agenda_sql;
EXECUTE agenda_migracion;
DEALLOCATE PREPARE agenda_migracion;

SET @agenda_sql = IF(EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'agenda_qr_pendientes' AND column_name = 'ultimoError'
), 'ALTER TABLE agenda_qr_pendientes RENAME COLUMN ultimoError TO ultimo_error', 'DO 0');
PREPARE agenda_migracion FROM @agenda_sql;
EXECUTE agenda_migracion;
DEALLOCATE PREPARE agenda_migracion;
