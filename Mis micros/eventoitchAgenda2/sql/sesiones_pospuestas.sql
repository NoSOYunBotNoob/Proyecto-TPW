-- Aplicar en eiagenda antes de iniciar esta version.
ALTER TABLE agenda MODIFY estado_disponibilidad
 ENUM('RESERVADO','CANCELADO','BLOQUEADO','POSPUESTO') NOT NULL;
ALTER TABLE agenda_sesiones MODIFY estado_disponibilidad
 ENUM('RESERVADO','CANCELADO','BLOQUEADO','POSPUESTO') NOT NULL;
