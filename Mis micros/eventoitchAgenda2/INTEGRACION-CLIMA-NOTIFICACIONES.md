# Integración de Clima y Notificaciones

Agenda conserva el control de las sesiones. Clima evalúa su intervalo y Agenda coordina con Inscripciones el cambio a POSPUESTO. Las demás fechas siguen vigentes. No se asigna una fecha nueva automáticamente. Una respuesta meteorológica obsoleta no modifica una sesión editada.

Con los servicios detenidos, ejecutar en cada base su script de la carpeta sql:
- Agenda: agenda_clima_notificaciones.sql
- Inscripciones: inscripciones_avisos.sql
- Clima: clima_evaluaciones.sql
- Notificaciones: notificaciones_entregas.sql

Son migraciones adicionales a las anteriores del sistema. Se probaron dos veces en MySQL temporal, conservando los registros previos. No se ejecutaron sobre tus bases actuales.

Clima usa el puerto 8095 y Notificaciones 8094 para evitar colisiones con Categorías y Espacios. Configurar CLIMA_URL y NOTIFICACIONES_URL cuando correspondan a otra máquina.

Registrar coordenadas reales con PUT /api/agenda/espacios/{id}/ubicacion-clima y cuerpo JSON con latitud y longitud. Espacios todavía no proporciona coordenadas estructuradas. Una ubicación faltante, pronóstico incompleto o proveedor caído deja la sesión intacta y registra el problema. No se evalúan eventos bajo techo.

POST /api/agenda/sesiones/{id}/evaluar-clima permite una revisión manual. GET /api/agenda/evaluaciones-clima?page=0 muestra resultados. GET /api/agenda/avisos?page=0 muestra pendientes. La revisión automática considera las siguientes 24 horas.

Agenda persiste los avisos junto con el cambio y publica para el organizador y alumnos activos o en espera. Inscripciones publica sus cambios de estado y reasignaciones. Las claves de idempotencia y los reintentos permiten recuperar caídas sin duplicar notificaciones. La eliminación es lógica para conservar dichas claves.

El correo está desactivado por defecto en los productores. Configurar SMTP y NOTIFICACIONES_CORREO para solicitarlo. Una entrega SMTP incierta requiere revisión manual mediante POST /api/notificaciones/{id}/reintentar-correo; no se reenvía automáticamente. Las notificaciones de aplicación no dependen de SMTP. Solo Usuarios conserva acceso SQL entre servicios mientras no exista su microservicio.

Las pruebas cubren riesgo horario, datos faltantes, tormenta, duplicados, concurrencia, revisión obsoleta, ubicación faltante, eventos interiores, rollback y recuperación de entregas. No envían correo real ni certifican credenciales SMTP o disponibilidad del proveedor público.

El ejecutor local target/prueba-integracion/ejecutar.ps1 se ejecuta desde la raíz de Agenda y usa puertos y bases temporales. Guarda registros y resultados en target/prueba-integracion/ejecucion-*.

## Resultados de las suites

- Agenda: 65 pruebas, sin fallos ni errores.
- Inscripciones: 31 pruebas, sin fallos ni errores.
- Clima: 8 pruebas, sin fallos ni errores.
- Notificaciones: 8 pruebas, sin fallos ni errores.
- Eventos: 4 pruebas seleccionadas de contrato/regresión, sin fallos ni errores.

Total: 116 pruebas. Las cuatro migraciones también se ejecutaron dos veces en MySQL temporal. El escenario HTTP usa cuatro servicios reales (Agenda, Inscripciones, Clima y Notificaciones), con catálogos y proveedor meteorológico simulados. No equivale a una certificación de todos los microservicios ejecutándose contra las bases reales.

El escenario integrado completo terminó correctamente: 11 comprobaciones, incluida recuperación tras cierre forzado de Notificaciones sin perder ni duplicar avisos. Evidencia: target/prueba-integracion/ejecucion-974b483af34543dd91bc7866f0748556/resultados.json. No se enviaron correos reales.
