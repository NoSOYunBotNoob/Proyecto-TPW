from contenido import *
import re
R={}
def add(s,m,p,t,d,modelo=None,nota='',grupo='Operaciones',params=None,capture=None):
    key=(s,m,p)
    if key in R:raise ValueError(key)
    src=next((e for e in POR_ID[s]['endpoints'] if e['method']==m and e['path']==p),None)
    if not src:raise ValueError("Ruta no encontrada "+str(key))
    R[key]=dict(src,service=s,title=t,description=d,model=modelo,note=nota,group=grupo,params=params or [],capture=capture)
def crud(s,p,n,modelo,modelo_put=None,idvar=None):
    add(s,'POST',p,'Crear '+n,'Crea el registro con los datos del modelo. Conservar el identificador retornado para las operaciones siguientes.',modelo,capture=idvar,grupo='Altas y actualizaciones')
    add(s,'GET',p,'Listar '+n,'Consulta el catálogo o listado que expone el servicio. Revisar el estado activo y los filtros documentados.')
    add(s,'GET',p+'/{id}','Consultar '+n+' por identificador','Recupera el registro indicado. Un ID de otro recurso no es intercambiable con este.')
    add(s,'PUT',p+'/{id}','Actualizar '+n,'Actualiza el registro identificado en la URL. Usar el modelo de entrada y no copiar sin depurar una respuesta GET.',modelo_put or modelo,grupo='Altas y actualizaciones')
    add(s,'DELETE',p+'/{id}','Dar de baja '+n,'Aplica la baja implementada por este servicio. Consultar sus reglas de historial y dependencias antes de repetirla.',grupo='Bajas y cancelaciones')

# Autenticación y roles
crud('autenticacion','/api/autenticaciones','cuenta de autenticación','credenciales',idvar='autenticacion_id')
crud('autenticacion','/api/roles','rol','rol',idvar='rol_id')
add('autenticacion','GET','/api/roles/activos','Listar roles activos','Consultar los roles reconocidos y sus IDs antes de asignarlos. No asumir que ADMIN tiene siempre el mismo número.')
add('autenticacion','GET','/api/autenticaciones/me','Consultar mi cuenta','Devuelve la cuenta y roles del usuarioId del JWT, sin recibir un ID arbitrario.')
add('autenticacion','PUT','/api/autenticaciones/me','Cambiar mis credenciales','Exige contraseña actual y toma la identidad del JWT. No sirve para cambiar roles.','mi_cuenta',grupo='Altas y actualizaciones')
add('autenticacion','POST','/api/autenticaciones/login','Iniciar sesión','Comprueba BCrypt, usuario activo y roles activos. Devuelve token Bearer, tipo, expiraEn, usuarioId y roles.','login',grupo='Acceso y sesión')
add('autenticacion','POST','/api/autenticaciones/{id}/roles/{rolId}','Asignar rol a una cuenta','Usar el id de Autenticación en la URL y el id del rol. No lleva cuerpo. Exige ADMIN y un rol activo.',grupo='Altas y actualizaciones')
add('autenticacion','DELETE','/api/autenticaciones/{id}/roles/{rolId}','Retirar un rol','Retira la relación de la cuenta con el rol; no borra el catálogo del rol. Revisar que quede un administrador operativo.',grupo='Bajas y cancelaciones')
add('autenticacion','GET','/.well-known/jwks.json','Consultar claves públicas JWT','Devuelve JWKS público para verificar firmas RS256. No contiene la clave privada y no genera un token.',grupo='Acceso y sesión')
add('autenticacion','GET','/api/autenticaciones/internal/usuarios/{id}/roles','Consultar roles para validar un organizador','Contrato interno de Eventos. Devuelve usuarioId y roles activos, sin sustituir la validación del perfil activo en Usuarios.',grupo='Integración interna')
add('autenticacion','POST','/api/autenticaciones/servicios/token','Obtener token técnico de servicio','Basic con cliente_servicio y secreto_servicio, y formulario grant_type=client_credentials. No es login de una persona. Guarda token_servicio sin reemplazar el token humano.',nota='Clientes admitidos: agenda, inscripciones, qr, eventos, espacios, categorias, asistencia, constancias, clima, notificaciones y usuarios. Autenticación emite su SERVICE_AUTH internamente.',grupo='Acceso y sesión',params=[('grant_type','client_credentials',False)])

