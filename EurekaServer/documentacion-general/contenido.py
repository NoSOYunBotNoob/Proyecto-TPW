"""Contenido editorial verificado contra los proyectos locales. No ejecuta APIs."""
import json
from pathlib import Path
BASE=Path(__file__).resolve().parent
INVENTARIO=json.loads((BASE/'inventario.json').read_text(encoding='utf-8'))
POR_ID={s['id']:s for s in INVENTARIO}
ORDEN=['autenticacion','usuarios','categorias','espacios','eventos','agenda','inscripciones','qr','asistencia','constancias','clima','notificaciones']
TITULOS={'eureka':'Eureka','autenticacion':'Autenticación','usuarios':'Usuarios','categorias':'Categorías','espacios':'Espacios y tipos de espacio','eventos':'Eventos','agenda':'Agenda','inscripciones':'Inscripciones','qr':'QR','asistencia':'Asistencia','constancias':'Constancias','clima':'Clima','notificaciones':'Notificaciones'}
PUERTOS={'eureka':9099,'autenticacion':7072,'usuarios':7071,'categorias':8081,'espacios':8082,'eventos':8083,'agenda':9092,'inscripciones':9091,'qr':9093,'asistencia':8088,'constancias':8090,'clima':8095,'notificaciones':8094}

PERFIL={"nombre":"María","apellidos":"Ejemplo Equipo","email":"{{email_usuario}}","telefono":"7470000000","fotografia":None}
MODELOS={
 'credenciales':("Crear o actualizar credenciales",{"usuarioId":"{{usuario_id}}","username":"{{username_nuevo}}","password":"{{password_nuevo}}"},
  "usuarioId es el ID del perfil de Usuarios, no el de la cuenta de Autenticación. Password admite de 8 a 72 caracteres en este DTO. El administrador inicial exige al menos 12. No enviar id generado. PUT administrativo exige también usuarioId aunque el servicio conserva el vínculo existente."),
 'login':("Iniciar sesión",{"username":"{{username}}","password":"{{password}}"},
  "Llenar username y password en el entorno local. No usar el secreto de servicio como contraseña de una persona."),
 'mi_cuenta':("Cambiar mis credenciales",{"username":"{{username_nuevo}}","passwordActual":"{{password}}","passwordNueva":"{{password_nuevo}}"},
  "La identidad procede del JWT y se exige la contraseña actual. passwordNueva es opcional; omitir la propiedad si solo cambia el username. Un string vacío no equivale a omitirla por la validación de tamaño."),
 'rol':("Crear o actualizar un rol",{"nombre":"ROLE_ORGANIZADOR","descripcion":"Gestión operativa de eventos","activo":True},
  "Consultar primero los roles existentes. Reutilizar sus IDs. Crear un nombre nuevo no le concede permisos automáticamente: PoliticaAcceso y SecurityConfig contienen las reglas que los reconocen."),
 'perfil':("Crear o actualizar un perfil general",PERFIL,
  "Nombre y apellidos son obligatorios; email válido, máximo 254 caracteres. Teléfono opcional de exactamente 10 dígitos. Omitir usuarioId: el servidor lo genera y el DTO lo rechaza en el cuerpo. estatus y categoriaUsuario son de solo lectura; el alta general fija categoría General."),
 'estudiante':("Crear o actualizar un estudiante",{"numeroControl":"{{numero_control}}","usuario":PERFIL},
  "numeroControl debe contener exactamente 8 dígitos y ser único. La respuesta incluye usuario.usuarioId. La categoría Estudiante la fija el servicio. No basta asignar ROLE_ESTUDIANTE a un perfil General para completar su registro académico."),
 'docente':("Crear o actualizar un docente",{"rfc":"{{rfc_docente}}","usuario":PERFIL},
  "El RFC debe tener 13 caracteres alfanuméricos mayúsculos. La respuesta anida el perfil en usuario. El ID del docente es su usuarioId."),
 'categoria':("Crear o actualizar una categoría",{"nombre":"Categoría Prueba Equipo","descripcion":"Clasificación para pruebas de integración","colorIdentificador":"#336699"},
  "Enviar el objeto de entrada; no copiar el id ni el estatus de la respuesta. El nombre es obligatorio y el servicio verifica duplicados."),
 'tipo':("Crear o actualizar un tipo de espacio",{"nombre":"Aula Prueba Equipo","descripcion":"Tipo de espacio para pruebas"},
  "El catálogo de tipos está en el mismo microservicio Espacios. Conservar el id retornado como tipo_espacio_id."),
 'espacio':("Crear o actualizar un espacio",{"nombre":"Espacio Prueba Equipo","tipoId":"{{tipo_espacio_id}}","capacidad":20,"esAlAireLibre":True,"ubicacionFisica":"Ubicación de prueba que debe sustituirse","estado":"DISPONIBLE"},
  "tipoId debe existir y estar activo. estado admite DISPONIBLE, NO_DISPONIBLE o MANTENIMIENTO. La ubicación es texto, no latitud y longitud. La fotografía se carga en otra petición multipart."),
 'evento':("Crear un evento",{"titulo":"Evento Prueba Equipo","descripcion":"Evento para probar la integración del equipo","categoriaId":"{{categoria_id}}","espacioId":"{{espacio_id}}","organizadorId":"{{organizador_id}}","cupoMaximo":20,"esAlAireLibre":True},
  "Requiere categoría y espacio válidos. esAlAireLibre debe coincidir con el espacio. El organizador debe estar activo en Usuarios y tener ROLE_ORGANIZADOR, ROLE_DOCENTE o ROLE_ADMIN en Autenticación. CupoMaximo debe respetar las validaciones de capacidad."),
 'evento_put':("Actualizar un evento",{"titulo":"Evento Prueba Equipo","descripcion":"Descripción actualizada para pruebas","categoriaId":"{{categoria_id}}","espacioId":"{{espacio_id}}","organizadorId":"{{organizador_id}}","cupoMaximo":20,"esAlAireLibre":True,"estado":"PROGRAMADO"},
  "PUT exige los campos de negocio completos y estado. No es un PATCH. No utilizar CANCELADO para intentar cancelar sesiones: guardarEstado lo rechaza con 409 mientras el evento siga activo."),
 'estado_evento':("Cambiar el estado general del evento",{"estado":"PROGRAMADO"},
  "El enum contiene PROGRAMADO, REPROGRAMADO, CANCELADO y FINALIZADO. La ruta no sustituye la programación de sesiones. CANCELADO se rechaza en el flujo activo; usar cancelación de Agenda."),
 'agenda':("Crear una agenda",{"eventoId":"{{evento_id}}","fechaInicio":"{{fecha_inicio}}","fechaFin":"{{fecha_fin}}","horaInicio":"{{hora_inicio}}","horaFin":"{{hora_fin}}","estadoDisponibilidad":"RESERVADO","publicada":True,"inscripcionInicio":"{{inscripcion_inicio}}","inscripcionFin":"{{inscripcion_fin}}"},
  "El espacio se deriva de Evento al crear. Rango inclusivo: se genera una sesión por cada día natural, incluidos fines de semana. La convocatoria publicada exige inicio anterior al fin. La inscripción requiere que la fecha actual esté en esa ventana."),
 'agenda_put':("Actualizar una agenda",{"eventoId":"{{evento_id}}","espacioId":"{{espacio_id}}","fechaInicio":"{{fecha_inicio}}","fechaFin":"{{fecha_fin}}","horaInicio":"{{hora_inicio}}","horaFin":"{{hora_fin}}","estadoDisponibilidad":"RESERVADO","publicada":True,"inscripcionInicio":"{{inscripcion_inicio}}","inscripcionFin":"{{inscripcion_fin}}"},
  "Incluir espacioId, que es obligatorio en la actualización. No enviar id, sesiones, fechas efectivas ni metadatos de borrado. Una agenda con inscritos o sesiones iniciadas no permite cualquier cambio general: modificar una sesión futura por su ruta específica."),
 'sesion':("Reprogramar una sesión futura",{"fecha":"{{fecha_reprogramada}}","horaInicio":"{{hora_inicio}}","horaFin":"{{hora_fin}}","estadoDisponibilidad":"RESERVADO","revisionEsperada":"{{sesion_revision}}","motivo":"Reprogramación acordada por el equipo"},
  "La URL conserva fecha_original, aunque la sesión ya se haya movido. Consultar primero la revisión actual. Conservar sesionId y fechaOriginal. No inventar consultaClimaId: es metadato de la evaluación meteorológica."),
 'posponer':("Posponer sin asignar todavía nueva fecha",{"fecha":"{{fecha_sesion}}","horaInicio":"{{hora_inicio}}","horaFin":"{{hora_fin}}","estadoDisponibilidad":"POSPUESTO","revisionEsperada":"{{sesion_revision}}","motivo":"Sesión futura pendiente de revalidar por clima"},
  "Usar el mismo PUT por sesión, reemplazando el cuerpo por este modelo. POSPUESTO conserva la obligación de asistir y bloquea la constancia; CANCELADO elimina la sesión del total requerido. No se puede cambiar una sesión RESERVADO que ya inició."),
 'coordenadas':("Configurar coordenadas del espacio",{"latitud":"{{latitud}}","longitud":"{{longitud}}"},
  "Son números: latitud entre -90 y 90 y longitud entre -180 y 180. Los valores del entorno son ilustrativos; sustituirlos por las coordenadas reales del espacio. La configuración se guarda en Agenda."),
 'inscripcion':("Solicitar inscripción",{"agendaId":"{{agenda_id}}","estudianteId":"{{estudiante_id}}"},
  "eventoId se deriva de la agenda. No enviar fechaInscripcion, id, posición, eliminado o fechas de baja. Aunque se pida INSCRITO, el servicio decide por cupo y cola. La respuesta puede ser INSCRITO o EN_LISTA_ESPERA."),
 'inscripcion_put':("Actualizar o cancelar una inscripción",{"agendaId":"{{agenda_id}}","estudianteId":"{{estudiante_id}}","estado":"CANCELADO"},
  "Solo personal puede usar PUT. Evento y estudiante no se cambian. CANCELADO conserva el registro visible; DELETE marca la baja lógica. Para reactivar o reasignar, cambiar estado a INSCRITO, sin que esto salte la lista de espera."),
 'qr':("Crear o regenerar un QR",{"agendaId":"{{agenda_id}}","fechaEvento":"{{fecha_sesion}}"},
  "El evento se deriva de Agenda. Es un QR compartido por agenda y fecha, no un QR individual por alumno. Una generación automática previa causa 409 al crear; usar el QR existente o PUT para rotarlo expresamente."),
 'validar_qr':("Registrar asistencia por token QR",{"token":"{{qr_token}}","estudianteId":"{{estudiante_id}}"},
  "El token tiene 43 caracteres y no es el JWT de acceso ni codigoHash. Debe ser el día de la sesión, dentro de [horaInicio, horaFin), con estudiante activo e inscripción confirmada en esa agenda."),
 'asistencia':("Registrar asistencia manual",{"idInscripcion":"{{inscripcion_id}}","idEvento":"{{evento_id}}","idEstudiante":"{{estudiante_id}}","sesionId":"{{sesion_id}}","fechaAsistencia":"{{fecha_sesion}}","fechaHoraEntrada":"{{entrada_manual}}","metodoValidacion":"MANUAL","asistio":True},
  "No admite asistencia futura. fechaHoraEntrada debe caer dentro de la sesión RESERVADO y la fecha real. Los tres IDs deben corresponder a la misma inscripción. Para el flujo QR normal no llamar esta ruta manualmente: usar QR."),
 'correccion':("Corregir administrativamente una asistencia",{"idInscripcion":"{{inscripcion_id}}","idEvento":"{{evento_id}}","idEstudiante":"{{estudiante_id}}","sesionId":"{{sesion_id}}","fechaAsistencia":"{{fecha_sesion}}","fechaHoraEntrada":"{{entrada_manual}}","asistio":True,"motivoCorreccion":"Corrección sustentada por el personal responsable"},
  "motivoCorreccion es obligatorio y admite de 1 a 500 caracteres. No cambia las referencias ni la fecha histórica. Una asistencia ya vinculada no cambia de sesión. El servicio registra antes y después y marca la validación como MANUAL."),
 'constancia':("Emitir o reemitir una constancia",{"idEstudiante":"{{estudiante_id}}","idEvento":"{{evento_id}}","plantillaUsada":"PLANTILLA_BASICA"},
  "Folio, fecha, URL y nombres se generan en el servidor. Requiere resumen válido con cumple=true: sesiones terminadas, asistencia completa, ninguna pospuesta o bloqueada y ningún registro ambiguo. Reemisión conserva el historial del folio anterior."),
 'constancia_put':("Actualizar la referencia de plantilla",{"plantillaUsada":"PLANTILLA_BASICA"},
  "Solo cambia esta referencia si la constancia sigue vigente. No permite forzar porcentaje, cambiar alumno o evento ni reconstruir la huella. El PDF actual usa una composición fija; el texto de plantilla no selecciona por sí solo un diseño distinto."),
 'clima_ciudad':("Consultar el clima por ciudad",{"eventoId":"{{evento_id}}","ciudad":"Chilpancingo"},
  "Es la consulta histórica original por ciudad. No reprograma sesiones ni reemplaza la evaluación de su intervalo horario."),
 'clima_sesion':("Evaluar un intervalo de sesión",{"clave":"{{clave_evaluacion}}","eventoId":"{{evento_id}}","sesionId":"{{sesion_id}}","revision":"{{sesion_revision}}","inicio":"{{fecha_sesion}}T{{hora_inicio}}","fin":"{{fecha_sesion}}T{{hora_fin}}","zonaHoraria":"America/Mexico_City","latitud":"{{latitud}}","longitud":"{{longitud}}"},
  "Intervalo futuro de hasta 24 horas, dentro de los próximos 16 días. Misma clave y mismo cuerpo recuperan el resultado vigente; otro cuerpo o una evaluación caducada producen 409. Consultar Clima directamente no modifica Agenda."),
 'notificacion':("Crear un aviso administrativo",{"usuarioId":"{{usuario_id}}","titulo":"Aviso de prueba del equipo","mensaje":"Mensaje administrativo de prueba","tipoNotificacionId":"{{tipo_notificacion_id}}"},
  "Es el endpoint original sin clave idempotente; repetirlo puede crear otro aviso. Consultar los tipos primero. Los clientes de integración deben utilizar entregas."),
 'entrega':("Entregar un aviso con idempotencia",{"clave":"{{clave_aviso}}","usuarioId":"{{estudiante_id}}","titulo":"Aviso de programación","mensaje":"La programación de tu sesión fue actualizada","tipoCodigo":"EVENTO","eventoId":"{{evento_id}}","agendaId":"{{agenda_id}}","sesionId":"{{sesion_id}}","correo":False},
  "Tipo por código, por ejemplo EVENTO, CLIMA o GENERAL. EventoId es obligatorio en este contrato. Misma clave y contenido no crean otra notificación; reutilizarla con otro contenido devuelve 409. correo=false solo entrega en la aplicación."),
 'correo':("Solicitar envío de correo",{"correoDestinatario":"{{email_destinatario}}"},
  "Devuelve 202 al encolar, no al confirmar entrega SMTP. Ver correoEstado y correoError. Solo solicitar a una dirección controlada por el equipo y con SMTP configurado."),
}