# Usuarios
for p,n,mod,v in [('/api/usuarios','perfil general','perfil','usuario_id'),('/api/estudiantes','estudiante','estudiante','estudiante_id'),('/api/docentes','docente','docente','docente_id')]:
    crud('usuarios',p,n,mod,idvar=v)
    add('usuarios','GET',p+'/me','Consultar mi perfil de '+n,'Resuelve el usuarioId desde el JWT. La especialización debe existir; /me de docente no convierte un perfil general en docente.')
    add('usuarios','GET',p+'/activos','Listar '+n+' activos','Lista registros con estatus activo. La ruta de estudiantes o docentes es para staff; el directorio general es de ADMIN.')
add('usuarios','GET','/api/usuarios/internal/{id}','Consultar perfil para otro servicio','Contrato protegido para Auth, Inscripciones, QR, Eventos, Constancias o Notificaciones. Un token ADMIN humano no reemplaza la identidad técnica.',grupo='Integración interna')
add('usuarios','GET','/api/usuarios/admin-base','Consultar administrador de bootstrap','Usado únicamente por el propio Autenticación para vincular su administrador inicial.',nota='Requiere SERVICE_AUTH. El endpoint client_credentials público no emite esa identidad. En Postman se deja token_service_auth vacío; probar el flujo mediante bootstrap o pruebas de integración, sin copiar claves privadas.',grupo='Integración interna')
for campo,var in [('nombre','buscar_nombre'),('email','email_usuario'),('telefono','telefono_usuario')]:
    add('usuarios','GET','/api/usuarios/'+campo+'/{'+campo+'}','Buscar usuario por '+campo,'Busca perfiles por el criterio de la ruta; requiere ADMIN. Introducir un email válido o un teléfono de 10 dígitos según corresponda.')

# Catálogos
crud('categorias','/api/categoria','categoría','categoria',idvar='categoria_id')
add('categorias','GET','/api/categoria/buscar','Buscar categoría por nombre','Consulta por nombre de búsqueda. Devolver un arreglo vacío no significa que falle Postman.',params=[('nombre','{{buscar_nombre}}',False)])
crud('espacios','/api/tipoEspacio','tipo de espacio','tipo',idvar='tipo_espacio_id')
add('espacios','GET','/api/tipoEspacio/buscar','Buscar tipo de espacio','Busca un tipo por su nombre. Conservar su ID para registrar un espacio.',params=[('nombre','{{buscar_nombre}}',False)])
crud('espacios','/api/espacio','espacio','espacio',idvar='espacio_id')
for ruta,t,param,v in [('buscar','Buscar espacio por nombre','nombre','{{buscar_nombre}}'),('buscar/tipo','Buscar por nombre de tipo','nombre','{{buscar_tipo}}'),('buscar/estatus','Buscar por alta o baja lógica','activo','true'),('buscar/estado','Buscar por disponibilidad','estado','DISPONIBLE')]:
    add('espacios','GET','/api/espacio/'+ruta,t,'Consulta el filtro indicado. Estatus y estado no representan lo mismo; un espacio activo puede estar en mantenimiento.',params=[(param,v,False)])
add('espacios','PUT','/api/espacio/{id}/foto','Cargar o reemplazar fotografía','Body form-data con clave fotoLugar de tipo File. Seleccionar JPEG o PNG de hasta 5 MB; no agregar manualmente el boundary multipart.',grupo='Altas y actualizaciones')
add('espacios','GET','/api/espacio/{id}/foto','Descargar fotografía','Respuesta binaria PNG o JPEG según la firma. Abrir Preview o guardar la respuesta como archivo; no intentar leerla como JSON.')