CAMBIOS={
'autenticacion':[
 "El servicio recibido ya contenía cuentas, roles, BCrypt, emisión JWT RS256, JWKS y un cliente de Usuarios. La integración conserva esa base y amplía el contrato: LoginResponseDto e iniciarSesion ahora incluyen usuarioId y roles junto con token, tipo y expiraEn. React puede preparar su navegación con esa respuesta, mientras cada API sigue autorizando por su cuenta.",
 "ServicioTokenController incorpora client_credentials para once identidades técnicas conocidas. La petición usa Basic con el nombre del cliente y su secreto; JwtService emite un token de 120 segundos con tipo=service y una autoridad SERVICE_* específica, sin usuarioId humano. No se usa la cuenta de un alumno para tareas programadas.",
 "SecurityConfig mantiene login y JWKS públicos, pero exige ADMIN para crear credenciales sobre un usuarioId existente. Esto evita que una persona conozca un ID y se apropie de su cuenta. PermisosInternosController permite solo a SERVICE_EVENTOS consultar roles activos de un usuario para validar organizadores.",
 "RolConfig inicializa al administrador únicamente si se activa AUTH_ADMIN_INITIALIZE. Trabaja en un hilo virtual después de ApplicationReadyEvent y reintenta Usuarios, para romper la dependencia circular entre la creación del administrador y la validación de sus JWT. La contraseña inicial ya no tiene un valor predeterminado y exige al menos 12 caracteres.",
 "RsaKeyConfig conserva las claves en archivos y falla si solo existe una de las dos; no reemplaza silenciosamente una pareja incompleta. Se añadió CORS y se habilitaron registro y salud en Eureka. La clave privada permanece exclusivamente en este servicio."
],
'usuarios':[
 "La configuración de seguridad recibida sirvió como referencia para los demás servicios. En esta integración las reglas comunes se ubican en seguridad de API y PoliticaAcceso; en Usuarios la clase anterior SecurityConfig se sustituyó para evitar dos filtros o dos JwtDecoder. El perfil personal sigue usando usuarioId del JWT en las rutas me.",
 "Los clientes de negocio consultan GET /api/usuarios/internal/{id}, autorizado exclusivamente a identidades de servicio concretas. /admin-base queda reservado a SERVICE_AUTH del propio Autenticación. El administrador humano no debe emplear estas rutas internas desde React.",
 "Crear perfiles generales, estudiantes y docentes ahora requiere ADMIN, en lugar de mantener esas altas anónimas. UsuarioRequestDto rechaza usuarioId en el cuerpo; estatus y categoriaUsuario siguen siendo de solo lectura. Estudiante y Docente fijan la categoría mediante sus endpoints específicos; categoría de perfil y autoridad de acceso son conceptos distintos.",
 "Se activó Eureka, que venía deshabilitado, y se agregaron salud, CORS, ubicación por VM y carga de .env. Los consumidores toleran campos adicionales, como telefono, mediante JsonIgnoreProperties, pero siguen comprobando ID, estatus y los datos necesarios."
],
'categorias':[
 "Se conservaron el CRUD, las búsquedas y el borrado lógico del catálogo recibido. No se sustituyó su lógica de categorías por una simulación. Los cambios transversales agregan JWT RS256, permisos por método, CORS centralizado, Actuator y Eureka.",
 "Las lecturas requieren un rol humano reconocido o el servicio Eventos autorizado. Las altas, cambios y bajas requieren ADMIN; un DOCENTE u ORGANIZADOR no adquiere permisos administrativos sobre el catálogo por gestionar eventos.",
 "Se parametrizaron dirección, puerto y conexión propia para cada VM. Se corrigió una variable DB_URL cuyo cierre había quedado separado por un salto de línea, y se incorporó ConfiguracionPropertiesTest para prevenir ese error de arranque."
],
'espacios':[
 "Se mantuvo el microservicio que administra tipos, capacidad, disponibilidad y fotografías. La integración agrega la misma validación JWT que el resto y reserva las escrituras a ADMIN, con lecturas para usuarios autenticados y clientes autorizados.",
 "CORS dejó de depender de una anotación abierta con asterisco y usa CORS_ALLOWED_ORIGINS. Eureka anuncia hostname, puerto y salud configurables; Feign permite que Eventos, Agenda e Inscripciones consulten el espacio sin leer su base.",
 "El contrato sigue usando estatus booleano y estado de disponibilidad por separado. Los clientes de Agenda e Inscripciones lo adaptan al modelo que consumían, sin agregar una segunda columna con otro nombre al catálogo.",
 "No se añadieron coordenadas geográficas a este servicio. ubicacionFisica sigue siendo texto. Para el flujo de clima actual, el personal registra latitud y longitud por espacio en Agenda; no debe confundirse la ubicación textual con esas coordenadas."
],
'eventos':[
 "UsuarioConsultaRepository conserva su nombre por compatibilidad, pero ya no ejecuta SQL sobre eventoitch_usuarios. Usa UsuarioClient para comprobar el perfil activo y PermisosUsuarioClient para consultar roles en Autenticación. Una categoría Organizador sin una autoridad permitida no basta; un perfil General con un rol autorizado sí puede gestionar eventos.",
 "La programación y cancelación por fechas se delegan a Agenda. guardarEstado rechaza CANCELADO para un evento activo y explica que primero se cancele su programación. DELETE verifica por HTTP que sus agendas estén canceladas antes de la baja lógica del catálogo. Así se evita tratar una escritura en dos bases como si fuera una transacción local.",
 "El enum de estado general se conserva porque el código todavía lo usa. Cambiar REPROGRAMADO no cambia la fecha de una sesión ni impide por sí solo una asistencia válida. La fecha, estado efectivo y horario de cada sesión pertenecen a Agenda.",
 "GET /{id}/historial permite recuperar el contexto y organizador de un evento incluso después de su baja lógica, por ejemplo para publicar un aviso pendiente. Se agregaron JWT, roles, credenciales técnicas, descubrimiento y salud."
],
'agenda':[
 "La entidad Agenda fija explícitamente nombres snake_case con Column: evento_id, espacio_id, fecha_inicio, fecha_fin, hora_inicio, hora_fin, estado_disponibilidad, fecha_eliminacion, inscripcion_inicio e inscripcion_fin. La API sigue hablando camelCase. Son dos representaciones de un mismo atributo, no dos columnas que deban coexistir. Hibernate update no elimina automáticamente columnas antiguas; la limpieza requiere la migración revisada y respaldo.",
 "Agenda consulta Eventos, Espacios e Inscripciones por HTTP y conserva solo su base. Una agenda genera sesiones individuales con id, fechaOriginal, fecha efectiva, horario y estado. La ruta de una sesión usa fechaOriginal como identificador estable; moverla no cambia ese valor.",
 "Las actualizaciones, bajas y cambios de sesión públicos se coordinan mediante Inscripciones. Ese servicio serializa la admisión y revisa traslapes de alumnos antes de llamar /interno/agenda. Las rutas internas exigen SERVICE_INSCRIPCIONES además de X-Coordinacion. No son un atajo para la interfaz.",
 "Las sesiones pueden quedar RESERVADO, POSPUESTO, CANCELADO o BLOQUEADO. Una sesión RESERVADO que ya inició conserva su historial. Posponer mantiene la obligación; cancelar definitivamente la retira del denominador de asistencia. Se permite reprogramar con inscritos si no produce conflictos, conservando la identidad de la sesión.",
 "SesionAgenda incorpora Version y revisionEsperada para detectar una evaluación obsoleta. EvaluadorClimaAgenda consulta Clima solo para sesiones futuras al aire libre y, si corresponde, coordina POSPUESTO. Faltas de ubicación o proveedor no se convierten en cancelaciones.",
 "AvisosAgenda y PublicadorAvisos persisten avisos en la misma transacción del cambio, resuelven alumnos y organizador y entregan con una clave estable a Notificaciones. SolicitudQr conserva solicitudes para generar códigos aunque QR haya estado caído. Se incorporaron JWT, identidades de servicio y Eureka."
],
'inscripciones':[
 "UsuarioClient ahora adapta el perfil remoto de Usuarios, con tolerancia a campos adicionales y validación de estudiante activo. Agenda, Eventos y Espacios también se consultan por clientes. No se permite continuar con datos incompletos ni usar la base del otro equipo como alternativa cuando HTTP falla.",
 "La inscripción queda vinculada a una agenda y su evento se deriva de ella. La identidad del alumno se contrasta con el JWT en el controlador. Los listados del estudiante se limitan a su propia información. Staff conserva las operaciones de administración.",
 "Los cupos y la promoción se coordinan por evento con cerrojos y lista de espera. Pedir estado INSCRITO en un cuerpo no fuerza una plaza ni salta la cola. Se comprueban horarios del alumno con otras agendas confirmadas y se revalida su programación al admitir o promover.",
 "CoordinacionAgendaController recibe llamadas de SERVICE_AGENDA y mantiene la coordinación de altas y cambios de sesión. Los cambios reales se escriben en Agenda por su contrato interno; no mediante consultas a su base.",
 "AvisosInscripciones persiste notificaciones de confirmación, espera, cancelación, baja y cambio de agenda. Un trabajador reintenta su entrega con idempotencia. Los cambios de negocio no dependen de que SMTP esté disponible."
],
'qr':[
 "QR consulta Usuarios y Eventos por HTTP, y comprueba la inscripción confirmada y las sesiones efectivas de Agenda. Ya no lee tablas de Usuarios ni de Eventos. Las llamadas usan su identidad de servicio y el nombre registrado en Eureka.",
 "El código es compartido por agenda y día. La unicidad de asistencia no pertenece a un supuesto campo usado del QR, sino a la pareja alumno y sesión en Asistencia. Dos alumnos pueden usar el mismo QR; repetirlo para el mismo alumno y sesión recupera su registro.",
 "Al escanear, QR verifica el día, expiración, estado y horario vigentes; identifica una única sesión y manda sesionId a Asistencia. Vuelve a comprobar el horario tras las consultas remotas. Un alumno en espera no puede registrar asistencia por el QR.",
 "Crear o regenerar devuelve codigoQr y token. El token de 43 caracteres no es el JWT ni codigoHash. Los listados de resumen no exponen el token bruto. La imagen es un recurso que debe manejar el personal; el estudiante utiliza el escaneo y no una descarga irrestricta de todos los códigos.",
 "validar y escanear exigen autenticación y propiedad del estudiante, salvo las funciones del personal. La página local de prueba admite Bearer y conserva su token de acceso en memoria; sigue siendo un auxiliar, no la futura aplicación React."
],
'asistencia':[
 "Asistencia es la fuente de verdad de los registros de entrada y sus correcciones; QR es el lector y orquestador del escaneo. El antiguo endpoint de registro QR se dejó sin mapeo activo. RegistroQrDto o un cliente heredado no significan que exista una ruta utilizable.",
 "Cada registro se vincula a sesionId y estudiante, con unicidad en la base propia. Se consulta Inscripciones para validar alumno y evento, y Agenda para la sesión y el historial. QR envía los datos de la sesión vigente por un POST autorizado como SERVICE_QR.",
 "El resumen dejó de usar exclusivamente días. Devuelve totalSesiones, sesionesAsistidas, registrosPorRevisar, porcentaje, cumple y huella. totalDias y diasAsistidos permanecen como alias de compatibilidad de los conteos de sesiones.",
 "Las asistencias antiguas sin sesionId se asocian únicamente si existe una coincidencia histórica clara por fecha y hora. Una ambigüedad no se resuelve adivinando ni duplicando la asistencia; se corrige con PUT y motivoCorreccion. El antes y después se conserva en asistencia_correcciones.",
 "La seguridad permite al alumno solo sus consultas por evento y estudiante. Las altas y correcciones manuales son de personal; el uso del QR de alumno entra por el microservicio QR."
],
'constancias':[
 "UsuarioClient ya no consulta la base de Usuarios. Recupera por HTTP el estudiante activo y valida que su ID, categoría y nombre sean compatibles. Eventos aporta el título y Asistencia el resumen que decide la elegibilidad.",
 "La emisión se basa en sesiones requeridas completas, terminadas y sin casos históricos por revisar. POSPUESTO y BLOQUEADO no se convierten en una asistencia satisfecha. CANCELADO reduce el total requerido; cero sesiones no concede una constancia.",
 "Constancias guarda la huella del resumen. Al consultar o descargar vuelve a verificarla. Si cambian programación o asistencias y la huella deja de coincidir, se bloquea la descarga y debe solicitarse POST para reemitir. La revisión guarda el folio anterior y genera otro.",
 "El PDF se construye en el servidor con OpenPDF. El campo plantillaUsada sigue siendo una referencia de metadatos; la implementación actual del PDF no elige una plantilla gráfica distinta por ese texto.",
 "Se añadieron JWT y control de propiedad: el estudiante consulta sus constancias y PDF, mientras el personal emite o administra. Los clientes usan Eureka y solo consultan bases propias."
],
'clima':[
 "La consulta original por ciudad se conserva para diagnóstico y su historial; no se presenta como la nueva lógica de cancelación. Se agregó el contrato de evaluación por sesión con intervalo, zona horaria, coordenadas, revision y clave de idempotencia.",
 "PronosticoSesionClient obtiene todas las horas que intersectan la sesión, solicita viento en km/h y valida datos faltantes o repetidos. EvaluacionSesionService calcula los máximos y marca riesgo con los umbrales configurados o tormenta. No se decide usando solo el clima de la hora actual.",
 "La evaluación exige un intervalo futuro de hasta 24 horas y un horizonte de 16 días del proveedor. Dura 15 minutos. Reusar una clave con otro contenido o después de caducar devuelve 409, para que un resultado antiguo no sea interpretado como uno actual.",
 "Clima informa y persiste la evaluación, pero no modifica por sí mismo Evento o Agenda. Agenda contrasta las referencias y decide si posponer con coordinación. Se cambió el puerto a 8095 para evitar la colisión con Categorías y se añadieron seguridad, salud y Eureka con nombre eventoitch-clima."
],
'notificaciones':[
 "El servicio recibido ya guardaba avisos y enviaba correo. La integración agrega /entregas, claveIdempotencia y huellaSolicitud para recibir reintentos de Agenda e Inscripciones sin duplicar avisos. La baja se volvió lógica y conserva la clave; borrarla no permite recrear el mismo aviso.",
 "La notificación de aplicación se confirma independientemente de SMTP. El correo se encola y un trabajador lo procesa fuera de la transacción corta de base. UsuarioCorreo consulta la dirección en Usuarios por HTTP; se eliminó el SQL a ese esquema.",
 "correoEstado distingue NO_SOLICITADO, PENDIENTE, ENVIANDO, ENVIADO e INCIERTO, entre otros estados de cancelación. Si SMTP no confirma, INCIERTO exige revisión y reintento explícito; reenviar automáticamente podría duplicar un correo aceptado por el servidor.",
 "El endpoint antiguo enviar-correo devuelve ahora 202 al encolar. No es prueba de que el mensaje llegó al buzón. La salud SMTP está desactivada por defecto para no sacar de Eureka un servicio que todavía entrega avisos de aplicación.",
 "Se cambió el puerto a 8094 para evitar la colisión con Espacios. Los alumnos, docentes y organizadores leen y marcan sus propios avisos; ADMIN administra. Las entregas entre servicios aceptan solo las identidades autorizadas de Agenda e Inscripciones, además de la administración humana."
]}