# Eventos
crud('eventos','/api/evento','evento','evento','evento_put',idvar='evento_id')
add('eventos','GET','/api/evento/{id}/historial','Consultar contexto histórico del evento','Recupera también un evento dado de baja. Se usa para resolver organizador y avisos pendientes; no reactiva su programación.')
add('eventos','GET','/api/evento/buscar','Buscar eventos por título','Consulta por título parcial de eventos visibles.',params=[('titulo','{{buscar_titulo}}',False)])
add('eventos','GET','/api/evento/buscar/espacio','Buscar eventos por nombre de espacio','El servicio consulta Espacios y encuentra los eventos relacionados. No es un parámetro espacioId.',params=[('nombre','{{buscar_nombre}}',False)])
add('eventos','GET','/api/evento/{id}/espacio','Consultar espacio de un evento','Resuelve el espacio asociado consultando su microservicio. No devuelve el horario, que pertenece a Agenda.')
add('eventos','PUT','/api/evento/{id}/estado','Cambiar estado general','Cambia el dato general mediante un objeto estado. No mueve una sesión. CANCELADO de un evento activo se rechaza con 409; cancelar la programación desde Agenda.','estado_evento',grupo='Altas y actualizaciones')
R[('eventos','DELETE','/api/evento/{id}')]['description']='Baja lógica del catálogo. Primero exige que las agendas estén canceladas. Usar antes PUT /api/agenda/evento/{idEvento}/cancelar; si Agenda no se puede consultar devuelve 503, y si quedan agendas activas devuelve 409.'

# Agenda
crud('agenda','/api/agenda','agenda','agenda','agenda_put',idvar='agenda_id')
R[('agenda','GET','/api/agenda')]['description']='Filtra por la programación efectiva. Los filtros de día y hora corresponden a la misma sesión; pueden combinarse con evento, espacio, publicación y convocatoria.'
for k in ['eventoId','espacioId','fecha','fechaInicio','fechaFin','hora','horaInicio','horaFin','nombreEvento','nombreEspacio','publicada','inscripcionAbierta','estadoDisponibilidad','estadoSesion','page','size']:
    vals={'eventoId':'{{evento_id}}','espacioId':'{{espacio_id}}','fecha':'{{fecha_sesion}}','fechaInicio':'{{fecha_inicio}}','fechaFin':'{{fecha_fin}}','hora':'{{hora_inicio}}','horaInicio':'{{hora_inicio}}','horaFin':'{{hora_fin}}','nombreEvento':'{{buscar_titulo}}','nombreEspacio':'{{buscar_nombre}}','publicada':'true','inscripcionAbierta':'true','estadoDisponibilidad':'RESERVADO','estadoSesion':'RESERVADO','page':'0','size':'25'}
    R[('agenda','GET','/api/agenda')]['params'].append((k,vals[k],k not in ['page','size']))
add('agenda','GET','/api/agenda/qr/pendientes','Consultar solicitudes pendientes de QR','Diagnóstico de la cola persistida de generación. No confirma entrega de códigos ni admite modificar la cola por esta ruta.')
add('agenda','GET','/api/agenda/evento/{idEvento}','Consultar agendas de un evento para asistencia','Contrato de consulta de agendas por evento. El parámetro es eventoId, no agendaId.')
add('agenda','PUT','/api/agenda/evento/{idEvento}/cancelar','Cancelar toda la programación de un evento','Cierra convocatoria y cancela sesiones futuras de sus agendas en una operación local coordinada. Conserva sesiones ya iniciadas y su historia; no da de baja el catálogo Evento.',grupo='Bajas y cancelaciones')
add('agenda','GET','/api/agenda/disponibilidad','Consultar disponibilidad','Comprueba el estado del espacio y los traslapes RESERVADO o BLOQUEADO en el intervalo. Es una consulta, no una reserva ni una garantía contra otra escritura posterior.',params=[('espacioId','{{espacio_id}}',False),('fecha','{{fecha_sesion}}',False),('horaInicio','{{hora_inicio}}',False),('horaFin','{{hora_fin}}',False)])
add('agenda','GET','/api/agenda/sesiones','Consultar sesiones reservadas del evento','Devuelve sesiones efectivas RESERVADO para consumidores como QR. No incluye todas las sesiones canceladas o pospuestas.',params=[('eventoId','{{evento_id}}',False),('fecha','{{fecha_sesion}}',True)])
add('agenda','GET','/api/agenda/{id}/sesiones','Consultar sesiones de una agenda','Consultar antes de reprogramar. Cada fila aporta id, fechaOriginal, fecha vigente, horario, estado y revision.',capture='sesion_id')
add('agenda','GET','/api/agenda/{id}/sesiones/historial','Consultar historial de sesiones','Mantiene acceso a programación conservada incluso si la agenda fue dada de baja. Es la referencia de Asistencia para los registros históricos.')
add('agenda','PUT','/api/agenda/{id}/sesiones/{fechaOriginal}','Reprogramar o posponer una sesión','Coordina con Inscripciones y verifica ocupación y conflictos. El modelo mueve a una fecha nueva; para dejar pendiente usar el modelo de posposición conservando su fecha actual.','sesion',grupo='Altas y actualizaciones')
add('agenda','DELETE','/api/agenda/{id}/sesiones/{fechaOriginal}','Cancelar definitivamente una sesión','Cambia a CANCELADO y reduce el total requerido de sesiones. Conserva la fila y su identidad. No es posponer y no se permite manipular una sesión RESERVADO ya iniciada.',grupo='Bajas y cancelaciones')
for m,p,t,mod in [('PUT','/interno/agenda/{id}','Actualizar agenda desde coordinación','agenda_put'),('DELETE','/interno/agenda/{id}','Dar de baja agenda desde coordinación',None),('PUT','/interno/agenda/evento/{id}/cancelar','Cancelar programación desde coordinación',None),('PUT','/interno/agenda/{id}/sesiones/{original}','Cambiar sesión desde coordinación','sesion'),('DELETE','/interno/agenda/{id}/sesiones/{original}','Cancelar sesión desde coordinación',None)]:
    add('agenda',m,p,t,'Contrato técnico llamado por Inscripciones después de adquirir su coordinación. Requiere SERVICE_INSCRIPCIONES y X-Coordinacion; la interfaz debe utilizar la ruta pública de Agenda.',mod,grupo='Integración interna')
add('agenda','PUT','/api/agenda/espacios/{id}/ubicacion-clima','Configurar ubicación para clima','Verifica el espacio por HTTP y guarda sus coordenadas de evaluación. En esta ruta id representa espacioId, no agendaId.','coordenadas',grupo='Altas y actualizaciones')
add('agenda','POST','/api/agenda/sesiones/{id}/evaluar-clima','Evaluar clima y coordinar la sesión','Evalúa la sesión futura por su sesionId. Leer estado: SIN_RIESGO, POSPUESTA, ALERTA, OBSOLETA, OMITIDA, FALTA_UBICACION, FUERA_HORIZONTE o ERROR. Un 200 no garantiza que se haya modificado.')
add('agenda','GET','/api/agenda/evaluaciones-clima','Revisar evaluaciones de Agenda','Devuelve páginas de 50 registros, más recientes primero. Consultar ultimoError y estado para distinguir una falla de una evaluación sin riesgo.',params=[('page','0',False)])
add('agenda','GET','/api/agenda/avisos','Revisar cola de avisos','Muestra avisos con completado, intentos, proximoIntento y ultimoError. Un cambio de sesión puede estar guardado mientras el aviso sigue pendiente.',params=[('page','0',False)])