REGLAS={
'autenticacion':[
 "Para una base nueva, iniciar Usuarios, activar una sola vez AUTH_ADMIN_INITIALIZE=true en Autenticación y configurar AUTH_ADMIN_USERNAME y AUTH_ADMIN_PASSWORD. Usuarios debe tener su administrador base; Autenticación lo obtiene internamente. Tras verificar el login, dejar la inicialización desactivada.",
 "Una baja del perfil impide un nuevo login. Cambiar roles no modifica los JWT ya entregados. La expiración declarada predeterminada es 60 segundos y el validador aplica tolerancia de reloj; todavía no hay refresh token, logout de servidor ni revocación inmediata.",
 "Usar el id de Autenticación al asignar roles y usuarioId al identificar el perfil. Son claves diferentes. Una cuenta de servicio no es una persona ni se crea con el CRUD de cuentas humanas."
],
'usuarios':[
 "Crear primero el perfil correspondiente y después sus credenciales en Autenticación. El perfil no contiene la contraseña. Crear un estudiante devuelve su ID dentro de usuario.usuarioId.",
 "Las bajas son lógicas. General, Estudiante y Docente son categorías de datos; ROLE_* son autoridades. No intentar asignar ADMIN mediante categoriaUsuario del JSON.",
 "El alumno consulta /me, no el directorio general. Un perfil que no tenga especialización Docente o Estudiante puede obtener 404 en el me de esa especialización."
],
'categorias':[
 "Se listan normalmente categorías activas. GET de una categoría inactiva puede devolver 404. Repetir un nombre activo puede producir 409; no suponer que un alta duplicada crea otro ID.",
 "La baja lógica del catálogo no cancela eventos, agendas o asistencias por sí sola. Los efectos sobre eventos asociados deben acordarse y probarse antes de desactivar una categoría utilizada."
],
'espacios':[
 "estatus indica alta o baja lógica; estado indica DISPONIBLE, NO_DISPONIBLE o MANTENIMIENTO. No confundir false con una condición de mantenimiento.",
 "Foto: PUT multipart con clave fotoLugar de tipo File, JPEG o PNG, máximo 5 MB según el servicio. Postman genera el boundary; no escribir Content-Type multipart manualmente.",
 "No se puede dar de baja un tipo utilizado por espacios activos. Cambiar capacidad o disponibilidad del catálogo no es una operación de reprogramación de sesiones existentes."
],
'eventos':[
 "El espacio real y su capacidad limitan la admisión. El catálogo de Eventos no administra horarios. Para mover una fecha, usar la sesión de Agenda, no estado=REPROGRAMADO.",
 "Para suspender toda la programación, usar PUT de Agenda por evento. Para retirar además el registro del catálogo, ejecutar después DELETE de Eventos, que verifica las agendas.",
 "FINALIZADO general no equivale a una constancia autorizada. La constancia depende del resumen por sesiones de Asistencia. La actualización general exige un cuerpo completo."
],
'agenda':[
 "Un rango genera una sesión por cada día natural. Para una serie no consecutiva, mantener una agenda y reprogramar o cancelar los días que correspondan. Varias agendas de un evento funcionan como alternativas de inscripción, no como una suma automática de todas sus sesiones para un mismo alumno.",
 "RESERVADO y BLOQUEADO ocupan el espacio. POSPUESTO y CANCELADO lo liberan. Las sesiones pospuestas y bloqueadas siguen presentes en el resumen requerido y bloquean la constancia hasta resolver su situación.",
 "La fecha de la URL por sesión siempre es fechaOriginal. La fecha actual se envía en el cuerpo. Conservar id y revisión y volver a consultar si hay 409.",
 "Los filtros de fecha y hora se aplican a la misma sesión efectiva. No mezclar fecha con fechaInicio/fechaFin ni hora con horaInicio/horaFin. Paginación desde 0 y size de 1 a 100.",
 "Evaluar clima puede devolver HTTP 200 con estado ERROR, FALTA_UBICACION o FUERA_HORIZONTE. Leer el estado funcional, no solo el código HTTP. La consulta automática considera por defecto las siguientes 24 horas."
],
'inscripciones':[
 "La admisión exige agenda reservada, publicada y convocatoria abierta; estudiante activo y horario compatible. El cupo efectivo se obtiene de Evento y Espacio.",
 "Cupo y cola se controlan por evento, no como cupos independientes por agenda. La posición de espera puede cambiar cuando se libera una plaza o cambia la disponibilidad.",
 "El alumno crea y da de baja su inscripción; PUT administrativo es del personal. React no debe mandar un ID de otro alumno ni usar los endpoints de coordinación.",
 "DELETE conserva el historial y puede promover a otra persona. Si el catálogo está caído, se conserva la baja y un conciliador puede reintentar la promoción."
],
'qr':[
 "HoraInicio está incluida y horaFin excluida. Una sesión de 10:00 a 11:00 admite 10:00 y 10:59, pero no 11:00. El reloj de los servicios debe estar sincronizado en America/Mexico_City.",
 "La generación automática por Evento es idempotente y puede haber creado ya los códigos. POST manual devuelve 409 si existe el par agenda y día. PUT rota el token y deja inválido el anterior.",
 "El token bruto de QR no se recupera de codigoHash. Si se usa la generación automática, descargar la imagen y enviarla por multipart o regenerar expresamente para obtener un token nuevo.",
 "Dos sesiones del mismo día requieren dos asistencias si el alumno debe completar ambas, aunque compartan QR del día. Cada escaneo identifica la sesión cuyo horario está vigente.",
 "Token expirado puede dar 410, otro día u horario da 409 y token desconocido o revocado puede dar 404. Un 401 corresponde al JWT de acceso, no al código del QR."
],
'asistencia':[
 "El POST manual usa idInscripcion, idEvento e idEstudiante; no son las mismas claves JSON que eventoId y estudianteId de otros servicios. No mezclar contratos.",
 "Porcentaje 100 no basta: cumple también exige sesiones terminadas, estados resueltos y ninguna ambigüedad. Conteo por evento cuenta registros positivos, por lo que un alumno con varias sesiones puede aportar varios registros.",
 "Para una prueba manual retrospectiva controlada, proporcionar fecha y hora de una sesión real terminada o actual. No cambiar el reloj del servidor ni inventar una asistencia futura para conseguir una constancia.",
 "Las correcciones son auditadas y no cambian libremente el alumno, evento o inscripción. Una referencia histórica ambigua requiere revisión humana, no borrar filas hasta que cuadre."
],
'constancias':[
 "POST puede devolver el documento vigente ya existente sin crear otro folio si la huella es igual; el controlador sigue respondiendo 201. No interpretar cada 201 como una nueva constancia.",
 "Los listados omiten las constancias que ya no están vigentes por un cambio de resumen. Una descarga o consulta directa puede devolver 409 hasta reemitir.",
 "El PDF ya descargado por una persona no desaparece al cambiar la base. Para validar documentos fuera del sistema hace falta un mecanismo de verificación de folio o revocación que todavía no se expone como endpoint público."
],
'clima':[
 "Riesgo por sesión: probabilidad máxima de lluvia de al menos 70 %, viento máximo de al menos 50 km/h o códigos de tormenta 95, 96 o 99, salvo configuración distinta.",
 "La consulta antigua por ciudad tiene su propia lógica y tabla de historial; no usar sus alertas como sustituto de las evaluaciones por sesión.",
 "La integración recomendada para personal es POST de evaluación en Agenda: allí se comprueban estado, revisión, ubicación y horizonte antes de coordinar una posposición. Una respuesta obsoleta no debe escribir un horario nuevo."
],
'notificaciones':[
 "APP y correo son canales distintos. Por defecto los productores no piden correo. NOTIFICACIONES_CORREO=true lo solicita, pero también se necesita SMTP y el trabajador habilitado.",
 "ENVIADO significa que el servidor SMTP confirmó el envío; no es confirmación de lectura del buzón. INCIERTO no debe reenviarse sin revisar si el destinatario ya recibió el mensaje.",
 "Los usuarios consultan /usuario/{usuarioId}; GET por id, no-leidas general y tipos quedan para ADMIN en la política actual. Marcar o borrar un aviso exige propiedad salvo ADMIN.",
 "La eliminación lógica conserva la clave de entrega. No reutilizar esa clave para otro mensaje ni cambiar el contenido entre reintentos de una misma operación."
]}

MEJORAS={
'autenticacion':[
 ("Pendiente de producto","Definir autorregistro con verificación de titularidad, recuperación de contraseña y política de renovación o revocación. No reabrir el alta anónima sobre un usuarioId existente."),
 ("Revisar con el dueño","Evitar que la administración elimine o deje inactivo al último administrador. Los métodos actuales de cuentas y roles no muestran una protección específica del último ADMIN."),
 ("Endurecimiento","Agregar limitación de intentos de login y políticas de contraseñas homogéneas. La longitud del DTO y la del administrador inicial son distintas; probar también contraseñas Unicode con BCrypt."),
 ("Operación","Definir respaldo y rotación coordinada de RSA antes de desplegar. Conservar la pareja y no copiar la clave privada a los otros servicios.")
],
'usuarios':[
 ("Revisar con el dueño","Definir qué puede editar una persona en su perfil. Hoy los me de perfil son consultas; PUT administrativo no equivale a un endpoint de autoedición."),
 ("Contrato","Documentar la diferencia categoría y rol para evitar que una cuenta con ROLE_ESTUDIANTE pero sin perfil académico se considere inscrita correctamente."),
 ("Operación","Añadir paginación a directorios que devuelven todas las filas y acordar si staff puede ver todos los estudiantes o solo los de sus eventos.")
],
'categorias':[
 ("Regla por acordar","Definir la baja de categorías usadas por eventos activos. La baja lógica del catálogo no propaga una cancelación de programación."),
 ("Validación","Unificar las validaciones de tamaño y formato de color con los demás catálogos; varios controllers delegan la validación al servicio y no usan DTO con Valid.")
],
'espacios':[
 ("Dato faltante","Agregar coordenadas estructuradas al contrato del espacio si este será su dueño definitivo y planificar la migración de la configuración temporal de Agenda."),
 ("Regla por acordar","Definir qué hacer al reducir capacidad o declarar mantenimiento con sesiones e inscritos existentes. El cambio del catálogo no mueve automáticamente esos compromisos."),
 ("Despliegue","Las fotos viven en archivos locales. La VM necesita almacenamiento persistente o un servicio de objetos; reinstalar una VM sin el volumen puede perderlas.")
],
'eventos':[
 ("Regla por acordar","Revisar si DOCENTE y ORGANIZADOR deben administrar todos los eventos. La política actual es por rol y no limita cada escritura al organizadorId del JWT."),
 ("Inconsistencia potencial","FINALIZADO puede asignarse por el cambio de estado sin una verificación agregada de fin de sesiones. Asistencia y Constancias siguen usando su propia verdad de sesiones; acordar el significado del campo."),
 ("Modelo","REPROGRAMADO permanece como dato general y no mueve sesiones. Si no aporta un uso adicional, retirarlo requiere migración y acuerdo de contratos, no borrar la columna sin revisar consumidores.")
],
'agenda':[
 ("Definición pendiente","Acordar BLOQUEADO: hoy ocupa espacio, no habilita QR y sigue requerido en Asistencia, por lo que impide certificación. Si representa otra cosa, cambiarlo coordinadamente."),
 ("Caso no cubierto","La cancelación meteorológica de una sesión RESERVADO ya iniciada queda bloqueada para conservar historia. Una emergencia durante la sesión necesita una excepción auditada, no un cambio directo en SQL."),
 ("Escala","El cerrojo global de Inscripciones prioriza consistencia. Medir contención antes de aumentar concurrencia; no retirarlo solo para que una petición responda más rápido."),
 ("Datos","No ejecutar scripts de unificación de columnas sin revisar la versión de esquema y respaldar. Los scripts no son endpoints ni se aplicaron a las bases reales en las pruebas previas.")
],
'inscripciones':[
 ("Regla por acordar","Confirmar si el cupo debe ser global por evento o independiente por grupo. La implementación cuenta inscritos del evento y selecciona una agenda por alumno."),
 ("Contrato","agendaId es necesario en la lógica de alta aunque su anotación de DTO solo exige positivo cuando se envía. Conviene declarar el requisito por operación y mejorar el error de validación."),
 ("Diagnóstico","Agregar una consulta administrativa de la cola de avisos y sus fallos. No existe en el controller actual un endpoint equivalente al listado de avisos de Agenda.")
],
'qr':[
 ("Auditoría","El personal puede validar por otro alumno por la política operativa actual. Acordar quién necesita esa facultad y registrar al actor para distinguir un escaneo propio de una asistencia capturada por staff."),
 ("Compatibilidad","Retirar o marcar claramente métodos de clientes heredados que aún describan rutas QR antiguas. La existencia de un DTO o método Feign no prueba que el servidor lo publique."),
 ("Interfaz futura","Sustituir el ID digitado y el token pegado de la página local por la sesión autenticada y el lector de React; mantener la comprobación de identidad en el backend.")
],
'asistencia':[
 ("Auditoría","El POST de staff admite el DTO con metodoValidacion=QR. Valorar reservar ese método a SERVICE_QR y usar MANUAL para capturas humanas, sin confundir procedencia con el valor escrito en el cuerpo."),
 ("Semántica","Renombrar o documentar ConteoAsistenciaDto.asistentes: el repositorio cuenta registros de asistencia, no necesariamente estudiantes distintos en un evento con varias sesiones."),
 ("Contrato","Unificar poco a poco los nombres idEvento y eventoId mediante versionado o DTO de adaptación; no cambiar las claves de los consumidores a la vez que una migración de tabla.")
],
'constancias':[
 ("Implementación observable","getConstanciasByEstudiante contiene dos filter(this::vigente) consecutivos. Esto puede duplicar consultas a Asistencia; conviene eliminar la comprobación repetida sin quitar la validación real."),
 ("Autorización","En consulta por ID y PDF se obtiene o revalida el documento antes de comprobar su propietario. Conviene autorizar la propiedad lo antes posible para no consultar dependencias para un recurso ajeno."),
 ("Funcionalidad pendiente","Implementar selección real de plantillas, verificación pública de folio y estado del documento si se necesitan. plantillaUsada y una URL de PDF no resuelven esas funciones por sí solos.")
],
'clima':[
 ("Contrato","El endpoint antiguo por ciudad y el nuevo por sesión pueden producir alertas distintas porque evalúan cosas distintas. Documentar cuál consume cada interfaz y evitar cancelaciones duplicadas."),
 ("Resiliencia","Medir límites, disponibilidad y cambios del proveedor; probar datos meteorológicos reales además del simulador. Un error o falta de cobertura no autoriza a asumir que hay buen tiempo."),
 ("Uso","Clima recibe referencias de evento y sesión, pero la coordinación y validación de programación pertenecen a Agenda. Para una evaluación integrada usar la ruta de Agenda.")
],
'notificaciones':[
 ("Contrato","Algunos endpoints retornan la entidad JPA con campos operativos de correo e idempotencia. Valorar DTO de lectura para que React no dependa de detalles internos."),
 ("Validación","El alta original usa usuarioId pero no valida por sí sola todos los datos del destinatario. Acordar si debe rechazar usuarios inexistentes o inactivos antes de guardar un aviso administrativo."),
 ("Operación","Faltan interfaz y procedimiento para revisar INCIERTO, mensajes agotados o destinos inválidos. No prometer entrega exactamente una vez sobre SMTP ni recepción en el buzón.")
]}