# Inscripciones
crud('inscripciones','/api/inscripciones','inscripción','inscripcion','inscripcion_put',idvar='inscripcion_id')
R[('inscripciones','GET','/api/inscripciones')]['description']='Consulta inscripciones por filtros. Para un estudiante, el servidor fuerza su propia identidad aunque se envíe un estudianteId distinto en el listado general.'
R[('inscripciones','GET','/api/inscripciones')]['params']=[('eventoId','{{evento_id}}',True),('estudianteId','{{estudiante_id}}',True),('estado','EN_LISTA_ESPERA',True),('agendaId','{{agenda_id}}',True),('page','0',False),('size','25',False)]
add('inscripciones','GET','/api/inscripciones/buscar','Buscar inscripción por evento y alumno','Obtiene una inscripción visible por sus dos referencias. Se utiliza también desde QR y Asistencia; el alumno solo puede buscar la suya.',params=[('eventoId','{{evento_id}}',False),('estudianteId','{{estudiante_id}}',False)])
add('inscripciones','GET','/api/inscripciones/agendas/{agendaId}/activas','Comprobar si una agenda tiene solicitudes activas','Devuelve booleano si existen INSCRITO o EN_LISTA_ESPERA. No adquiere el cerrojo de cambios y no reserva cupos.')
for p,t,d in [('/api/inscripciones/estudiante/{estudianteId}','Listar por estudiante','El alumno solo puede consultar su propio ID; staff puede administrar el listado.'),('/api/inscripciones/evento/{eventoId}','Listar por evento','Para alumnos se limita a su propia inscripción en ese evento.'),('/api/inscripciones/estado/{estado}','Listar por estado','Para alumnos se limita a sus registros. Los estados son INSCRITO, EN_LISTA_ESPERA y CANCELADO.')]:
    add('inscripciones','GET',p,t,d)
add('inscripciones','GET','/api/inscripcion/{id}','Consultar referencia compatible con Asistencia','Ruta singular de adaptación: devuelve idEvento e idEstudiante para el consumidor histórico. No confundir con el cuerpo completo de /api/inscripciones/{id}.')
add('inscripciones','GET','/api/inscripciones/historial/{id}','Consultar referencia histórica de inscripción','Recupera la referencia necesaria para reconstruir un resumen cuando el registro ya no está visible como inscripción activa. Mantiene el control de propiedad.')
for m,p,mod in [('PUT','/api/inscripciones/coordinacion/agendas/{id}','agenda_put'),('DELETE','/api/inscripciones/coordinacion/agendas/{id}',None),('PUT','/api/inscripciones/coordinacion/eventos/{id}/cancelar',None),('PUT','/api/inscripciones/coordinacion/agendas/{id}/sesiones/{original}','sesion'),('DELETE','/api/inscripciones/coordinacion/agendas/{id}/sesiones/{original}',None)]:
    add('inscripciones',m,p,'Coordinar cambio de programación','Entrada interna llamada por SERVICE_AGENDA. Serializa con la admisión y verifica conflictos antes de escribir mediante el cliente interno de Agenda. Para uso humano iniciar la operación en Agenda.',mod,grupo='Integración interna')

# QR
crud('qr','/api/qr','QR','qr',idvar='qr_id')
R[('qr','GET','/api/qr')]['description']='Listado de resumen sin el token bruto ni la imagen completa. Usar filtros y paginación; no es un endpoint abierto para que alumnos enumeren todos los QR.'
R[('qr','GET','/api/qr')]['params']=[('eventoId','{{evento_id}}',True),('agendaId','{{agenda_id}}',True),('fechaEvento','{{fecha_sesion}}',True),('page','0',False),('size','25',False)]
for p,t in [('/api/qr/eventos/{eventoId}','Listar QR por evento'),('/api/qr/agendas/{agendaId}','Listar QR por agenda')]:
    add('qr','GET',p,t,'Devuelve códigos visibles vinculados a ese recurso; la generación y la validación son operaciones distintas.')
add('qr','POST','/api/qr/eventos/{eventoId}/generar','Generar QR de las sesiones reservadas','Operación idempotente que usa Agenda. Puede devolver códigos ya existentes; no equivale a rotar el token de todos ellos.')
add('qr','POST','/api/qr/validar','Validar token QR y registrar asistencia','Usar JWT del alumno y token QR de la imagen del evento; la identidad del cuerpo debe ser la suya. Asistencia confirma el registro por sesión.','validar_qr',capture='asistencia_id')
add('qr','POST','/api/qr/escanear','Leer imagen QR y registrar asistencia','Body form-data: imagen de tipo File y estudianteId de tipo Text con ID positivo. Imagen máxima 2 MB y 16 megapíxeles según el lector. No escribir el boundary multipart. El alumno debe ser el del JWT.',capture='asistencia_id')
add('qr','GET','/api/qr/{id}/imagen','Descargar imagen QR','Devuelve image/png. Guardar la respuesta en un archivo para probar /escanear. El valor codigoHash no sustituye la imagen ni el token de 43 caracteres.')

# Asistencia y constancias
crud('asistencia','/api/asistencia','asistencia','asistencia','correccion',idvar='asistencia_id')
add('asistencia','GET','/api/asistencia/evento/{idEvento}','Listar registros del evento','Consulta de personal con asistencias visibles del evento; no se entrega el conjunto completo al alumno.')
add('asistencia','GET','/api/asistencia/evento/{idEvento}/conteo','Contar registros positivos del evento','El campo asistentes cuenta registros positivos activos, no estudiantes distintos si existen varias sesiones.')
add('asistencia','GET','/api/asistencia/evento/{idEvento}/estudiante/{idEstudiante}','Listar asistencias de un alumno','Devuelve los registros visibles para el alumno del evento. La identidad del estudiante está protegida para usuarios alumnos.')
add('asistencia','GET','/api/asistencia/evento/{idEvento}/estudiante/{idEstudiante}/resumen','Consultar porcentaje y elegibilidad','Leer totalSesiones, sesionesAsistidas, registrosPorRevisar, porcentaje, cumple y huella. Un porcentaje 100 no evita verificar el fin y estado de las sesiones.')
crud('constancias','/api/constancia','constancia','constancia','constancia_put',idvar='constancia_id')
add('constancias','GET','/api/constancia/estudiante/{idEstudiante}','Listar constancias vigentes del alumno','Aplica propiedad y revalida el resumen. Puede omitir documentos que ya no son vigentes; no equivale a perder su historial.')
add('constancias','GET','/api/constancia/{id}/pdf','Descargar PDF vigente','Valida propiedad y vigencia antes de generar application/pdf. En Postman guardar la respuesta o abrir el visor PDF. Un 409 requiere revisar programación y asistencia, y reemitir si corresponde.')

# Clima
add('clima','POST','/api/clima/consultar','Consultar clima por ciudad','Guarda una consulta del flujo original. No modifica sesiones y no sustituye la evaluación horaria.','clima_ciudad')
for p,t,d in [('/api/clima/historial','Listar consultas por ciudad','Lista el historial de consultas originales, no las evaluaciones de sesión.'),('/api/clima/evento/{eventoId}','Listar consultas de un evento','Filtra el historial original por eventoId.'),('/api/clima/alertas','Listar alertas originales','Devuelve consultas originales con alertaRiesgo; no son por sí mismas una cancelación de Agenda.'),('/api/clima/{id}','Consultar una consulta climática','ID de la tabla de consultas original; no intercambiar con el ID de evaluaciones.')]:
    add('clima','GET',p,t,d)
add('clima','DELETE','/api/clima/{id}','Eliminar consulta original de clima','Elimina la consulta del historial original; no elimina una sesión ni revierte una posposición.',grupo='Bajas y cancelaciones')
add('clima','POST','/api/clima/evaluaciones','Evaluar pronóstico de una sesión','Guarda resultado con riesgo, máximos, motivo, evaluadaEn y validaHasta. Esta llamada sola no escribe en Agenda.','clima_sesion',capture='evaluacion_id')
add('clima','GET','/api/clima/evaluaciones/{id}','Consultar evaluación por sesión','Recupera una evaluación guardada por su ID. Revisar vigencia antes de aplicarla; el GET no la renueva.')