ARCHIVOS={
'autenticacion':['security/SecurityConfig.java','security/JwtService.java','security/RsaKeyConfig.java','config/RolConfig.java','controller/ServicioTokenController.java','controller/PermisosInternosController.java','dto/response/LoginResponseDto.java'],
'usuarios':['seguridad/SeguridadApi.java','seguridad/PoliticaAcceso.java','controller/UsuarioController.java','dto/request/UsuarioRequestDto.java'],
'categorias':['seguridad/PoliticaAcceso.java','service/implement/CategoriaServiceImplement.java','src/main/resources/application.properties'],
'espacios':['seguridad/PoliticaAcceso.java','controller/EspacioController.java','service/implement/EspacioServiceImplement.java'],
'eventos':['repository/UsuarioConsultaRepository.java','client/PermisosUsuarioClient.java','service/implement/EventoServiceImplement.java','controller/EventoController.java'],
'agenda':['entity/Agenda.java','entity/SesionAgenda.java','service/implement/AgendaServiceImp.java','service/implement/EvaluadorClimaAgenda.java','service/implement/PublicadorAvisos.java','controller/AgendaCoordinadaController.java'],
'inscripciones':['client/UsuariosApi.java','client/UsuarioClient.java','controller/InscripcionController.java','controller/CoordinacionAgendaController.java','service/implement/InscripcionServiceImp.java','notificaciones/PublicadorAvisosInscripciones.java'],
'qr':['controller/QrController.java','service/implement/QrServiceImp.java','client/UsuariosApi.java','client/AsistenciaClient.java'],
'asistencia':['service/impl/AsistenciaServiceImpl.java','controller/AsistenciaController.java','dto/ResumenAsistenciaDto.java'],
'constancias':['service/impl/ConstanciaServiceImpl.java','client/UsuarioClient.java','controller/ConstanciaController.java'],
'clima':['service/EvaluacionSesionService.java','service/PronosticoSesionClient.java','controller/EvaluacionSesionController.java'],
'notificaciones':['service/EntregaNotificacionService.java','service/PublicadorCorreo.java','service/UsuarioCorreo.java','controller/EntregaController.java']
}