# Notificaciones
add('notificaciones','POST','/api/notificaciones','Crear aviso administrativo original','Guarda un aviso por tipoNotificacionId. No incluye la deduplicación del nuevo contrato de integración.','notificacion',capture='notificacion_id',grupo='Altas y actualizaciones')
add('notificaciones','GET','/api/notificaciones','Listar avisos visibles','Consulta administrativa de todos los avisos no eliminados. Usuarios comunes deben consultar su ruta por usuario.')
add('notificaciones','GET','/api/notificaciones/{id}','Consultar aviso por ID','Consulta administrativa. La política actual no habilita este GET al alumno, aunque el aviso sea suyo; usar su listado por usuario.')
add('notificaciones','DELETE','/api/notificaciones/{id}','Dar de baja un aviso propio','Baja lógica. Conserva su clave idempotente y cancela el correo pendiente cuando corresponde. Staff no adquiere permiso sobre avisos ajenos; ADMIN sí administra.',grupo='Bajas y cancelaciones')
add('notificaciones','GET','/api/notificaciones/usuario/{usuarioId}','Listar mis avisos','Para personas no administradoras el ID debe coincidir con su JWT. Consultar la lista para obtener los IDs de los mensajes propios.')
add('notificaciones','GET','/api/notificaciones/no-leidas','Listar todos los avisos no leídos','Consulta administrativa general, no el buzón privado del alumno.')
add('notificaciones','GET','/api/notificaciones/usuario/{usuarioId}/no-leidas','Listar mis avisos no leídos','Filtra los avisos del propietario. Se requiere el mismo usuarioId del JWT salvo ADMIN.')
add('notificaciones','PUT','/api/notificaciones/{id}/leer','Marcar aviso propio como leído','No lleva cuerpo. Comprueba propiedad y actualiza leido; no confirma que se leyó un correo en un proveedor externo.')
add('notificaciones','POST','/api/notificaciones/{id}/enviar-correo','Encolar correo del aviso','Solicita envío y devuelve 202. El trabajador determina después si queda ENVIADO, PENDIENTE o INCIERTO.','correo',grupo='Altas y actualizaciones')
add('notificaciones','GET','/api/notificaciones/tipos','Consultar tipos de notificación','Devuelve IDs y nombres para el alta administrativa. El contrato /entregas utiliza tipoCodigo, no tipoNotificacionId.')
add('notificaciones','POST','/api/notificaciones/entregas','Entregar aviso idempotente','Contrato recomendado para Agenda e Inscripciones. Devuelve la notificación ya existente si clave y contenido coinciden.','entrega',capture='notificacion_id',grupo='Integración y entregas')
add('notificaciones','POST','/api/notificaciones/{id}/reintentar-correo','Reintentar correo revisado','Petición administrativa sin cuerpo. Únicamente después de revisar el estado incierto y el destinatario; puede causar otro envío si el primero sí llegó.',grupo='Altas y actualizaciones')

assert len(R)==sum(len(s['endpoints']) for s in INVENTARIO),(len(R),sum(len(s['endpoints']) for s in INVENTARIO))
for s in INVENTARIO:
    assert all((s['id'],e['method'],e['path']) in R for e in s['endpoints'])

def permiso(e):
    s,m,p=e['service'],e['method'],e['path'];get=m=='GET'
    if s=='autenticacion':
        if p.endswith('/login') or p=='/.well-known/jwks.json':return 'Público sin Bearer'
        if p.endswith('/servicios/token'):return 'Basic de cliente técnico'
        if '/internal/' in p:return 'Solo SERVICE_EVENTOS'
        if p.endswith('/me'):return 'Rol humano reconocido y cuenta propia'
        return 'ADMIN'
    if s=='usuarios':
        if '/internal/' in p:return 'Servicios AUTH INSCRIPCIONES QR EVENTOS CONSTANCIAS o NOTIFICACIONES'
        if p.endswith('/admin-base'):return 'Solo SERVICE_AUTH del bootstrap'
        if p.endswith('/me'):return 'Rol humano reconocido y perfil propio'
        if get and (p.startswith('/api/estudiantes') or p.startswith('/api/docentes')):return 'ADMIN DOCENTE u ORGANIZADOR'
        return 'ADMIN'
    if s in ('categorias','espacios'):return 'Rol humano reconocido o servicio de lectura autorizado' if get else 'ADMIN'
    if s=='eventos':return 'ADMIN DOCENTE u ORGANIZADOR' if not get or p.endswith('/historial') else 'Rol humano reconocido o servicio de lectura autorizado'
    if s=='agenda':
        if p.startswith('/interno/'):return 'Solo SERVICE_INSCRIPCIONES y X-Coordinacion'
        if not get or p.endswith(('/avisos','/evaluaciones-clima','/qr/pendientes')):return 'ADMIN DOCENTE u ORGANIZADOR'
        return 'Rol humano reconocido o servicio de lectura autorizado'
    if s=='inscripciones':
        if '/coordinacion/' in p:return 'Solo SERVICE_AGENDA'
        if m=='PUT':return 'ADMIN DOCENTE u ORGANIZADOR'
        return 'Personal o ESTUDIANTE sobre su propia información; servicios de lectura autorizados'
    if s=='qr':
        if p in ('/api/qr/validar','/api/qr/escanear'):return 'Personal o ESTUDIANTE sobre su propio ID'
        if m=='POST' and p.endswith('/generar'):return 'Personal o SERVICE_AGENDA'
        return 'ADMIN DOCENTE u ORGANIZADOR'
    if s=='asistencia':
        if get and '/estudiante/' in p:return 'Personal o ESTUDIANTE propio; SERVICE_QR y SERVICE_CONSTANCIAS para lectura'
        if m=='POST':return 'Personal o SERVICE_QR'
        return 'Personal; servicios autorizados solo en sus consultas de lectura'
    if s=='constancias':return 'Personal o ESTUDIANTE propietario' if get and (p.endswith('/pdf') or '/estudiante/' in p or '{id}' in p) else 'ADMIN DOCENTE u ORGANIZADOR'
    if s=='clima':return 'Personal; también SERVICE_AGENDA en las dos rutas de evaluaciones' if '/evaluaciones' in p else 'ADMIN DOCENTE u ORGANIZADOR'
    if s=='notificaciones':
        if p.endswith('/entregas'):return 'ADMIN o SERVICE_AGENDA o SERVICE_INSCRIPCIONES'
        if '/usuario/' in p or p.endswith('/leer') or m=='DELETE':return 'Cualquier rol humano sobre sus propios avisos; ADMIN administra'
        return 'ADMIN'
    raise ValueError(e)

def var_id(e,param):
    s,p=e['service'],e['path']
    if s=='notificaciones' and param=='usuarioId':return 'usuario_actor'
    fixed={'eventoId':'evento_id','idEvento':'evento_id','estudianteId':'estudiante_id','idEstudiante':'estudiante_id','agendaId':'agenda_id','usuarioId':'usuario_id','rolId':'rol_id','fechaOriginal':'fecha_original','original':'fecha_original','estado':'estado_inscripcion','nombre':'buscar_nombre','email':'email_usuario','telefono':'telefono_usuario'}
    if param in fixed:return fixed[param]
    if param!='id':raise ValueError((e,param))
    if s=='usuarios':
        return 'estudiante_id' if '/estudiantes' in p else 'docente_id' if '/docentes' in p else 'usuario_id'
    if s=='autenticacion':return 'usuario_id' if '/internal/' in p else 'rol_id' if p.startswith('/api/roles') else 'autenticacion_id'
    if s=='agenda':
        return 'espacio_id' if '/espacios/' in p else 'sesion_id' if '/sesiones/{id}/evaluar' in p else 'evento_id' if '/evento/{id}' in p else 'agenda_id'
    if s=='inscripciones' and '/coordinacion/' in p:return 'evento_id' if '/eventos/{id}' in p else 'agenda_id'
    if s=='espacios' and p.startswith('/api/tipoEspacio'):return 'tipo_espacio_id'
    if s=='clima':return 'evaluacion_id' if '/evaluaciones/' in p else 'consulta_clima_id'
    return {'categorias':'categoria_id','espacios':'espacio_id','eventos':'evento_id','inscripciones':'inscripcion_id','qr':'qr_id','asistencia':'asistencia_id','constancias':'constancia_id','notificaciones':'notificacion_id'}[s]
def url(e):
    path=re.sub(r'\{([^{}]+)\}',lambda m:'{{'+var_id(e,m[1])+'}}',e['path'])
    return '{{'+e['service']+'_url}}'+path
